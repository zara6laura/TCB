package mx.gob.babien.tcb.dto.request;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class ClienteLookupFormDto {
    @Size(max = 30, message = "La Id. Interna excede la longitud permitida.")
    @Pattern(
            regexp = "^[a-zA-Z0-9._\\-\\s]*$",
            message = "La Id. Interna contiene caracteres no permitidos."
    )
    private String idCte;

    @Size(max = 80, message = "El tipo de cuenta excede la longitud permitida.")
    private String tipo;
}
