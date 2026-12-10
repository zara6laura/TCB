package mx.gob.babien.tcb.security;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.Base64;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class LoginCredentialVault {
    private static final Logger LOGGER = LoggerFactory.getLogger(LoginCredentialVault.class);
    private static final long MIN_TTL_SECONDS = 60L;
    private static final int GCM_TAG_LENGTH_BITS = 128;
    private static final int GCM_IV_LENGTH_BYTES = 12;
    private final long ttlSeconds;
    private final int maxEntries;
    private final SecretKeySpec secretKey;
    private final SecureRandom secureRandom = new SecureRandom();
    private final ConcurrentMap<String, Entry> entries = new ConcurrentHashMap<>();
    private final ConcurrentLinkedQueue<String> insertionOrder = new ConcurrentLinkedQueue<>();

    public LoginCredentialVault(
            @Value("${server.servlet.session.timeout:5m}") Duration sessionTimeout,
            @Value("${login.session.crypto.secret:}") String configuredSecret,
            @Value("${login.session.vault.max-entries:10000}") int maxEntries
    ) {
        long configured = sessionTimeout == null ? 300L : sessionTimeout.getSeconds();
        this.ttlSeconds = Math.max(MIN_TTL_SECONDS, configured);
        this.secretKey = new SecretKeySpec(resolveSecretBytes(configuredSecret), "AES");
        this.maxEntries = Math.max(1000, maxEntries);
    }

    public String store(String usuario, String contrasenia) {
        purgeExpiredEntries();
        String reference = UUID.randomUUID().toString();
        long expiresAtEpochSecond = currentEpochSecond() + ttlSeconds;
        EncryptedPassword encryptedPassword = encryptPassword(Objects.requireNonNull(contrasenia));
        entries.put(reference, new Entry(Objects.requireNonNull(usuario), encryptedPassword.encrypted(), encryptedPassword.iv(), expiresAtEpochSecond));
        insertionOrder.offer(reference);
        evictOverflowEntries();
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
            removeAndWipe(reference, entry);
            return null;
        }
        long refreshedExpiry = currentEpochSecond() + ttlSeconds;
        entries.put(reference, new Entry(entry.usuario, entry.encryptedPassword, entry.iv, refreshedExpiry));
        return new Credentials(entry.usuario, decryptPassword(entry.encryptedPassword, entry.iv));
    }

    public void invalidate(String reference) {
        if (reference == null || reference.isBlank()) {
            return;
        }
        Entry entry = entries.remove(reference);
        wipeEntry(entry);
    }

    @Scheduled(fixedDelayString = "${login.session.vault.cleanup-interval-ms:60000}")
    public void purgeExpiredEntries() {
        long now = currentEpochSecond();
        entries.forEach((reference, entry) -> {
            if (entry.expiresAtEpochSecond < now && entries.remove(reference, entry)) {
                wipeEntry(entry);
            }
        });
        evictOverflowEntries();
    }

    private static long currentEpochSecond() {
        return System.currentTimeMillis() / 1000L;
    }

    private void evictOverflowEntries() {
        while (entries.size() > maxEntries) {
            String oldestReference = insertionOrder.poll();
            if (oldestReference == null) {
                return;
            }
            Entry removed = entries.remove(oldestReference);
            if (removed != null) {
                wipeEntry(removed);
                LOGGER.warn("Se eliminó una credencial en memoria por límite de capacidad del vault.");
            }
        }
    }

    private void removeAndWipe(String reference, Entry entry) {
        entries.remove(reference);
        wipeEntry(entry);
    }

    private void wipeEntry(Entry entry) {
        if (entry == null) {
            return;
        }
        wipe(entry.encryptedPassword);
        wipe(entry.iv);
    }

    private EncryptedPassword encryptPassword(String rawPassword) {
        try {
            byte[] iv = new byte[GCM_IV_LENGTH_BYTES];
            secureRandom.nextBytes(iv);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, secretKey, new GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv));
            byte[] encrypted = cipher.doFinal(rawPassword.getBytes(StandardCharsets.UTF_8));
            return new EncryptedPassword(encrypted, iv);
        } catch (GeneralSecurityException exception) {
            throw new IllegalStateException("No fue posible cifrar credenciales de sesión.", exception);
        }
    }

    private String decryptPassword(byte[] encryptedPassword, byte[] iv) {
        try {
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, secretKey, new GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv));
            byte[] decrypted = cipher.doFinal(encryptedPassword);
            return new String(decrypted, StandardCharsets.UTF_8);
        } catch (GeneralSecurityException exception) {
            throw new IllegalStateException("No fue posible descifrar credenciales de sesión.", exception);
        }
    }

    private byte[] resolveSecretBytes(String configuredSecret) {
        if (configuredSecret == null || configuredSecret.isBlank()) {
            byte[] randomSecret = new byte[32];
            secureRandom.nextBytes(randomSecret);
            LOGGER.warn("No se configuró login.session.crypto.secret; se utilizará una llave efímera en memoria.");
            return randomSecret;
        }
        String normalized = configuredSecret.trim();
        if (normalized.matches("(?i)^[0-9a-f]{64}$")) {
            return hexToBytes(normalized);
        }
        try {
            byte[] base64Decoded = Base64.getDecoder().decode(normalized);
            if (base64Decoded.length >= 16) {
                return normalizeKeyLength(base64Decoded);
            }
        } catch (IllegalArgumentException ignored) {
            // Fallback to hash below.
        }
        byte[] utf8 = normalized.getBytes(StandardCharsets.UTF_8);
        return normalizeKeyLength(utf8);
    }

    private byte[] normalizeKeyLength(byte[] source) {
        if (source.length == 16 || source.length == 24 || source.length == 32) {
            return source;
        }
        try {
            return MessageDigest.getInstance("SHA-256").digest(source);
        } catch (GeneralSecurityException exception) {
            throw new IllegalStateException("No fue posible derivar la llave de cifrado para sesión.", exception);
        }
    }

    private static byte[] hexToBytes(String hex) {
        int length = hex.length();
        byte[] bytes = new byte[length / 2];
        for (int i = 0; i < length; i += 2) {
            bytes[i / 2] = (byte) Integer.parseInt(hex.substring(i, i + 2), 16);
        }
        return bytes;
    }

    private static void wipe(byte[] value) {
        if (value == null) {
            return;
        }
        java.util.Arrays.fill(value, (byte) 0);
    }

    private record EncryptedPassword(byte[] encrypted, byte[] iv) {
    }

    private static final class Entry {
        private final String usuario;
        private final byte[] encryptedPassword;
        private final byte[] iv;
        private final long expiresAtEpochSecond;

        private Entry(String usuario, byte[] encryptedPassword, byte[] iv, long expiresAtEpochSecond) {
            this.usuario = usuario;
            this.encryptedPassword = encryptedPassword;
            this.iv = iv;
            this.expiresAtEpochSecond = expiresAtEpochSecond;
        }
    }

    public record Credentials(String usuario, String contrasenia) {
    }
}
