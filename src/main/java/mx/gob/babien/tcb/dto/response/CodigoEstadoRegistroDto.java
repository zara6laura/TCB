package mx.gob.babien.tcb.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class CodigoEstadoRegistroDto {
    @JsonProperty("CODLOCALIDAD")
    private String codLocalidad;
    @JsonProperty("NOMLOCALIDAD")
    private String nomLocalidad;
    @JsonProperty("CODCIUDAD")
    private String codCiudad;
    @JsonProperty("NOMCIUDAD")
    private String nomCiudad;
    @JsonProperty("CODESTADO")
    private String codEstado;
    @JsonProperty("NOMESTADO")
    private String nomEstado;
    @JsonProperty("CODPAIS")
    private String codPais;
    @JsonProperty("NOMPAIS")
    private String nomPais;
}
