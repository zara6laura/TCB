package mx.gob.babien.tcb.dto.request;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.Test;

class AltaClienteRequestDtoValidationTest {
    @Test
    void shouldAcceptUnaccentedLettersAndSpacesInNames() {
        try (ValidatorFactory factory = Validation.buildDefaultValidatorFactory()) {
            Validator validator = factory.getValidator();

            assertThat(validator.validateValue(AltaClienteRequestDto.class, "nombre", "Maria Jose")).isEmpty();
            assertThat(validator.validateValue(AltaClienteRequestDto.class, "primApe", "De la Cruz")).isEmpty();
            assertThat(validator.validateValue(AltaClienteRequestDto.class, "seguApe", "Munoz")).isEmpty();
        }
    }

    @Test
    void shouldRejectDigitsAndPunctuationInNames() {
        try (ValidatorFactory factory = Validation.buildDefaultValidatorFactory()) {
            Validator validator = factory.getValidator();

            assertThat(validator.validateValue(AltaClienteRequestDto.class, "nombre", "María")).isNotEmpty();
            assertThat(validator.validateValue(AltaClienteRequestDto.class, "primApe", "De-la-Cruz")).isNotEmpty();
            assertThat(validator.validateValue(AltaClienteRequestDto.class, "seguApe", "Muñoz.")).isNotEmpty();
        }
    }

    @Test
    void shouldRejectIdentificationNumbersLongerThanThirtyCharacters() {
        try (ValidatorFactory factory = Validation.buildDefaultValidatorFactory()) {
            Validator validator = factory.getValidator();

            assertThat(validator.validateValue(AltaClienteRequestDto.class, "numId", "A".repeat(31))).isNotEmpty();
        }
    }
}
