package mx.gob.babien.tcb.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class AccountActivationRequestDto {
    @NotBlank(message = "El número de sucursal es obligatorio.")
    @Pattern(regexp = "^[0-9]{4}$", message = "El número de sucursal debe tener cuatro dígitos.")
    private String numSucursal;

    @NotBlank(message = "La Id. Interna es obligatoria.")
    @Size(max = 30, message = "La Id. Interna excede la longitud permitida.")
    @Pattern(regexp = "^[a-zA-Z0-9._\\-\\s]+$", message = "La Id. Interna contiene caracteres no permitidos.")
    private String idInterno;

    @NotBlank(message = "La tarifa es obligatoria.")
    @Pattern(regexp = "^[a-zA-Z0-9]{11}$", message = "La tarifa seleccionada no es válida.")
    private String idTrfa;
}
