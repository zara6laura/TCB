package mx.gob.babien.tcb.persistence.repository;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Map;
import mx.babien.security.hash.SecHashService;
import mx.babien.security.jwt.JwtHelper;
import mx.gob.babien.tcb.dto.login.LoginResponseDssDto;
import mx.gob.babien.tcb.exception.ServiceIntegrationException;
import mx.gob.babien.tcb.repository.LoginRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Repository;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Repository
public class LoginHttpRepository implements LoginRepository {
    private static final Logger LOGGER = LoggerFactory.getLogger(LoginHttpRepository.class);
    private static final String DEFAULT_ERROR_MESSAGE = "No fue posible consumir el servicio de autenticación.";
    private static final String NETWORK_ERROR_MESSAGE = "No se pudo conectar con el servicio de autenticación.";

    private final RestClient restClient;
    private final ExternalServiceRetryExecutor retryExecutor;
    private final String urlLogin;
    private final String urlMenu;
    private final String urlLogout;
    private final SecHashService secHashService;
    private final JwtHelper jwtHelper;
    private final ObjectMapper objectMapper;
    private final String loginAplicativo;
    private final String loginIpCliente;
    private final Integer loginOrdenamiento;
    private final String loginSecHashPattern;
    private final String jwtSecret;
    private final Integer jwtTtlSeconds;

    public LoginHttpRepository(
            RestClient restClient,
            ExternalServiceRetryExecutor retryExecutor,
            SecHashService secHashService,
            JwtHelper jwtHelper,
            ObjectMapper objectMapper,
            @Value("${urlServicios.Login.urlLogin}") String urlLogin,
            @Value("${urlServicios.Login.urlMenu}") String urlMenu,
            @Value("${urlServicios.Login.urlLogout}") String urlLogout,
            @Value("${Login.aplicativo:${login.dss.aplicativo:EVALUACION}}") String loginAplicativo,
            @Value("${login.dss.ipCliente:172.26.6.48}") String loginIpCliente,
            @Value("${Login.ordenamiento:${login.dss.ordenamiento:1}}") Integer loginOrdenamiento,
            @Value("${Login.secHash:%s}") String loginSecHashPattern,
            @Value("${Login.llave}") String jwtSecret,
            @Value("${login.dss.jwt.ttlSeconds:300}") Integer jwtTtlSeconds
    ) {
        this.restClient = restClient;
        this.retryExecutor = retryExecutor;
        this.secHashService = secHashService;
        this.jwtHelper = jwtHelper;
        this.objectMapper = objectMapper;
        this.urlLogin = urlLogin;
        this.urlMenu = urlMenu;
        this.urlLogout = urlLogout;
        this.loginAplicativo = loginAplicativo;
        this.loginIpCliente = loginIpCliente;
        this.loginOrdenamiento = loginOrdenamiento;
        this.loginSecHashPattern = loginSecHashPattern;
        if (jwtSecret == null || jwtSecret.isBlank()) {
            throw new IllegalStateException("La propiedad Login.llave es obligatoria. Configúrala con LOGIN_DSS_JWT_SECRET o en application-secrets.yml.");
        }
        this.jwtSecret = jwtSecret;
        this.jwtTtlSeconds = jwtTtlSeconds;
    }

    @Override
    public LoginResponseDssDto consumirPerfilesUsuario(String usuario, String contrasenia) {
        Map<String, Object> body = buildPerfilesUsuarioPayload();
        return post("perfilesUsuario", urlLogin, body, buildBearerToken(usuario, contrasenia));
    }

    @Override
    public LoginResponseDssDto consumirPerfilesMenu(Integer perfil, String usuario, String contrasenia) {
        Map<String, Object> body = Map.of(
                "perfil", perfil,
                "usuario", usuario,
                "contrasenia", contrasenia
        );
        return post("menuPerfilApp", urlMenu, body, buildBearerToken(usuario, contrasenia));
    }

    @Override
    public LoginResponseDssDto cerrarSesion(String usuario, String contrasenia) {
        Map<String, Object> body = buildPerfilesUsuarioPayload();
        return post("cerrarSesionApp", urlLogout, body, buildBearerToken(usuario, contrasenia));
    }

    private LoginResponseDssDto post(String operation, String url, Map<String, Object> body, String bearerToken) {
        try {
            LOGGER.info("DSS [{}] request -> url=[{}]", operation, url);
            LoginResponseDssDto response = retryExecutor.execute(
                    () -> restClient.post()
                            .uri(url)
                            .contentType(MediaType.APPLICATION_JSON)
                            .header("Authorization", "Bearer " + bearerToken)
                            .body(body)
                            .retrieve()
                            .body(LoginResponseDssDto.class),
                    operation,
                    url
            );
            if (response == null) {
                throw new ServiceIntegrationException("Respuesta vacía del servicio de autenticación.");
            }
            LOGGER.info("DSS [{}] response recibida correctamente", operation);
            return response;
        } catch (ResourceAccessException exception) {
            LOGGER.error("DSS [{}] sin conexión [{}]: {}", operation, url, exception.getMessage());
            throw new ServiceIntegrationException(NETWORK_ERROR_MESSAGE, exception);
        } catch (RestClientException exception) {
            LOGGER.error("DSS [{}] error consumiendo [{}]: {}", operation, url, exception.getMessage(), exception);
            throw new ServiceIntegrationException(DEFAULT_ERROR_MESSAGE, exception);
        }
    }

    private Map<String, Object> buildPerfilesUsuarioPayload() {
        try {
            Map<String, Object> basePayload = Map.of(
                    "aplicativo", loginAplicativo,
                    "ipCliente", loginIpCliente
            );
            String securedPayload = secHashService.generateAndAddSecHashClase(basePayload, loginOrdenamiento);
            Map<String, Object> payloadWithHash = objectMapper.readValue(
                    securedPayload,
                    new TypeReference<Map<String, Object>>() {}
            );
            Object secHash = payloadWithHash.get("secHash");
            if (!(secHash instanceof String secHashValue) || secHashValue.isBlank()) {
                throw new ServiceIntegrationException("No fue posible generar secHash para perfilesUsuario.");
            }
            String secHashFormatted = formatSecHash(secHashValue);
            return Map.of(
                    "aplicativo", loginAplicativo,
                    "ipCliente", loginIpCliente,
                    "ordenamiento", loginOrdenamiento,
                    "secHash", secHashFormatted
            );
        } catch (ServiceIntegrationException exception) {
            throw exception;
        } catch (JsonProcessingException | IllegalArgumentException exception) {
            throw new ServiceIntegrationException("Error al construir request de perfilesUsuario con librería de seguridad.", exception);
        }
    }

    private String formatSecHash(String secHashValue) {
        if (loginSecHashPattern == null || loginSecHashPattern.isBlank()) {
            return secHashValue;
        }
        if (!loginSecHashPattern.contains("%s")) {
            return loginSecHashPattern;
        }
        return String.format(loginSecHashPattern, secHashValue);
    }

    private String buildBearerToken(String usuario, String contrasenia) {
        try {
            return jwtHelper.generarJwtToken(usuario, contrasenia, jwtSecret, jwtTtlSeconds);
        } catch (IllegalArgumentException exception) {
            throw new ServiceIntegrationException("No fue posible generar el Bearer token para los servicios de login.", exception);
        }
    }
}
