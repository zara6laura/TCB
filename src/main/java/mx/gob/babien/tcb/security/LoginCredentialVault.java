package mx.gob.babien.tcb.security;

import java.time.Duration;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class LoginCredentialVault {
    private static final long MIN_TTL_SECONDS = 60L;
    private final long ttlSeconds;
    private final ConcurrentMap<String, Entry> entries = new ConcurrentHashMap<>();

    public LoginCredentialVault(@Value("${server.servlet.session.timeout:5m}") Duration sessionTimeout) {
        long configured = sessionTimeout == null ? 300L : sessionTimeout.getSeconds();
        this.ttlSeconds = Math.max(MIN_TTL_SECONDS, configured);
    }

    public String store(String usuario, String contrasenia) {
        String reference = UUID.randomUUID().toString();
        long expiresAtEpochSecond = currentEpochSecond() + ttlSeconds;
        entries.put(reference, new Entry(
                new Credentials(Objects.requireNonNull(usuario), Objects.requireNonNull(contrasenia)),
                expiresAtEpochSecond
        ));
        return reference;
    }

    public Credentials resolve(String reference) {
        if (reference == null || reference.isBlank()) {
            return null;
        }
        Entry entry = entries.get(reference);
        if (entry == null) {
            return null;
        }
        if (entry.expiresAtEpochSecond < currentEpochSecond()) {
            entries.remove(reference);
            return null;
        }
        long refreshedExpiry = currentEpochSecond() + ttlSeconds;
        entries.put(reference, new Entry(entry.credentials, refreshedExpiry));
        return entry.credentials;
    }

    public void invalidate(String reference) {
        if (reference == null || reference.isBlank()) {
            return;
        }
        entries.remove(reference);
    }

    private static long currentEpochSecond() {
        return System.currentTimeMillis() / 1000L;
    }

    private record Entry(Credentials credentials, long expiresAtEpochSecond) {
    }

    public record Credentials(String usuario, String contrasenia) {
    }
}
