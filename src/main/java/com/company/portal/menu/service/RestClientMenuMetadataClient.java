package com.company.portal.menu.service;

import java.net.URI;
import java.time.Duration;
import java.util.Locale;
import java.util.Set;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import com.company.portal.common.exception.ApiException;
import com.company.portal.common.exception.ErrorCode;
import com.company.portal.menu.dto.MenuMetadataSnapshot;
import com.company.portal.system.domain.SystemEntity;
import com.company.portal.system.service.ExternalIntegrationNetworkPolicy;

import java.net.http.HttpClient;

@Component
public class RestClientMenuMetadataClient implements MenuMetadataClient {

    private static final Set<String> LOOPBACK_HOSTS = Set.of("localhost", "127.0.0.1", "::1", "[::1]");

    private final RestClient restClient;
    private final ExternalIntegrationNetworkPolicy networkPolicy;

    public RestClientMenuMetadataClient(
            RestClient.Builder builder,
            @Value("${portal.menu-sync.connect-timeout-ms:3000}") long connectTimeoutMs,
            @Value("${portal.menu-sync.read-timeout-ms:10000}") long readTimeoutMs,
            ExternalIntegrationNetworkPolicy networkPolicy) {
        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofMillis(connectTimeoutMs))
                .build();
        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(Duration.ofMillis(readTimeoutMs));

        this.restClient = builder.requestFactory(requestFactory).build();
        this.networkPolicy = networkPolicy;
    }

    @Override
    public MenuMetadataSnapshot fetchSnapshot(SystemEntity system) {
        String menuApiPath = system.getMenuApiPath();
        String path = (menuApiPath == null || menuApiPath.isBlank()) ? MENU_METADATA_PATH : menuApiPath;
        URI requestUri = URI.create(system.getBaseUrl()).resolve(path);
        String scheme = requestUri.getScheme();
        String host = requestUri.getHost();
        if (!"https".equalsIgnoreCase(scheme)
            && !(networkPolicy.isLocalDevelopment() && host != null
                && LOOPBACK_HOSTS.contains(host.toLowerCase(Locale.ROOT)))) {
            throw new ApiException(ErrorCode.INSECURE_MENU_ENDPOINT);
        }

        return restClient.get()
                .uri(requestUri)
                .header(HttpHeaders.ACCEPT, "application/json")
                .retrieve()
                .body(MenuMetadataSnapshot.class);
    }
}
