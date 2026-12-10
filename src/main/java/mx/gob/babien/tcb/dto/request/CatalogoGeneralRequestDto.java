package mx.gob.babien.tcb.dto.request;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class CatalogoGeneralRequestDto {
    @JsonProperty("COD_TBL_REF")
    @NotBlank(message = "El código de tabla de referencia es obligatorio.")
    @Pattern(regexp = "^\\d{5}$", message = "El código de tabla de referencia debe contener 5 dígitos.")
    private String codTblRef;
    @JsonProperty("COD_APLCCN_SUBAPL")
    @NotBlank(message = "El código de aplicación/subaplicación es obligatorio.")
    @Size(max = 10, message = "El código de aplicación/subaplicación no debe exceder 10 caracteres.")
    private String codAplccnSubapl;
    @JsonProperty("numeropagina")
    @NotBlank(message = "El número de página es obligatorio.")
    @Pattern(regexp = "^\\d{1,3}$", message = "El número de página debe ser numérico.")
    private String numeroPagina;

}
