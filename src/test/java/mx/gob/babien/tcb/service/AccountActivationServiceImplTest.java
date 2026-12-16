package mx.gob.babien.tcb.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import mx.gob.babien.tcb.dto.request.AccountActivationExternalRequestDto;
import mx.gob.babien.tcb.dto.request.AccountActivationRequestDto;
import mx.gob.babien.tcb.dto.response.AccountActivationResponseDto;
import mx.gob.babien.tcb.repository.AccountActivationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AccountActivationServiceImplTest {
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Mock
    private AccountActivationRepository accountActivationRepository;

    private AccountActivationServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new AccountActivationServiceImpl(accountActivationRepository, "N166Q014");
    }

    @Test
    void shouldSendOnlyConfiguredUserAndActivationFieldsToRepository() throws Exception {
        AccountActivationRequestDto request = new AccountActivationRequestDto();
        request.setNumSucursal("0908");
        request.setIdInterno("0023782302");
        request.setIdTrfa("0311B001001");
        AccountActivationResponseDto response = new AccountActivationResponseDto(
                new AccountActivationResponseDto.Respuesta(0, null, null)
        );
        when(accountActivationRepository.activateAccount(org.mockito.ArgumentMatchers.any()))
                .thenReturn(response);

        assertThat(service.activateAccount(request)).isSameAs(response);

        verify(accountActivationRepository).activateAccount(argThat(externalRequest ->
                externalRequest.idUsuario().equals("N166Q014")
                        && externalRequest.numSucursal().equals("0908")
                        && externalRequest.idInterno().equals("0023782302")
                        && externalRequest.idTrfa().equals("0311B001001")
        ));
        JsonNode json = objectMapper.readTree(objectMapper.writeValueAsString(
                new AccountActivationExternalRequestDto("N166Q014", "0908", "0023782302", "0311B001001")
        ));
        assertThat(json.fieldNames()).toIterable().containsExactly(
                "ID-USUARIO",
                "NUM-SUC",
                "ID-INTERNO",
                "ID-TRFA"
        );
        assertThat(json.get("ID-USUARIO").asText()).isEqualTo("N166Q014");
        assertThat(json.has("NUM-ACUERDO")).isFalse();
    }

    @Test
    void shouldReadExternalActivationResponseShape() throws Exception {
        String externalJson = """
                {"respuesta":{"estatus":0,"error":{"codigoError":"        ","descError":""},"datos":{"tranId":"ALTADCTA","numTask":"0411410002159 ","registros":{"numSecAc":"1348262104","clabe":"166180013482621049","estatus":"000","descrip":"PROCESO CORRECTO              "}}}}
                """;

        AccountActivationResponseDto response = objectMapper.readValue(
                externalJson,
                AccountActivationResponseDto.class
        );

        assertThat(response.respuesta().estatus()).isZero();
        assertThat(response.respuesta().datos().numTask()).isEqualTo("0411410002159 ");
        assertThat(response.respuesta().datos().registros().clabe()).isEqualTo("166180013482621049");
        assertThat(response.respuesta().datos().registros().descrip()).startsWith("PROCESO CORRECTO");
    }
}
