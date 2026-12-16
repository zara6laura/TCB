package mx.gob.babien.tcb.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record AccountClientLookupRequestDto(
        @NotBlank(message = "La Id. Interna es obligatoria.")
        @Pattern(regexp = "^[0-9]{10}$", message = "La Id. Interna debe tener exactamente 10 dígitos.")
        String idCte,
        @Size(max = 80, message = "El tipo de cuenta excede la longitud permitida.")
        String tipo
) {
}
