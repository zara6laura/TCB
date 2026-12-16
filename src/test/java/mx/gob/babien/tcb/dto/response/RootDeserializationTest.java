package mx.gob.babien.tcb.dto.response;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

class RootDeserializationTest {
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    @Test
    void shouldDeserializeAltaClienteWhenRegistrosIsObject() throws Exception {
        String rawResponse = """
                {
                  "respuesta": {
                    "estatus": 0,
                    "error": {
                      "codigoError": "        ",
                      "descError": ""
                    },
                    "datos": {
                      "tranId": "ALTAPERS",
                      "numTask": "0417580000844 ",
                      "registros": {
                        "idCliente": "0023793064",
                        "riesgo": "AR01",
                        "estatus": "000",
                        "descrip": "PROCESO CORRECTO              "
                      }
                    }
                  }
                }
                """;

        Root root = OBJECT_MAPPER.readValue(rawResponse, Root.class);

        assertThat(root.getRespuesta()).isNotNull();
        assertThat(root.getRespuesta().getDatos()).isNotNull();
        assertThat(root.getRespuesta().getDatos().getRegistros()).hasSize(1);
        RegistroDto registro = root.getRespuesta().getDatos().getRegistros().get(0);
        assertThat(registro.getIdCliente()).isEqualTo("0023793064");
        assertThat(registro.getRiesgo()).isEqualTo("AR01");
    }

    @Test
    void shouldDeserializeAltaClienteWhenKeysUseDifferentCase() throws Exception {
        String rawResponse = """
                {
                  "respuesta": {
                    "estatus": 0,
                    "datos": {
                      "Registros": {
                        "IDCLIENTE": "0023793064",
                        "Riesgo": "AR01"
                      }
                    }
                  }
                }
                """;

        Root root = OBJECT_MAPPER.readValue(rawResponse, Root.class);

        assertThat(root.getRespuesta().getDatos().getRegistros()).hasSize(1);
        RegistroDto registro = root.getRespuesta().getDatos().getRegistros().get(0);
        assertThat(registro.getIdCliente()).isEqualTo("0023793064");
        assertThat(registro.getRiesgo()).isEqualTo("AR01");
    }
}
