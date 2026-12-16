package mx.gob.babien.tcb.persistence.repository;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import mx.gob.babien.tcb.dto.request.AltaClienteRequestDto;
import mx.gob.babien.tcb.dto.response.AltaClienteResponseDto;
import mx.gob.babien.tcb.dto.response.DatosDto;
import mx.gob.babien.tcb.dto.response.RegistroDto;
import mx.gob.babien.tcb.dto.response.Root;
import mx.gob.babien.tcb.exception.ServiceIntegrationException;
import mx.gob.babien.tcb.repository.AltaClienteRepository;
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
public class AltaClienteHttpRepository implements AltaClienteRepository {
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();
    private static final String NETWORK_ERROR_PREFIX = "Error de conectividad: ";
    private static final String INVALID_SERVICE_RESPONSE_MESSAGE = "El servicio de alta de cliente devolvió una respuesta inválida.";
    private static final int MAX_LOG_CHARS = 6000;
    private static final Logger LOGGER = LoggerFactory.getLogger(AltaClienteHttpRepository.class);
    private final RestClient restClient;
    private final ExternalServiceRetryExecutor retryExecutor;
    private final String urlAltaCliente;

    public AltaClienteHttpRepository(
            RestClient restClient,
            ExternalServiceRetryExecutor retryExecutor,
            @Value("${urlServicios.AltaCliente.urlAltaCliente}") String urlAltaCliente
    ) {
        this.restClient = restClient;
        this.retryExecutor = retryExecutor;
        this.urlAltaCliente = urlAltaCliente;
    }

    @Override
    public AltaClienteResponseDto altaCliente(AltaClienteRequestDto request) {
        LOGGER.info("Solicitud enviada a altaCliente [{}]", urlAltaCliente);
        Root root = postForRoot(request, urlAltaCliente);
        LOGGER.info("Respuesta recibida de altaCliente [{}] con estructura válida", urlAltaCliente);
        return resolveAltaClienteResponse(root);
    }

    private Root postForRoot(AltaClienteRequestDto request, String url) {
        try {
            LOGGER.info("Payload altaCliente [{}]: {}", url, toJsonForLog(request));
            String rawBody = retryExecutor.execute(
                    () -> restClient.post()
                            .uri(url)
                            .contentType(MediaType.APPLICATION_JSON)
                            .body(request)
                            .retrieve()
                            .body(String.class),
                    "altaCliente",
                    url
            );
            LOGGER.info("Respuesta altaCliente [{}]: {}", url, truncateForLog(rawBody));
            Root root = ServiceErrorParser.tryParseRoot(rawBody);

            if (root == null || root.getRespuesta() == null) {
                LOGGER.error("Respuesta nula o sin estructura en [{}]", url);
                throw new ServiceIntegrationException("Respuesta inválida del servicio externo.");
            }
            return root;
        } catch (HttpClientErrorException | HttpServerErrorException exception) {
            String body = exception.getResponseBodyAsString();
            LOGGER.warn("Error HTTP {} en [{}]", exception.getStatusCode().value(), url);
            LOGGER.warn("Respuesta HTTP de error altaCliente [{}]: {}", url, truncateForLog(body));

            Root parsed = ServiceErrorParser.tryParseRoot(body);
            if (parsed != null) {
                LOGGER.info("Respuesta de error parseada de altaCliente [{}]", url);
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

    private static AltaClienteResponseDto resolveAltaClienteResponse(Root root) {
        String rawServiceMessage = extractServiceMessage(root);
        String serviceMessage = sanitizeServiceMessage(rawServiceMessage);
        if (root == null || root.getRespuesta() == null || root.getRespuesta().getDatos() == null) {
            throw new ServiceIntegrationException(serviceMessage != null
                    ? serviceMessage
                    : INVALID_SERVICE_RESPONSE_MESSAGE);
        }
        DatosDto datos = root.getRespuesta().getDatos();
        List<RegistroDto> registros = datos.getRegistros();
        if (registros == null || registros.isEmpty()) {
            throw new ServiceIntegrationException(serviceMessage != null
                    ? serviceMessage
                    : INVALID_SERVICE_RESPONSE_MESSAGE);
        }
        for (RegistroDto registro : registros) {
            if (registro == null) {
                continue;
            }
            String riesgo = firstNonBlank(
                    registro.getRiesgo(),
                    registro.findExtraTextValueByKey("riesgo")
            );
            String idCliente = firstNonBlank(
                    registro.getIdCliente(),
                    registro.getIdCte(),
                    registro.findExtraTextValueByKey("idCliente", "idcliente", "id.cte", "id_cte", "cliente")
            );
            if (riesgo != null && idCliente != null) {
                return new AltaClienteResponseDto(riesgo, idCliente);
            }
            if (rawServiceMessage == null) {
                rawServiceMessage = normalize(registro.getDescrip());
                serviceMessage = sanitizeServiceMessage(rawServiceMessage);
            }
        }
        throw new ServiceIntegrationException(serviceMessage != null
                ? serviceMessage
                : INVALID_SERVICE_RESPONSE_MESSAGE);
    }

    private static String normalize(String value) {
        if (value == null) {
            return null;
        }
        String normalized = value.trim();
        return normalized.isBlank() ? null : normalized;
    }

    private static String firstNonBlank(String... candidates) {
        if (candidates == null) {
            return null;
        }
        for (String candidate : candidates) {
            String normalized = normalize(candidate);
            if (normalized != null) {
                return normalized;
            }
        }
        return null;
    }

    private static String extractServiceMessage(Root root) {
        if (root == null || root.getRespuesta() == null) {
            return null;
        }
        if (root.getRespuesta().getError() != null) {
            String errorDescription = normalize(root.getRespuesta().getError().getDescError());
            if (errorDescription != null) {
                return errorDescription;
            }
        }
        if (root.getRespuesta().getDatos() == null || root.getRespuesta().getDatos().getRegistros() == null) {
            return null;
        }
        for (RegistroDto registro : root.getRespuesta().getDatos().getRegistros()) {
            if (registro == null) {
                continue;
            }
            String description = normalize(registro.getDescrip());
            if (description != null) {
                return description;
            }
        }
        return null;
    }

    private static String sanitizeServiceMessage(String message) {
        String normalized = normalize(message);
        if (normalized == null) {
            return null;
        }
        if (isTechnicalExceptionMessage(normalized)) {
            LOGGER.warn("El servicio altaCliente devolvió mensaje técnico no apto para usuario: {}", normalized);
            return INVALID_SERVICE_RESPONSE_MESSAGE;
        }
        return normalized;
    }

    private static boolean isTechnicalExceptionMessage(String message) {
        String lowered = message.toLowerCase();
        return lowered.contains("exception")
                || lowered.contains("java.")
                || lowered.contains("com.")
                || lowered.contains("row,col")
                || lowered.contains("malformed")
                || lowered.contains("<!");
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
