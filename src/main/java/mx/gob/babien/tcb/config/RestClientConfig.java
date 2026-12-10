package mx.gob.babien.tcb.config;

import java.time.Duration;
import org.apache.hc.client5.http.config.RequestConfig;
import org.apache.hc.client5.http.impl.classic.CloseableHttpClient;
import org.apache.hc.client5.http.impl.classic.HttpClients;
import org.apache.hc.client5.http.impl.io.PoolingHttpClientConnectionManagerBuilder;
import org.apache.hc.core5.util.Timeout;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.HttpComponentsClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

@Configuration
public class RestClientConfig {
    private final Duration connectTimeout;
    private final Duration readTimeout;
    private final Duration connectionRequestTimeout;
    private final int maxConnections;
    private final int maxConnectionsPerRoute;

    public RestClientConfig(
            @Value("${app.http.client.connect-timeout:10s}") Duration connectTimeout,
            @Value("${app.http.client.read-timeout:30s}") Duration readTimeout,
            @Value("${app.http.client.connection-request-timeout:2s}") Duration connectionRequestTimeout,
            @Value("${app.http.client.max-connections:${app.http.client.executor-threads:200}}") int maxConnections,
            @Value("${app.http.client.max-connections-per-route:50}") int maxConnectionsPerRoute
    ) {
        this.connectTimeout = connectTimeout;
        this.readTimeout = readTimeout;
        this.connectionRequestTimeout = connectionRequestTimeout;
        this.maxConnections = maxConnections;
        this.maxConnectionsPerRoute = maxConnectionsPerRoute;
    }

    @Bean
    CloseableHttpClient pooledHttpClient() {
        RequestConfig requestConfig = RequestConfig.custom()
                .setConnectTimeout(Timeout.ofMilliseconds(connectTimeout.toMillis()))
                .setResponseTimeout(Timeout.ofMilliseconds(readTimeout.toMillis()))
                .setConnectionRequestTimeout(Timeout.ofMilliseconds(connectionRequestTimeout.toMillis()))
                .build();

        return HttpClients.custom()
                .setConnectionManager(
                        PoolingHttpClientConnectionManagerBuilder.create()
                                .setMaxConnTotal(maxConnections)
                                .setMaxConnPerRoute(maxConnectionsPerRoute)
                                .build()
                )
                .setDefaultRequestConfig(requestConfig)
                .evictExpiredConnections()
                .build();
    }

    @Bean
    RestClient restClient(RestClient.Builder builder, CloseableHttpClient pooledHttpClient) {
        HttpComponentsClientHttpRequestFactory requestFactory = new HttpComponentsClientHttpRequestFactory(pooledHttpClient);
        requestFactory.setConnectTimeout(connectTimeout);
        return builder.requestFactory(requestFactory).build();
    }
}
