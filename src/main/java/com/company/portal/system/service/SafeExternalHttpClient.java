package com.company.portal.system.service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import javax.net.ssl.SNIHostName;
import javax.net.ssl.SSLParameters;
import javax.net.ssl.SSLSocket;
import javax.net.ssl.SSLSocketFactory;

import org.springframework.stereotype.Component;

@Component
public class SafeExternalHttpClient {

    private static final int CONNECT_TIMEOUT_MS = 3_000;
    private static final int READ_TIMEOUT_MS = 5_000;
    private static final int MAX_HEADER_BYTES = 16 * 1024;
    private static final int MAX_BODY_BYTES = 1024 * 1024;

    private final ExternalIntegrationNetworkPolicy networkPolicy;

    public SafeExternalHttpClient(ExternalIntegrationNetworkPolicy networkPolicy) {
        this.networkPolicy = networkPolicy;
    }

    public void validatePublicAddress(URI uri) throws IOException {
        validateUri(uri);
        resolvePublicIpv4(uri.getHost(), effectivePort(uri));
    }

    public Response get(URI uri, Map<String, String> headers) throws IOException {
        return request("GET", uri, headers, new byte[0]);
    }

    public Response postJson(URI uri, Map<String, String> headers, String body) throws IOException {
        return request("POST", uri, headers, body.getBytes(StandardCharsets.UTF_8));
    }

    private Response request(String method, URI uri, Map<String, String> headers, byte[] body)
            throws IOException {
        validateUri(uri);
        InetAddress address = resolvePublicIpv4(uri.getHost(), effectivePort(uri));
        int port = effectivePort(uri);
        Socket socket = new Socket();
        try {
            socket.connect(new InetSocketAddress(address, port), CONNECT_TIMEOUT_MS);
            socket.setSoTimeout(READ_TIMEOUT_MS);
            Socket connected = socket;
            if ("https".equalsIgnoreCase(uri.getScheme())) {
                SSLSocket tls = (SSLSocket) ((SSLSocketFactory) SSLSocketFactory.getDefault())
                        .createSocket(socket, uri.getHost(), port, true);
                SSLParameters parameters = tls.getSSLParameters();
                parameters.setEndpointIdentificationAlgorithm("HTTPS");
                if (!isIpLiteral(uri.getHost())) {
                    parameters.setServerNames(List.of(new SNIHostName(uri.getHost())));
                }
                tls.setSSLParameters(parameters);
                tls.setSoTimeout(READ_TIMEOUT_MS);
                tls.startHandshake();
                connected = tls;
            }
            writeRequest(connected.getOutputStream(), method, uri, port, headers, body);
            InputStream input = connected.getInputStream();
            byte[] rawHeaders = readHeaders(input);
            ParsedHeaders parsed = parseHeaders(rawHeaders);
            byte[] rawBody = readBody(input);
            byte[] responseBody = parsed.chunked() ? decodeChunked(rawBody) : rawBody;
            if (responseBody.length > MAX_BODY_BYTES) {
                throw new IOException("External response exceeded the size limit");
            }
            return new Response(
                    parsed.status(),
                    parsed.headers(),
                    new String(responseBody, StandardCharsets.UTF_8));
        } finally {
            try {
                socket.close();
            } catch (IOException ignored) {
                // The connection is already unusable after this request.
            }
        }
    }

    private void validateUri(URI uri) throws IOException {
        if (uri == null
                || uri.getHost() == null
                || uri.getRawUserInfo() != null
                || uri.getRawFragment() != null
                || uri.getRawQuery() != null
                || !("http".equalsIgnoreCase(uri.getScheme())
                        || "https".equalsIgnoreCase(uri.getScheme()))) {
            throw new IOException("Only absolute HTTP or HTTPS URLs without credentials are allowed");
        }
        boolean httpAllowed = networkPolicy.isLocalDevelopment();
        if ("http".equalsIgnoreCase(uri.getScheme()) && !httpAllowed) {
            throw new IOException("HTTP is only allowed for external integrations in local/dev environments");
        }
        int port = effectivePort(uri);
        boolean approvedInternal = networkPolicy.isApprovedInternalTarget(uri.getHost(), port);
        if (!networkPolicy.isLocalDevelopment() && !approvedInternal) {
            if (("http".equalsIgnoreCase(uri.getScheme()) && port != 80)
                || ("https".equalsIgnoreCase(uri.getScheme()) && port != 443)) {
                throw new IOException("Only public HTTP/HTTPS ports are allowed");
            }
        }
        String path = uri.getRawPath();
        if (path != null && (path.contains("\r") || path.contains("\n"))) {
            throw new IOException("Invalid request path");
        }
    }

    private InetAddress resolvePublicIpv4(String host, int port) throws IOException {
        boolean loopbackOrPrivateAllowed = networkPolicy.isLocalDevelopment()
                || networkPolicy.isApprovedInternalTarget(host, port);
        InetAddress[] answers = InetAddress.getAllByName(host);
        List<InetAddress> ipv4 = new ArrayList<>();
        for (InetAddress answer : answers) {
            if (answer instanceof Inet4Address) {
                if (!isAddressAllowed(answer.getAddress(), loopbackOrPrivateAllowed)) {
                    throw new IOException("URL resolves to a non-public network address");
                }
                ipv4.add(answer);
            }
        }
        if (ipv4.isEmpty()) {
            throw new IOException("URL must resolve to a public IPv4 address");
        }
        return ipv4.get(0);
    }

    private boolean isAddressAllowed(byte[] bytes, boolean loopbackOrPrivateAllowed) {
        if (isPublicIpv4(bytes)) return true;
        return loopbackOrPrivateAllowed && isLoopbackOrPrivateIpv4(bytes);
    }

    /** Loopback (127.0.0.0/8) and RFC 1918 private ranges only; never link-local, multicast or reserved ranges. */
    private boolean isLoopbackOrPrivateIpv4(byte[] bytes) {
        int first = bytes[0] & 0xff;
        int second = bytes[1] & 0xff;
        if (first == 127) return true;
        if (first == 10) return true;
        if (first == 172 && second >= 16 && second <= 31) return true;
        if (first == 192 && second == 168) return true;
        return false;
    }

    private boolean isPublicIpv4(byte[] bytes) {
        int first = bytes[0] & 0xff;
        int second = bytes[1] & 0xff;
        int third = bytes[2] & 0xff;
        if (first == 0 || first == 10 || first == 127 || first >= 224) return false;
        if (first == 100 && second >= 64 && second <= 127) return false;
        if (first == 169 && second == 254) return false;
        if (first == 172 && second >= 16 && second <= 31) return false;
        if (first == 192 && (second == 168 || (second == 0 && third == 0)
                || (second == 0 && third == 2) || (second == 88 && third == 99)
                || (second == 51 && third == 100))) return false;
        if (first == 198 && (second == 18 || second == 19 || (second == 51 && third == 100))) return false;
        if (first == 203 && second == 0 && third == 113) return false;
        return true;
    }

    private void writeRequest(
            OutputStream output,
            String method,
            URI uri,
            int port,
            Map<String, String> headers,
            byte[] body)
            throws IOException {
        String path = uri.getRawPath();
        if (path == null || path.isEmpty()) path = "/";
        String host = uri.getHost();
        if (port != 80 && port != 443) host += ":" + port;
        StringBuilder request = new StringBuilder()
                .append(method).append(' ').append(path).append(" HTTP/1.1\r\n")
                .append("Host: ").append(host).append("\r\n")
                .append("Connection: close\r\n")
                .append("Accept: application/json\r\n")
                .append("Accept-Encoding: identity\r\n");
        if (body.length > 0) {
            request.append("Content-Type: application/json\r\n")
                    .append("Content-Length: ").append(body.length).append("\r\n");
        }
        for (Map.Entry<String, String> header : headers.entrySet()) {
            if (header.getKey().contains("\r") || header.getKey().contains("\n")
                    || header.getValue().contains("\r") || header.getValue().contains("\n")) {
                throw new IOException("Invalid request header");
            }
            request.append(header.getKey()).append(": ").append(header.getValue()).append("\r\n");
        }
        request.append("\r\n");
        output.write(request.toString().getBytes(StandardCharsets.US_ASCII));
        output.write(body);
        output.flush();
    }

    private byte[] readHeaders(InputStream input) throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        int matched = 0;
        while (bytes.size() < MAX_HEADER_BYTES) {
            int value = input.read();
            if (value < 0) throw new IOException("Incomplete external response headers");
            bytes.write(value);
            matched = switch (matched) {
                case 0 -> value == '\r' ? 1 : 0;
                case 1 -> value == '\n' ? 2 : value == '\r' ? 1 : 0;
                case 2 -> value == '\r' ? 3 : 0;
                case 3 -> value == '\n' ? 4 : 0;
                default -> matched;
            };
            if (matched == 4) return bytes.toByteArray();
        }
        throw new IOException("External response headers exceeded the size limit");
    }

    private ParsedHeaders parseHeaders(byte[] bytes) throws IOException {
        String text = new String(bytes, StandardCharsets.ISO_8859_1);
        String[] lines = text.split("\\r\\n");
        String[] status = lines[0].split(" ", 3);
        if (status.length < 2) throw new IOException("Invalid external HTTP response");
        int statusCode;
        try {
            statusCode = Integer.parseInt(status[1]);
        } catch (NumberFormatException exception) {
            throw new IOException("Invalid external HTTP status", exception);
        }
        Map<String, String> headers = new LinkedHashMap<>();
        for (int index = 1; index < lines.length; index++) {
            int separator = lines[index].indexOf(':');
            if (separator > 0) {
                headers.put(lines[index].substring(0, separator).trim().toLowerCase(Locale.ROOT),
                        lines[index].substring(separator + 1).trim());
            }
        }
        String transfer = headers.getOrDefault("transfer-encoding", "");
        return new ParsedHeaders(statusCode, headers,
                transfer.toLowerCase(Locale.ROOT).contains("chunked"));
    }

    private byte[] readBody(InputStream input) throws IOException {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        byte[] buffer = new byte[8192];
        int count;
        while ((count = input.read(buffer)) >= 0) {
            if (output.size() + count > MAX_BODY_BYTES + MAX_HEADER_BYTES) {
                throw new IOException("External response exceeded the size limit");
            }
            output.write(buffer, 0, count);
        }
        return output.toByteArray();
    }

    private byte[] decodeChunked(byte[] body) throws IOException {
        ByteArrayOutputStream decoded = new ByteArrayOutputStream();
        int offset = 0;
        while (true) {
            int lineEnd = findCrlf(body, offset);
            if (lineEnd < 0) throw new IOException("Malformed chunked response");
            String sizeText = new String(body, offset, lineEnd - offset, StandardCharsets.US_ASCII)
                    .split(";", 2)[0].trim();
            int size;
            try {
                size = Integer.parseInt(sizeText, 16);
            } catch (NumberFormatException exception) {
                throw new IOException("Malformed chunked response", exception);
            }
            offset = lineEnd + 2;
            if (size == 0) return decoded.toByteArray();
            if (size < 0 || offset + size + 2 > body.length
                    || decoded.size() + size > MAX_BODY_BYTES) {
                throw new IOException("Chunked response exceeded the size limit");
            }
            decoded.write(body, offset, size);
            offset += size;
            if (body[offset] != '\r' || body[offset + 1] != '\n') {
                throw new IOException("Malformed chunked response");
            }
            offset += 2;
        }
    }

    private int findCrlf(byte[] bytes, int from) {
        for (int index = from; index + 1 < bytes.length; index++) {
            if (bytes[index] == '\r' && bytes[index + 1] == '\n') return index;
        }
        return -1;
    }

    private int effectivePort(URI uri) {
        if (uri.getPort() != -1) return uri.getPort();
        return "https".equalsIgnoreCase(uri.getScheme()) ? 443 : 80;
    }

    private boolean isIpLiteral(String host) {
        return host.matches("^[0-9.]+$") || host.contains(":");
    }

    public record Response(int status, Map<String, String> headers, String body) {
    }

    private record ParsedHeaders(int status, Map<String, String> headers, boolean chunked) {
    }
}
