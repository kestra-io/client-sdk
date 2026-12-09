package io.kestra.sdk;

import com.sun.net.httpserver.Headers;
import com.sun.net.httpserver.HttpServer;
import com.sun.net.httpserver.HttpsConfigurator;
import com.sun.net.httpserver.HttpsServer;
import io.kestra.sdk.internal.ApiException;
import io.kestra.sdk.internal.ProxyConfig;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.net.ssl.KeyManagerFactory;
import javax.net.ssl.SSLContext;
import javax.net.ssl.TrustManagerFactory;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyStore;
import java.time.Duration;
import java.util.Base64;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

class KestraClientProxyTest {
    private static final char[] STORE_PASSWORD = "changeit".toCharArray();
    private static final String USER = "proxy-user";
    private static final String PASSWORD = "s3cr3t-proxy-pw";
    // Literal IP: avoids localhost resolving to ::1 first (see KestraClientSslContextTest).
    private static final String LOOPBACK = "127.0.0.1";

    private static HttpServer httpTarget;
    // Answers 401 Basic, like a Kestra with basic auth when the client sends none.
    private static HttpServer basicAuthTarget;
    private static HttpsServer httpsTarget;
    private static SSLContext trusting;
    // Headers received by the targets, to prove what reaches Kestra and what does not.
    private static final List<Map<String, String>> targetHeaders = new CopyOnWriteArrayList<>();

    private AuthProxy proxy;
    private final List<KestraClient> clients = new CopyOnWriteArrayList<>();

    @BeforeAll
    static void startTargets(@TempDir Path dir) throws Exception {
        httpTarget = HttpServer.create(new InetSocketAddress(InetAddress.getByName(LOOPBACK), 0), 0);
        httpTarget.createContext("/", exchange -> {
            record(exchange.getRequestHeaders());
            exchange.getRequestBody().readAllBytes();
            var body = ("POST".equals(exchange.getRequestMethod()) ? "{}" : "[]").getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
        httpTarget.start();

        basicAuthTarget = HttpServer.create(new InetSocketAddress(InetAddress.getByName(LOOPBACK), 0), 0);
        basicAuthTarget.createContext("/", exchange -> {
            record(exchange.getRequestHeaders());
            exchange.getResponseHeaders().add("WWW-Authenticate", "Basic realm=\"kestra\"");
            exchange.sendResponseHeaders(401, -1);
            exchange.close();
        });
        basicAuthTarget.start();

        // Self-signed cert generated at runtime with the JDK's keytool; nothing checked in.
        var keystore = dir.resolve("server.p12");
        var process = new ProcessBuilder(
            Path.of(System.getProperty("java.home"), "bin", "keytool").toString(),
            "-genkeypair", "-alias", "server", "-keyalg", "RSA", "-keysize", "2048",
            "-dname", "CN=localhost", "-ext", "SAN=ip:127.0.0.1",
            "-validity", "2", "-storetype", "PKCS12",
            "-keystore", keystore.toString(), "-storepass", new String(STORE_PASSWORD)
        ).redirectErrorStream(true).start();
        var output = process.getInputStream().readAllBytes();
        if (!process.waitFor(60, TimeUnit.SECONDS)) {
            process.destroyForcibly();
            fail("keytool did not finish within 60s");
        }
        assertEquals(0, process.exitValue(), new String(output));

        var keyStore = KeyStore.getInstance("PKCS12");
        try (var in = Files.newInputStream(keystore)) {
            keyStore.load(in, STORE_PASSWORD);
        }
        var kmf = KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm());
        kmf.init(keyStore, STORE_PASSWORD);
        var serverContext = SSLContext.getInstance("TLS");
        serverContext.init(kmf.getKeyManagers(), null, null);

        var trustStore = KeyStore.getInstance("PKCS12");
        trustStore.load(null, null);
        trustStore.setCertificateEntry("server", keyStore.getCertificate("server"));
        var tmf = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm());
        tmf.init(trustStore);
        trusting = SSLContext.getInstance("TLS");
        trusting.init(null, tmf.getTrustManagers(), null);

        httpsTarget = HttpsServer.create(new InetSocketAddress(InetAddress.getByName(LOOPBACK), 0), 0);
        httpsTarget.setHttpsConfigurator(new HttpsConfigurator(serverContext));
        httpsTarget.createContext("/", exchange -> {
            record(exchange.getRequestHeaders());
            var body = "[]".getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
        httpsTarget.start();
    }

    private static void record(Headers headers) {
        var copy = new LinkedHashMap<String, String>();
        headers.forEach((k, v) -> copy.put(k.toLowerCase(), String.join(",", v)));
        targetHeaders.add(copy);
    }

    @AfterAll
    static void stopTargets() {
        httpTarget.stop(0);
        basicAuthTarget.stop(0);
        httpsTarget.stop(0);
    }

    @BeforeEach
    void startProxy() throws IOException {
        targetHeaders.clear();
        proxy = new AuthProxy(USER, PASSWORD);
    }

    @AfterEach
    void stopProxy() throws Exception {
        for (var client : clients) {
            client.apiClient().getHttpClient().close();
        }
        clients.clear();
        proxy.close();
    }

    private KestraClient track(KestraClient client) {
        clients.add(client);
        return client;
    }

    private static String httpUrl() {
        return "http://" + LOOPBACK + ":" + httpTarget.getAddress().getPort();
    }

    private static String basicAuthUrl() {
        return "http://" + LOOPBACK + ":" + basicAuthTarget.getAddress().getPort();
    }

    private static String httpsUrl() {
        return "https://" + LOOPBACK + ":" + httpsTarget.getAddress().getPort();
    }

    private static void call(KestraClient client) throws ApiException {
        client.flows().listFlowsByNamespace("ns", "main");
    }

    private static Throwable failure(KestraClient client) {
        try {
            call(client);
            return null;
        } catch (Throwable e) {
            return e;
        }
    }

    private String proxyAuthFailed() {
        return "Proxy authentication failed (HTTP 407) at " + LOOPBACK + ":" + proxy.port()
            + ": check the proxy username and password";
    }

    private static void assertNoPassword(Throwable failure) {
        for (var t = failure; t != null; t = t.getCause() == t ? null : t.getCause()) {
            assertFalse(String.valueOf(t.getMessage()).contains(PASSWORD), "password leaked in: " + t);
            assertFalse(String.valueOf(t).contains(PASSWORD), "password leaked in: " + t);
        }
    }

    @Test
    void httpTarget_authenticatedProxy_sendsCredentialsPreemptively() throws Exception {
        var client = track(KestraClient.builder().url(httpUrl()).tokenAuth("kestra-token")
            .proxy(LOOPBACK, proxy.port(), USER, PASSWORD).build());

        call(client);
        call(client);

        // No 407 round trip, not even on the first request, and the shared auth cache serves the next ones.
        assertEquals(List.of("GET -> forwarded", "GET -> forwarded"), proxy.log());
        // Kestra's own header reaches the target, the proxy credentials do not.
        var headers = targetHeaders.getFirst();
        assertEquals("Bearer kestra-token", headers.get("authorization"));
        assertNull(headers.get("proxy-authorization"));
    }

    @Test
    void httpTarget_postBodyIsNotSentTwice() throws Exception {
        var client = track(KestraClient.builder().url(httpUrl())
            .proxy(LOOPBACK, proxy.port(), USER, PASSWORD).build());

        client.flows().createFlow("main", "id: f\nnamespace: ns\n");

        assertEquals(List.of("POST -> forwarded"), proxy.log());
        assertEquals("id: f\nnamespace: ns\n", proxy.lastForwardedBody());
    }

    @Test
    void httpTarget_wrongCredentials_failsWith407() {
        var client = track(KestraClient.builder().url(httpUrl())
            .proxy(LOOPBACK, proxy.port(), USER, "wrong-" + PASSWORD).build());

        var failure = failure(client);

        var e = assertInstanceOf(ApiException.class, failure);
        assertEquals(407, e.getCode());
        assertEquals(proxyAuthFailed(), e.getMessage());
        assertNoPassword(failure);
        assertTrue(targetHeaders.isEmpty());
    }

    @Test
    void httpTarget_wrongCredentials_sseFailsWith407() {
        var client = track(KestraClient.builder().url(httpUrl())
            .proxy(LOOPBACK, proxy.port(), USER, "wrong-" + PASSWORD).build());

        var failure = assertThrows(Throwable.class,
            () -> client.executions().followExecution("exec", "main").blockLast(Duration.ofSeconds(10)));

        var e = assertInstanceOf(ApiException.class, failure);
        assertEquals(407, e.getCode());
        assertEquals(proxyAuthFailed(), e.getMessage());
        assertNoPassword(failure);
    }

    @Test
    void targetBasicChallenge_neverGetsProxyCredentials() {
        var client = track(KestraClient.builder().url(basicAuthUrl())
            .proxy(LOOPBACK, proxy.port(), USER, PASSWORD).build());

        var e = assertInstanceOf(ApiException.class, failure(client));

        assertEquals(401, e.getCode());
        // One request only: the 401 is not retried with the proxy credentials, which never reach the target.
        assertEquals(List.of("GET -> forwarded"), proxy.log());
        assertEquals(1, targetHeaders.size());
        assertNull(targetHeaders.getFirst().get("authorization"));
        assertNull(targetHeaders.getFirst().get("proxy-authorization"));
    }

    @Test
    void parallelCalls_shareTheProxyAuthCache() throws Exception {
        var client = track(KestraClient.builder().url(httpUrl())
            .proxy(LOOPBACK, proxy.port(), USER, PASSWORD).build());
        int calls = 16;

        try (var pool = Executors.newFixedThreadPool(8)) {
            Callable<Void> task = () -> {
                call(client);
                return null;
            };
            for (var future : pool.invokeAll(Collections.nCopies(calls, task), 30, TimeUnit.SECONDS)) {
                future.get();
            }
        }

        // Every request carried the credentials preemptively: no 407 from the shared cache under concurrency.
        assertEquals(Collections.nCopies(calls, "GET -> forwarded"), proxy.log());
        assertEquals(calls, targetHeaders.size());
        assertTrue(targetHeaders.stream().noneMatch(h -> h.containsKey("proxy-authorization")));
    }

    @Test
    void httpsTarget_authenticatedProxy_tunnelsWithCustomSslContext() throws Exception {
        var client = track(KestraClient.builder().url(httpsUrl()).sslContext(trusting)
            .proxy(LOOPBACK, proxy.port(), USER, PASSWORD).build());

        call(client);

        assertEquals(List.of("CONNECT -> tunnel"), proxy.log());
        assertNull(targetHeaders.getFirst().get("proxy-authorization"));
    }

    @Test
    void httpsTarget_wrongCredentials_failsWith407() {
        var client = track(KestraClient.builder().url(httpsUrl()).sslContext(trusting)
            .proxy(LOOPBACK, proxy.port(), USER, "wrong-" + PASSWORD).build());

        var failure = failure(client);

        // The refused CONNECT gets the same error as a 407 on an HTTP target, httpclient's refusal as its cause.
        var e = assertInstanceOf(ApiException.class, failure);
        assertEquals(407, e.getCode());
        assertEquals(proxyAuthFailed(), e.getMessage());
        var chain = new StringBuilder();
        for (var t = failure; t != null; t = t.getCause()) {
            chain.append(t).append('\n');
        }
        assertTrue(chain.toString().contains("CONNECT refused by proxy") && chain.toString().contains("407"), chain.toString());
        assertNoPassword(failure);
        assertTrue(targetHeaders.isEmpty());
    }

    @Test
    void httpTarget_proxyWithoutCredentials_failsAskingForThem() {
        var client = track(KestraClient.builder().url(httpUrl()).proxy(LOOPBACK, proxy.port()).build());

        var e = assertInstanceOf(ApiException.class, failure(client));
        assertEquals(407, e.getCode());
        assertEquals("Proxy authentication failed (HTTP 407) at " + LOOPBACK + ":" + proxy.port()
            + ": the proxy requires authentication, configure a proxy username and password", e.getMessage());
        assertTrue(targetHeaders.isEmpty());
    }

    @Test
    void unauthenticatedProxy_works() throws Exception {
        proxy.close();
        proxy = new AuthProxy(null, null);
        call(track(KestraClient.builder().url(httpUrl()).proxy(LOOPBACK, proxy.port()).build()));
        assertEquals(List.of("GET -> forwarded"), proxy.log());
    }

    @Test
    void proxy_survivesTimeoutAndSslContextRebuilds() throws Exception {
        // build() applies the proxy first, then the timeouts and the SSLContext.
        var client = track(KestraClient.builder().url(httpsUrl())
            .proxy(LOOPBACK, proxy.port(), USER, PASSWORD)
            .connectTimeout(Duration.ofSeconds(5)).readTimeout(Duration.ofSeconds(5)).sslContext(trusting).build());
        call(client);
        assertEquals(List.of("CONNECT -> tunnel"), proxy.log());

        // Setters called after the proxy rebuild the HTTP client again.
        proxy.log().clear();
        var apiClient = client.apiClient();
        apiClient.setConnectTimeout(4000);
        apiClient.setReadTimeout(4000);
        apiClient.setSslContext(trusting);
        assertNotNull(apiClient.getProxy());
        call(client);
        assertEquals(List.of("CONNECT -> tunnel"), proxy.log());
    }

    @Test
    void setProxyNull_returnsToDirectConnection() throws Exception {
        var client = track(KestraClient.builder().url(httpUrl()).proxy(LOOPBACK, proxy.port(), USER, PASSWORD).build());
        client.apiClient().setProxy(null);
        call(client);
        assertTrue(proxy.log().isEmpty());
    }

    @Test
    void proxyConfig_hidesPasswordAndValidates() {
        var config = ProxyConfig.of("proxy.internal", 3128, USER, PASSWORD);
        assertFalse(config.toString().contains(PASSWORD));
        assertTrue(config.toString().contains("proxy.internal:3128"));
        assertThrows(IllegalArgumentException.class, () -> ProxyConfig.of(" ", 3128));
        assertThrows(IllegalArgumentException.class, () -> ProxyConfig.of("h", 0));
        assertThrows(IllegalArgumentException.class, () -> ProxyConfig.of("h", 65536));
        var noPassword = assertThrows(IllegalArgumentException.class, () -> ProxyConfig.of("h", 1, USER, null));
        assertEquals("Proxy username and password must be both set or both unset", noPassword.getMessage());
        assertFalse(ProxyConfig.of("h", 1, null, null).hasCredentials());
    }

    @Test
    void proxyConfig_rejectsMalformedHostsWithoutEchoingThem() {
        for (var host : List.of("user:" + PASSWORD + "@proxy", "http://proxy", "proxy:3128", "proxy/path", "proxy?q",
            "proxy#f", "pro xy", "proxy\t", "[proxy]", "[::1]:3128", "1:2:3")) {
            var e = assertThrows(IllegalArgumentException.class, () -> ProxyConfig.of(host, 3128), host);
            assertFalse(e.getMessage().contains(host), e.getMessage());
            assertFalse(e.getMessage().contains(PASSWORD), e.getMessage());
        }
        assertEquals("::1", ProxyConfig.of("::1", 3128).getHost());
        assertEquals("::1", ProxyConfig.of("[::1]", 3128).getHost());
        assertEquals("fe80::1", ProxyConfig.of("[fe80::1]", 3128).getHost());
        assertEquals("10.0.0.1", ProxyConfig.of("10.0.0.1", 3128).getHost());
        assertEquals("proxy-1.internal", ProxyConfig.of("proxy-1.internal", 3128).getHost());
    }

    /**
     * Minimal forward proxy: answers 407 until Proxy-Authorization matches, then forwards plain HTTP requests
     * or tunnels CONNECT. Plain JDK sockets, loopback only.
     */
    private static final class AuthProxy implements AutoCloseable {
        private final ServerSocket server;
        private final String expected;
        private final List<String> log = new CopyOnWriteArrayList<>();
        private volatile String lastBody;
        private final List<Socket> sockets = new CopyOnWriteArrayList<>();
        private final HttpClient upstream = HttpClient.newHttpClient();

        AuthProxy(String user, String password) throws IOException {
            this.server = new ServerSocket(0, 50, InetAddress.getByName(LOOPBACK));
            this.expected = user == null ? null
                : "Basic " + Base64.getEncoder().encodeToString((user + ":" + password).getBytes(StandardCharsets.UTF_8));
            var acceptor = new Thread(this::acceptLoop, "test-proxy");
            acceptor.setDaemon(true);
            acceptor.start();
        }

        int port() {
            return server.getLocalPort();
        }

        List<String> log() {
            return log;
        }

        String lastForwardedBody() {
            return lastBody;
        }

        private void acceptLoop() {
            while (!server.isClosed()) {
                try {
                    var socket = server.accept();
                    sockets.add(socket);
                    var t = new Thread(() -> handle(socket));
                    t.setDaemon(true);
                    t.start();
                } catch (IOException e) {
                    return;
                }
            }
        }

        private void handle(Socket client) {
            try (client) {
                var in = client.getInputStream();
                var out = client.getOutputStream();
                String requestLine;
                while ((requestLine = readLine(in)) != null && !requestLine.isEmpty()) {
                    var headers = new LinkedHashMap<String, String>();
                    String line;
                    while ((line = readLine(in)) != null && !line.isEmpty()) {
                        int i = line.indexOf(':');
                        headers.put(line.substring(0, i).trim().toLowerCase(), line.substring(i + 1).trim());
                    }
                    int length = Integer.parseInt(headers.getOrDefault("content-length", "0"));
                    var body = in.readNBytes(length);
                    var method = requestLine.substring(0, requestLine.indexOf(' '));

                    if (expected != null && !expected.equals(headers.get("proxy-authorization"))) {
                        log.add(method + " -> 407");
                        out.write(("HTTP/1.1 407 Proxy Authentication Required\r\n"
                            + "Proxy-Authenticate: Basic realm=\"test\"\r\nContent-Length: 0\r\n\r\n")
                            .getBytes(StandardCharsets.ISO_8859_1));
                        out.flush();
                        continue;
                    }
                    if ("CONNECT".equals(method)) {
                        log.add("CONNECT -> tunnel");
                        tunnel(client, requestLine.split(" ")[1]);
                        return;
                    }
                    log.add(method + " -> forwarded");
                    lastBody = new String(body, StandardCharsets.UTF_8);
                    forward(method, requestLine.split(" ")[1], headers, body, out);
                }
            } catch (IOException | InterruptedException ignored) {
                // client went away
            }
        }

        private void forward(String method, String url, Map<String, String> headers, byte[] body, OutputStream out)
            throws IOException, InterruptedException {
            var request = HttpRequest.newBuilder(URI.create(url))
                .method(method, body.length == 0 ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofByteArray(body));
            // Never forward hop-by-hop headers or the proxy credentials to the target.
            headers.forEach((k, v) -> {
                if (!List.of("proxy-authorization", "host", "content-length", "connection", "expect").contains(k)) {
                    request.header(k, v);
                }
            });
            var response = upstream.send(request.build(), HttpResponse.BodyHandlers.ofByteArray());
            out.write(("HTTP/1.1 " + response.statusCode() + " OK\r\nContent-Type: application/json\r\nContent-Length: "
                + response.body().length + "\r\n\r\n").getBytes(StandardCharsets.ISO_8859_1));
            out.write(response.body());
            out.flush();
        }

        private void tunnel(Socket client, String hostPort) throws IOException {
            int i = hostPort.lastIndexOf(':');
            try (var upstream = new Socket(hostPort.substring(0, i), Integer.parseInt(hostPort.substring(i + 1)))) {
                client.getOutputStream().write("HTTP/1.1 200 Connection established\r\n\r\n".getBytes(StandardCharsets.ISO_8859_1));
                client.getOutputStream().flush();
                var pump = new Thread(() -> pipe(client, upstream));
                pump.setDaemon(true);
                pump.start();
                pipe(upstream, client);
            }
        }

        private static void pipe(Socket from, Socket to) {
            try {
                from.getInputStream().transferTo(to.getOutputStream());
            } catch (IOException ignored) {
                // closed by the other side
            }
        }

        private static String readLine(InputStream in) throws IOException {
            var buffer = new ByteArrayOutputStream();
            int b;
            while ((b = in.read()) != -1) {
                if (b == '\n') {
                    var s = buffer.toString(StandardCharsets.ISO_8859_1);
                    return s.endsWith("\r") ? s.substring(0, s.length() - 1) : s;
                }
                buffer.write(b);
            }
            return buffer.size() == 0 ? null : buffer.toString(StandardCharsets.ISO_8859_1);
        }

        @Override
        public void close() {
            try {
                server.close();
            } catch (IOException ignored) {
                // already closed
            }
            for (var socket : sockets) {
                try {
                    socket.close();
                } catch (IOException ignored) {
                    // already closed
                }
            }
            upstream.close();
        }
    }
}
