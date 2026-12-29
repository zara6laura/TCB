package mx.gob.babien.tcb.persistence.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.fasterxml.jackson.databind.ObjectMapper;
import mx.gob.babien.tcb.dto.request.CodigoEstadoRequestDto;
import mx.gob.babien.tcb.dto.response.CodigoEstadoRootDto;
import mx.gob.babien.tcb.exception.ServiceIntegrationException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

@ExtendWith(OutputCaptureExtension.class)
class CodigoEstadoHttpRepositoryTest {
    private static final String URL = "http://localhost:8290/ConsLocEdoTcb/ConsLocEdoTcb";

    @Test
    void shouldLogRequestAndResponseAndParseState(CapturedOutput output) {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        CodigoEstadoHttpRepository repository = new CodigoEstadoHttpRepository(
                builder.build(), new ExternalServiceRetryExecutor(1, 0, 0), new ObjectMapper(), URL);
        String responseBody = "{\"respuesta\":{\"estatus\":\"0\",\"ResponseBansefi\":"
                + "{\"CODESTADO\":\"09\",\"NOMESTADO\":\"CIUDAD DE MEXICO\",\"CODPAIS\":\"412\",\"NOMPAIS\":\"MEXICO\"}}}";
        server.expect(requestTo(URL))
                .andExpect(method(HttpMethod.POST))
                .andExpect(content().json("{\"CODESTADO\":9}", true))
                .andRespond(withSuccess(responseBody, MediaType.APPLICATION_JSON));

        CodigoEstadoRootDto result = repository.consumirCodigoEstado(new CodigoEstadoRequestDto(9));

        assertThat(result.getRespuesta().getResponseBansefi().getNomEstado()).isEqualTo("CIUDAD DE MEXICO");
        assertThat(output).contains("{\"CODESTADO\":9}", responseBody);
        server.verify();
    }

    @Test
    void shouldLogHttpErrorResponse(CapturedOutput output) {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        CodigoEstadoHttpRepository repository = new CodigoEstadoHttpRepository(
                builder.build(), new ExternalServiceRetryExecutor(1, 0, 0), new ObjectMapper(), URL);
        server.expect(requestTo(URL)).andRespond(withStatus(HttpStatus.BAD_REQUEST)
                .contentType(MediaType.APPLICATION_JSON)
                .body("{\"error\":\"Código inválido\"}"));

        assertThatThrownBy(() -> repository.consumirCodigoEstado(new CodigoEstadoRequestDto(9)))
                .isInstanceOf(ServiceIntegrationException.class);
        assertThat(output).contains("400", "{\"error\":\"Código inválido\"}");
        server.verify();
    }
}
