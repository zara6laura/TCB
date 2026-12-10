package mx.gob.babien.tcb.persistence.repository;

import mx.gob.babien.tcb.dto.request.CodigoEstadoRequestDto;
import mx.gob.babien.tcb.dto.response.CodigoEstadoRootDto;
import mx.gob.babien.tcb.exception.ServiceIntegrationException;
import mx.gob.babien.tcb.repository.CodigoEstadoRepository;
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
public class CodigoEstadoHttpRepository implements CodigoEstadoRepository {
    private static final Logger LOGGER = LoggerFactory.getLogger(CodigoEstadoHttpRepository.class);
    private static final String NETWORK_ERROR_PREFIX = "Error de conectividad: ";

    private final RestClient restClient;
    private final ExternalServiceRetryExecutor retryExecutor;
    private final String urlCodigoEstado;

    public CodigoEstadoHttpRepository(
            RestClient restClient,
            ExternalServiceRetryExecutor retryExecutor,
            @Value("${urlServicios.AltaCliente.urlCodigoEstado}") String urlCodigoEstado
    ) {
        this.restClient = restClient;
        this.retryExecutor = retryExecutor;
        this.urlCodigoEstado = urlCodigoEstado;
    }

    @Override
    public CodigoEstadoRootDto consumirCodigoEstado(CodigoEstadoRequestDto request) {
        try {
            LOGGER.info("Solicitud enviada a código estado [{}]", urlCodigoEstado);
            CodigoEstadoRootDto root = retryExecutor.execute(
                    () -> restClient.post()
                            .uri(urlCodigoEstado)
                            .contentType(MediaType.APPLICATION_JSON)
                            .body(request)
                            .retrieve()
                            .body(CodigoEstadoRootDto.class),
                    "codigoEstado",
                    urlCodigoEstado
            );

            if (root == null || root.getRespuesta() == null) {
                LOGGER.error("Respuesta nula o sin estructura en [{}]", urlCodigoEstado);
                throw new ServiceIntegrationException("Respuesta inválida del servicio externo.");
            }
            LOGGER.info("Respuesta recibida de código estado [{}] con estructura válida", urlCodigoEstado);
            return root;
        } catch (HttpClientErrorException | HttpServerErrorException exception) {
            LOGGER.warn("Error HTTP {} en [{}]", exception.getStatusCode().value(), urlCodigoEstado);
            throw new ServiceIntegrationException("Error HTTP al consumir el servicio de código de estado.", exception);
        } catch (ResourceAccessException exception) {
            LOGGER.error("Sin conexión al servicio [{}]: {}", urlCodigoEstado, exception.getMessage());
            throw new ServiceIntegrationException(
                    NETWORK_ERROR_PREFIX + "No se pudo conectar con el servicio externo. Verifique la red o intente más tarde.",
                    exception
            );
        } catch (ServiceIntegrationException exception) {
            throw exception;
        } catch (RestClientException exception) {
            LOGGER.error("Error inesperado al consumir [{}]: {}", urlCodigoEstado, exception.getMessage(), exception);
            throw new ServiceIntegrationException("Error inesperado al procesar la solicitud.", exception);
        }
    }
}
