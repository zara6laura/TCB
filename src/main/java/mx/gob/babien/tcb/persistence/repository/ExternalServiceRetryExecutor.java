package mx.gob.babien.tcb.persistence.repository;

import java.util.concurrent.Callable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClientException;

@Component
public class ExternalServiceRetryExecutor {
    private static final Logger LOGGER = LoggerFactory.getLogger(ExternalServiceRetryExecutor.class);
    private final int maxAttempts;
    private final long initialBackoffMs;
    private final long maxBackoffMs;

    public ExternalServiceRetryExecutor(
            @Value("${app.http.client.retry.max-attempts:3}") int maxAttempts,
            @Value("${app.http.client.retry.initial-backoff-ms:200}") long initialBackoffMs,
            @Value("${app.http.client.retry.max-backoff-ms:1000}") long maxBackoffMs
    ) {
        this.maxAttempts = Math.max(1, maxAttempts);
        this.initialBackoffMs = Math.max(0L, initialBackoffMs);
        this.maxBackoffMs = Math.max(this.initialBackoffMs, maxBackoffMs);
    }

    public <T> T execute(Callable<T> action, String operation, String url) {
        long backoffMs = initialBackoffMs;
        int attempt = 1;
        while (true) {
            try {
                return action.call();
            } catch (HttpClientErrorException exception) {
                throw exception;
            } catch (ResourceAccessException | HttpServerErrorException exception) {
                if (attempt >= maxAttempts) {
                    throw exception;
                }
                LOGGER.warn(
                        "Reintentando operación {} en [{}] por error transitorio (intento {}/{}).",
                        operation,
                        url,
                        attempt,
                        maxAttempts
                );
                sleep(backoffMs);
                backoffMs = nextBackoff(backoffMs);
                attempt++;
            } catch (RestClientException exception) {
                if (attempt >= maxAttempts) {
                    throw exception;
                }
                LOGGER.warn(
                        "Reintentando operación {} en [{}] por error de cliente HTTP (intento {}/{}).",
                        operation,
                        url,
                        attempt,
                        maxAttempts
                );
                sleep(backoffMs);
                backoffMs = nextBackoff(backoffMs);
                attempt++;
            } catch (RuntimeException exception) {
                throw exception;
            } catch (Exception exception) {
                throw new IllegalStateException("Error inesperado durante la ejecución de llamada externa.", exception);
            }
        }
    }

    private long nextBackoff(long currentBackoff) {
        if (currentBackoff <= 0L) {
            return 0L;
        }
        return Math.min(maxBackoffMs, currentBackoff * 2L);
    }

    private static void sleep(long backoffMs) {
        if (backoffMs <= 0L) {
            return;
        }
        try {
            Thread.sleep(backoffMs);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Retry interrumpido.", exception);
        }
    }
}
