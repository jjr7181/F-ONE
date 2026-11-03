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
import com.company.portal.common.security.HmacRequestSigner;
import com.company.portal.menu.dto.MenuMetadataSnapshot;
import com.company.portal.system.domain.SystemEntity;
import com.company.portal.system.service.SystemIntegrationCredentialService;
import com.company.portal.system.service.SystemIntegrationCredentialService.SigningCredential;

import java.net.http.HttpClient;

@Component
public class RestClientMenuMetadataClient implements MenuMetadataClient {

    private static final String MENU_METADATA_PATH = "/api/portal/menus";
    private static final Set<String> LOOPBACK_HOSTS = Set.of("localhost", "127.0.0.1", "::1", "[::1]");

    private final RestClient restClient;
    private final SystemIntegrationCredentialService credentialService;
    private final HmacRequestSigner requestSigner;

    public RestClientMenuMetadataClient(
            RestClient.Builder builder,
            SystemIntegrationCredentialService credentialService,
            HmacRequestSigner requestSigner,
            @Value("${portal.menu-sync.connect-timeout-ms:3000}") long connectTimeoutMs,
            @Value("${portal.menu-sync.read-timeout-ms:10000}") long readTimeoutMs) {
        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofMillis(connectTimeoutMs))
                .build();
        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(Duration.ofMillis(readTimeoutMs));

        this.restClient = builder.requestFactory(requestFactory).build();
        this.credentialService = credentialService;
        this.requestSigner = requestSigner;
    }

    @Override
    public MenuMetadataSnapshot fetchSnapshot(SystemEntity system) {
        URI requestUri = URI.create(system.getBaseUrl()).resolve(MENU_METADATA_PATH);
        String scheme = requestUri.getScheme();
        String host = requestUri.getHost();
        if (!"https".equalsIgnoreCase(scheme)
                && (host == null || !LOOPBACK_HOSTS.contains(host.toLowerCase(Locale.ROOT)))) {
            throw new ApiException(ErrorCode.INSECURE_MENU_ENDPOINT);
        }

        SigningCredential credential = credentialService.getSigningCredential(system.getSystemId());
        HmacRequestSigner.SignatureHeaders signature = requestSigner.sign(
                credential.apiKeyId(),
                credential.apiSecret(),
                "GET",
                requestUri,
                new byte[0]);

        return restClient.get()
                .uri(requestUri)
                .header("X-Portal-API-Key", signature.apiKeyId())
                .header("X-Portal-Timestamp", signature.timestamp())
                .header("X-Portal-Nonce", signature.nonce())
                .header("X-Portal-Signature", signature.signature())
                .header(HttpHeaders.ACCEPT, "application/json")
                .retrieve()
                .body(MenuMetadataSnapshot.class);
    }
}
