package mx.gob.babien.tcb.dto.login;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class LoginRespuestaDssDto {
    @JsonProperty("estatus")
    @JsonAlias({"ESTATUS"})
    private Integer estatus;

    @JsonProperty("expediente")
    @JsonAlias({"EXPEDIENTE"})
    private Integer expediente;

    @JsonProperty("datos")
    @JsonAlias({"DATOS"})
    private LoginDatosDssDto datos;

    @JsonProperty("error")
    @JsonAlias({"ERROR"})
    private Object error;
}
