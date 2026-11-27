package mx.gob.babien.tcb.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class CodigoEstadoRespuestaDto {
    @JsonProperty("estatus")
    private String estatus;
    @JsonProperty("mensaje")
    private String mensaje;
    @JsonProperty("ResponseBansefi")
    private CodigoEstadoRegistroDto responseBansefi;
}
