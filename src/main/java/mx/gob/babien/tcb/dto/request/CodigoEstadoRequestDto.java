package mx.gob.babien.tcb.dto.request;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class CodigoEstadoRequestDto {
    @JsonProperty("CODESTADO")
    @NotNull(message = "El código de estado es obligatorio.")
    @Min(value = 1, message = "El código de estado debe ser mayor o igual a 1.")
    @Max(value = 32, message = "El código de estado debe ser menor o igual a 32.")
    private Integer codEstado;
}
