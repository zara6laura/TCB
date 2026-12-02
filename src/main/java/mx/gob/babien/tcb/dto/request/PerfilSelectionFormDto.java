package mx.gob.babien.tcb.dto.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class PerfilSelectionFormDto {
    @NotNull(message = "Debes seleccionar un perfil válido.")
    @Min(value = 1, message = "Debes seleccionar un perfil válido.")
    private Integer perfil;
}
