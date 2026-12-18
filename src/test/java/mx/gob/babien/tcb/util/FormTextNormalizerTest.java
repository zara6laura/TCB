package mx.gob.babien.tcb.util;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class FormTextNormalizerTest {
    @Test
    void shouldRemoveAccentsAndSpecialCharacters() {
        assertThat(FormTextNormalizer.sanitize("José Ñúñez!@#  123"))
                .isEqualTo("Jose Nunez 123");
    }

    @Test
    void shouldReturnNullWithoutCreatingAValue() {
        assertThat(FormTextNormalizer.sanitize(null)).isNull();
    }
}
