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
public class LoginPerfilDto {
    @JsonProperty("id")
    @JsonAlias({"ID", "perfilId"})
    private Integer id;

    @JsonProperty("aplicativo")
    @JsonAlias({"APLICATIVO", "nombrePerfil"})
    private String aplicativo;
}
