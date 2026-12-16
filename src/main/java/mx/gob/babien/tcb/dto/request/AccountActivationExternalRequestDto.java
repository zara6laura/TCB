package mx.gob.babien.tcb.dto.request;

import com.fasterxml.jackson.annotation.JsonProperty;

public record AccountActivationExternalRequestDto(
        @JsonProperty("ID-USUARIO") String idUsuario,
        @JsonProperty("NUM-SUC") String numSucursal,
        @JsonProperty("ID-INTERNO") String idInterno,
        @JsonProperty("ID-TRFA") String idTrfa
) {
}
