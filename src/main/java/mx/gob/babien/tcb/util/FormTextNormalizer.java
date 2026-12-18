package mx.gob.babien.tcb.util;

import java.lang.reflect.Field;
import java.text.Normalizer;

public final class FormTextNormalizer {
    private FormTextNormalizer() {
    }

    public static String sanitize(String value) {
        if (value == null) {
            return null;
        }
        String normalized = Normalizer.normalize(value, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .replace('ñ', 'n')
                .replace('Ñ', 'N')
                .replaceAll("[^A-Za-z0-9 ]", "")
                .replaceAll(" +", " ");
        return normalized.trim();
    }

    public static void sanitizeStringFields(Object target) {
        if (target == null) {
            return;
        }
        Class<?> type = target.getClass();
        while (type != null && type != Object.class) {
            for (Field field : type.getDeclaredFields()) {
                if (field.getType() == String.class) {
                    try {
                        field.setAccessible(true);
                        Object value = field.get(target);
                        if (value instanceof String text) {
                            field.set(target, sanitize(text));
                        }
                    } catch (IllegalAccessException ignored) {
                        // The field remains unchanged if reflection cannot access it.
                    }
                }
            }
            type = type.getSuperclass();
        }
    }
}
