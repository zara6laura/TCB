package mx.gob.babien.tcb.dto.request;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class CodigoPostalRequestDto {
    @JsonProperty("CODPOSTAL")
    @NotBlank(message = "El código postal es obligatorio.")
    @Pattern(regexp = "^\\d{5}$", message = "El código postal debe contener 5 dígitos.")
    private String codPostal;
}
