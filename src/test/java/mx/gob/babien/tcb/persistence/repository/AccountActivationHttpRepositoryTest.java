package mx.gob.babien.tcb.persistence.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import mx.gob.babien.tcb.dto.request.AccountActivationExternalRequestDto;
import mx.gob.babien.tcb.dto.response.AccountActivationResponseDto;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.test.web.client.response.MockRestResponseCreators;
import org.springframework.web.client.RestClient;

class AccountActivationHttpRepositoryTest {
    private static final String URL = "http://localhost:8290/AltaDcta/ALTADCTA";

    @Test
    void shouldPostExactExternalRequestToConfiguredUrlAndParseSuccessResponse() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        AccountActivationHttpRepository repository = new AccountActivationHttpRepository(
                builder.build(),
                new ExternalServiceRetryExecutor(1, 0, 0),
                URL
        );
        server.expect(requestTo(URL))
                .andExpect(method(HttpMethod.POST))
                .andExpect(content().json(
                        "{\"ID-USUARIO\":\"N166Q014\",\"NUM-SUC\":\"0908\",\"ID-INTERNO\":\"0023782302\",\"ID-TRFA\":\"0311B001001\"}",
                        true
                ))
                .andRespond(withSuccess(
                        "{\"respuesta\":{\"estatus\":0,\"error\":{\"codigoError\":\"        \",\"descError\":\"\"},"
                                + "\"datos\":{\"tranId\":\"ALTADCTA\",\"numTask\":\"0411410002159 \","
                                + "\"registros\":{\"numSecAc\":\"1348262104\",\"clabe\":\"166180013482621049\","
                                + "\"estatus\":\"000\",\"descrip\":\"PROCESO CORRECTO              \"}}}}",
                        MediaType.APPLICATION_JSON
                ));

        AccountActivationResponseDto response = repository.activateAccount(
                new AccountActivationExternalRequestDto("N166Q014", "0908", "0023782302", "0311B001001")
        );

        assertThat(response.respuesta().estatus()).isZero();
        assertThat(response.respuesta().datos().registros().clabe()).isEqualTo("166180013482621049");
        server.verify();
    }

    @Test
    void shouldPreserveStructuredFailureResponseFromHttpError() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        AccountActivationHttpRepository repository = new AccountActivationHttpRepository(
                builder.build(),
                new ExternalServiceRetryExecutor(1, 0, 0),
                URL
        );
        server.expect(requestTo(URL))
                .andRespond(MockRestResponseCreators.withStatus(HttpStatus.BAD_REQUEST)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body("{\"respuesta\":{\"estatus\":7,\"error\":{\"codigoError\":\"E007\","
                                + "\"descError\":\"Sucursal no válida\"},\"datos\":null}}"));

        AccountActivationResponseDto response = repository.activateAccount(
                new AccountActivationExternalRequestDto("N166Q014", "0908", "0023782302", "0311B001001")
        );

        assertThat(response.respuesta().estatus()).isEqualTo(7);
        assertThat(response.respuesta().error().descError()).isEqualTo("Sucursal no válida");
        server.verify();
    }
}
