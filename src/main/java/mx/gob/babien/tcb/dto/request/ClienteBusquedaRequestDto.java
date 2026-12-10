package mx.gob.babien.tcb.dto.request;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class ClienteBusquedaRequestDto {
    @JsonProperty("ACCION")
    @Size(max = 1, message = "La acción debe contener un carácter.")
    @Pattern(regexp = "^[CN]?$", message = "La acción debe ser C o N.")
    private String accion;
    @JsonProperty("CURP")
    @Size(max = 18, message = "La CURP no debe exceder 18 caracteres.")
    private String curp;
    @JsonProperty("NOMBRE")
    @Size(max = 60, message = "El nombre no debe exceder 60 caracteres.")
    private String nombre;
    @JsonProperty("APAT")
    @Size(max = 60, message = "El apellido paterno no debe exceder 60 caracteres.")
    private String apat;
    @JsonProperty("AMAT")
    @Size(max = 60, message = "El apellido materno no debe exceder 60 caracteres.")
    private String amat;
    @JsonProperty("GENERO")
    @Size(max = 1, message = "El género debe contener un carácter.")
    @Pattern(regexp = "^[HM]?$", message = "El género debe ser H o M.")
    private String genero;
    @JsonProperty("INDPAGINACION")
    @Size(max = 1, message = "El indicador de paginación debe contener un carácter.")
    private String indPaginacion;
    @JsonProperty("IDCTE")
    @Size(max = 20, message = "La Id. Interna no debe exceder 20 caracteres.")
    private String idCte;

}
