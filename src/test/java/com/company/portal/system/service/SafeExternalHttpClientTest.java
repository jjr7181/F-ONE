package com.company.portal.system.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;

class SafeExternalHttpClientTest {

    private final ExternalIntegrationNetworkPolicy strictPolicy =
            new ExternalIntegrationNetworkPolicy(new MockEnvironment(), "");
    private final SafeExternalHttpClient client = new SafeExternalHttpClient(strictPolicy);

    @Test
    void blocksLoopbackBeforeOpeningConnection() {
        assertThrows(IOException.class, () -> client.get(URI.create("http://127.0.0.1/"), Map.of()));
    }

    @Test
    void blocksPrivateIframeAddressesWithoutFetchingThem() {
        assertThrows(IOException.class, () -> client.validatePublicAddress(URI.create("https://127.0.0.1/embed")));
        assertThrows(IOException.class, () -> client.validatePublicAddress(URI.create("https://192.168.1.1/embed")));
    }

    @Test
    void blocksLinkLocalMetadataAddressBeforeOpeningConnection() {
        assertThrows(IOException.class,
                () -> client.get(URI.create("http://169.254.169.254/latest/meta-data/"), Map.of()));
    }

    @Test
    void blocksNonStandardPorts() {
        assertThrows(IOException.class, () -> client.get(URI.create("https://example.com:8443/"), Map.of()));
    }

    @Test
    void blocksSchemePortConfusion() {
        assertThrows(IOException.class, () -> client.get(URI.create("http://example.com:443/"), Map.of()));
        assertThrows(IOException.class, () -> client.get(URI.create("https://example.com:80/"), Map.of()));
    }

    @Test
    void allowsHttpLoopbackAndPrivateAddressesOnNonStandardPortsInLocalDevelopment() throws Exception {
        SafeExternalHttpClient devClient = new SafeExternalHttpClient(new ExternalIntegrationNetworkPolicy(
                new MockEnvironment().withProperty("spring.profiles.active", "local"), ""));
        devClient.validatePublicAddress(URI.create("http://127.0.0.1:8090/"));
        devClient.validatePublicAddress(URI.create("http://192.168.0.100:8080/"));
        devClient.validatePublicAddress(URI.create("https://192.168.0.100:8443/"));
    }

    @Test
    void postsJsonBodyAndServerOnlyHeaderOverLocalDevelopmentHttp() throws Exception {
        SafeExternalHttpClient devClient = new SafeExternalHttpClient(new ExternalIntegrationNetworkPolicy(
                new MockEnvironment().withProperty("spring.profiles.active", "local"), ""));
        AtomicReference<String> captured = new AtomicReference<>();
        HttpServer server = HttpServer.create(
                new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.createContext("/api/auth/f-one/login", exchange -> {
            captured.set(exchange.getRequestMethod() + " "
                    + exchange.getRequestURI().getRawPath() + "\n"
                    + exchange.getRequestHeaders().getFirst("X-FONE-Integration-Key") + "\n"
                    + new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            byte[] body = "{\"success\":true}".getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
        server.start();
        try {
            var response = devClient.postJson(
                    URI.create("http://127.0.0.1:" + server.getAddress().getPort()
                            + "/api/auth/f-one/login"),
                    Map.of("X-FONE-Integration-Key", "server-secret"),
                    "{\"employeeNo\":\"1180540\"}");
            assertEquals(200, response.status());
            assertEquals("{\"success\":true}", response.body());
            org.junit.jupiter.api.Assertions.assertTrue(captured.get().contains("POST /api/auth/f-one/login"));
            org.junit.jupiter.api.Assertions.assertTrue(captured.get().contains("server-secret"));
            org.junit.jupiter.api.Assertions.assertTrue(captured.get().contains("\"employeeNo\":\"1180540\""));
        } finally {
            server.stop(0);
        }
    }

    @Test
    void localDevelopmentStillBlocksLinkLocalMetadataAddress() {
        SafeExternalHttpClient devClient = new SafeExternalHttpClient(new ExternalIntegrationNetworkPolicy(
                new MockEnvironment().withProperty("spring.profiles.active", "local"), ""));
        assertThrows(IOException.class,
                () -> devClient.validatePublicAddress(URI.create("http://169.254.169.254/")));
    }

    @Test
    void combinedLocalAndProdProfilesAreTreatedAsProductionAndRejectHttpLoopback() {
        SafeExternalHttpClient prodLikeClient = new SafeExternalHttpClient(new ExternalIntegrationNetworkPolicy(
                new MockEnvironment().withProperty("spring.profiles.active", "local,prod"), ""));
        assertThrows(IOException.class,
                () -> prodLikeClient.get(URI.create("http://127.0.0.1:8090/"), Map.of()));
    }

    @Test
    void approvedInternalTargetAllowsExactHttpsHostAndPortInProduction() throws Exception {
        SafeExternalHttpClient approvedClient = new SafeExternalHttpClient(
                new ExternalIntegrationNetworkPolicy(new MockEnvironment(), "192.168.0.100:8443"));
        approvedClient.validatePublicAddress(URI.create("https://192.168.0.100:8443/"));
    }

    @Test
    void unapprovedPrivateAddressIsBlockedInProductionEvenOverHttps() {
        assertThrows(IOException.class,
                () -> client.validatePublicAddress(URI.create("https://192.168.0.100:8443/")));
    }

    @Test
    void approvalDoesNotExtendToADifferentPortOnTheSameHost() {
        SafeExternalHttpClient approvedClient = new SafeExternalHttpClient(
                new ExternalIntegrationNetworkPolicy(new MockEnvironment(), "192.168.0.100:8443"));
        assertThrows(IOException.class,
                () -> approvedClient.validatePublicAddress(URI.create("https://192.168.0.100:9443/")));
    }
}
