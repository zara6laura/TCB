package mx.gob.babien.tcb.persistence.repository;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import mx.gob.babien.tcb.dto.request.ClienteBusquedaRequestDto;
import mx.gob.babien.tcb.dto.response.Root;
import mx.gob.babien.tcb.exception.ServiceIntegrationException;
import mx.gob.babien.tcb.repository.ClienteBusquedaRepository;
import mx.gob.babien.tcb.util.ServiceErrorParser;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Repository;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Repository
public class ClienteBusquedaHttpRepository implements ClienteBusquedaRepository {
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();
    private static final int MAX_LOG_CHARS = 6000;
    private static final Logger LOGGER = LoggerFactory.getLogger(ClienteBusquedaHttpRepository.class);
    private static final String NETWORK_ERROR_PREFIX = "Error de conectividad: ";
    private final RestClient restClient;
    private final ExternalServiceRetryExecutor retryExecutor;
    private final String urlBuscarCliente;

    public ClienteBusquedaHttpRepository(
            RestClient restClient,
            ExternalServiceRetryExecutor retryExecutor,
            @Value("${urlServicios.AltaCliente.urlBuscarCliente}") String urlBuscarCliente
    ) {
        this.restClient = restClient;
        this.retryExecutor = retryExecutor;
        this.urlBuscarCliente = urlBuscarCliente;
    }

    @Override
    public Root buscarCliente(ClienteBusquedaRequestDto request) {
        LOGGER.debug("Solicitud enviada a BUCTENOM [{}]", urlBuscarCliente);
        Root root = postForRoot(request, urlBuscarCliente);
        LOGGER.debug("Respuesta recibida de BUCTENOM [{}] con estructura válida", urlBuscarCliente);
        return root;
    }

    private Root postForRoot(ClienteBusquedaRequestDto request, String url) {
        try {
            if (LOGGER.isDebugEnabled()) {
                LOGGER.debug("Payload enviado a BUCTENOM [{}]: {}", url, toJsonForLog(request));
            }
            String rawBody = retryExecutor.execute(
                    () -> restClient.post()
                            .uri(url)
                            .contentType(MediaType.APPLICATION_JSON)
                            .body(request)
                            .retrieve()
                            .body(String.class),
                    "buscarCliente",
                    url
            );
            if (LOGGER.isDebugEnabled()) {
                LOGGER.debug("Respuesta recibida de BUCTENOM [{}]: {}", url, truncateForLog(rawBody));
            }
            Root root = ServiceErrorParser.tryParseRoot(rawBody);

            if (root == null || root.getRespuesta() == null) {
                LOGGER.error("Respuesta nula o sin estructura en [{}]", url);
                throw new ServiceIntegrationException("Respuesta inválida del servicio externo.");
            }
            return root;
        } catch (HttpClientErrorException | HttpServerErrorException exception) {
            String body = exception.getResponseBodyAsString();
            LOGGER.warn("Error HTTP {} en [{}]", exception.getStatusCode().value(), url);
            if (LOGGER.isDebugEnabled()) {
                LOGGER.debug("Respuesta HTTP de error BUCTENOM [{}]: {}", url, truncateForLog(body));
            }

            Root parsed = ServiceErrorParser.tryParseRoot(body);
            if (parsed != null) {
                LOGGER.debug("Respuesta de error parseada de BUCTENOM [{}]", url);
                return parsed;
            }

            throw new ServiceIntegrationException(
                    ServiceErrorParser.buildErrorMessage(body, exception.getStatusCode().value()),
                    exception
            );
        } catch (ResourceAccessException exception) {
            LOGGER.error("Sin conexión al servicio [{}]: {}", url, exception.getMessage());
            throw new ServiceIntegrationException(
                    NETWORK_ERROR_PREFIX + "No se pudo conectar con el servicio externo. Verifique la red o intente más tarde.",
                    exception
            );
        } catch (ServiceIntegrationException exception) {
            throw exception;
        } catch (RestClientException exception) {
            LOGGER.error("Error inesperado al consumir [{}]: {}", url, exception.getMessage(), exception);
            throw new ServiceIntegrationException("Error inesperado al procesar la solicitud.", exception);
        }
    }

    private static String toJsonForLog(Object value) {
        if (value == null) {
            return "<null>";
        }
        try {
            return truncateForLog(OBJECT_MAPPER.writeValueAsString(value));
        } catch (JsonProcessingException exception) {
            return "<no-serializable:" + value.getClass().getSimpleName() + ">";
        }
    }

    private static String truncateForLog(String value) {
        if (value == null) {
            return "<null>";
        }
        String normalized = value.replace("\r", "\\r").replace("\n", "\\n");
        if (normalized.length() <= MAX_LOG_CHARS) {
            return normalized;
        }
        return normalized.substring(0, MAX_LOG_CHARS) + "...(truncado)";
    }
}
