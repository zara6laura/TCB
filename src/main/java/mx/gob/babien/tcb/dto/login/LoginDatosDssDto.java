package mx.gob.babien.tcb.dto.login;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.ArrayList;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class LoginDatosDssDto {
    @JsonProperty("perfil")
    @JsonAlias({"PERFIL", "perfiles"})
    private List<LoginPerfilDto> perfil = new ArrayList<>();

    @JsonProperty("cierreSesion")
    @JsonAlias({"CIERRE_SESION", "menu"})
    private Object cierreSesion;
}
