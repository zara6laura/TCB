package mx.gob.babien.tcb.dto.response;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

@JsonIgnoreProperties(ignoreUnknown = true)
public record AccountActivationResponseDto(
        @JsonProperty("respuesta") Respuesta respuesta
) {
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Respuesta(
            @JsonProperty("estatus") Integer estatus,
            @JsonProperty("error") ErrorServicio error,
            @JsonProperty("datos") Datos datos
    ) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record ErrorServicio(
            @JsonProperty("codigoError") String codigoError,
            @JsonProperty("descError") String descError
    ) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Datos(
            @JsonProperty("tranId") String tranId,
            @JsonProperty("numTask") String numTask,
            @JsonProperty("registros") Registro registros
    ) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Registro(
            @JsonProperty("numSecAc") String numSecAc,
            @JsonProperty("clabe") String clabe,
            @JsonProperty("estatus") String estatus,
            @JsonProperty("descrip") String descrip
    ) {
    }
}
