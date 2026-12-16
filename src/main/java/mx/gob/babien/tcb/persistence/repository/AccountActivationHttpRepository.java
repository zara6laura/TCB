package mx.gob.babien.tcb.persistence.repository;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import mx.gob.babien.tcb.dto.request.AccountActivationExternalRequestDto;
import mx.gob.babien.tcb.dto.response.AccountActivationResponseDto;
import mx.gob.babien.tcb.exception.ServiceIntegrationException;
import mx.gob.babien.tcb.repository.AccountActivationRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Repository;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Repository
public class AccountActivationHttpRepository implements AccountActivationRepository {
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();
    private static final Logger LOGGER = LoggerFactory.getLogger(AccountActivationHttpRepository.class);
    private final RestClient restClient;
    private final ExternalServiceRetryExecutor retryExecutor;
    private final String urlAltaCuenta;

    public AccountActivationHttpRepository(
            RestClient restClient,
            ExternalServiceRetryExecutor retryExecutor,
            @Value("${urlServicios.AltaCliente.urlAltaCuenta}") String urlAltaCuenta
    ) {
        this.restClient = restClient;
        this.retryExecutor = retryExecutor;
        this.urlAltaCuenta = urlAltaCuenta;
    }

    @Override
    public AccountActivationResponseDto activateAccount(AccountActivationExternalRequestDto request) {
        try {
            LOGGER.info("Payload enviado a urlAltaCuenta [{}]: {}", urlAltaCuenta, toJsonForLog(request));
            String rawBody = retryExecutor.execute(
                    () -> restClient.post()
                            .uri(urlAltaCuenta)
                            .contentType(MediaType.APPLICATION_JSON)
                            .body(request)
                            .retrieve()
                            .body(String.class),
                    "activarCuenta",
                    urlAltaCuenta
            );
            LOGGER.info("Respuesta recibida de urlAltaCuenta [{}]: {}", urlAltaCuenta, rawBody);
            AccountActivationResponseDto response = parseResponse(rawBody);
            if (response == null || response.respuesta() == null || response.respuesta().estatus() == null) {
                throw new ServiceIntegrationException("El servicio de activación devolvió una respuesta inválida.");
            }
            return response;
        } catch (ServiceIntegrationException exception) {
            throw exception;
        } catch (HttpStatusCodeException exception) {
            String responseBody = exception.getResponseBodyAsString();
            LOGGER.warn("Respuesta HTTP de error urlAltaCuenta [{}] (HTTP {}): {}",
                    urlAltaCuenta,
                    exception.getStatusCode().value(),
                    responseBody);
            AccountActivationResponseDto response = parseErrorResponse(responseBody);
            if (response != null && response.respuesta() != null && response.respuesta().estatus() != null) {
                return response;
            }
            throw new ServiceIntegrationException(
                    "El servicio de activación devolvió un error HTTP " + exception.getStatusCode().value() + ".",
                    exception
            );
        } catch (RestClientException exception) {
            throw new ServiceIntegrationException(
                    "No fue posible comunicarse con el servicio de activación de cuenta.",
                    exception
            );
        }
    }

    private static String toJsonForLog(AccountActivationExternalRequestDto request) {
        try {
            return OBJECT_MAPPER.writeValueAsString(request);
        } catch (JsonProcessingException exception) {
            throw new ServiceIntegrationException("No fue posible serializar la solicitud de activación.", exception);
        }
    }

    private static AccountActivationResponseDto parseResponse(String body) {
        if (body == null || body.isBlank()) {
            throw new ServiceIntegrationException("El servicio de activación devolvió una respuesta inválida.");
        }
        try {
            return OBJECT_MAPPER.readValue(body, AccountActivationResponseDto.class);
        } catch (JsonProcessingException exception) {
            throw new ServiceIntegrationException("El servicio de activación devolvió una respuesta inválida.", exception);
        }
    }

    private static AccountActivationResponseDto parseErrorResponse(String body) {
        if (body == null || body.isBlank()) {
            return null;
        }
        try {
            return OBJECT_MAPPER.readValue(body, AccountActivationResponseDto.class);
        } catch (JsonProcessingException exception) {
            return null;
        }
    }
}
