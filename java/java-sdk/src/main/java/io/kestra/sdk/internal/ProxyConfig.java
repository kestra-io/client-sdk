package io.kestra.sdk.internal;

import java.util.Arrays;
import java.util.Objects;

/**
 * Immutable HTTP proxy settings for an {@link ApiClient}. Credentials are optional and used for
 * Basic proxy authentication ({@code Proxy-Authorization}); they are scoped to the proxy only and never
 * sent to the Kestra server. The password never appears in {@link #toString()}.
 */
public final class ProxyConfig {
    private final String scheme;
    private final String host;
    private final int port;
    private final String username;
    private final char[] password;

    private ProxyConfig(String scheme, String host, int port, String username, char[] password) {
        if (host == null || host.isBlank()) {
            throw new IllegalArgumentException("Proxy host must not be blank");
        }
        if (port < 1 || port > 65535) {
            throw new IllegalArgumentException("Proxy port must be between 1 and 65535, got " + port);
        }
        if ((username == null) != (password == null)) {
            throw new IllegalArgumentException("Proxy username and password must be both set or both unset");
        }
        this.scheme = scheme;
        this.host = host;
        this.port = port;
        this.username = username;
        this.password = password == null ? null : password.clone();
    }

    /** Unauthenticated proxy reached over plain HTTP. */
    public static ProxyConfig of(String host, int port) {
        return new ProxyConfig("http", host, port, null, null);
    }

    /** Proxy reached over plain HTTP, with Basic authentication. */
    public static ProxyConfig of(String host, int port, String username, String password) {
        Objects.requireNonNull(username, "username");
        Objects.requireNonNull(password, "password");
        return new ProxyConfig("http", host, port, username, password.toCharArray());
    }

    public String getScheme() {
        return scheme;
    }

    public String getHost() {
        return host;
    }

    public int getPort() {
        return port;
    }

    public String getUsername() {
        return username;
    }

    public boolean hasCredentials() {
        return username != null;
    }

    /** @return a copy of the password, or null when the proxy is unauthenticated */
    public char[] getPassword() {
        return password == null ? null : password.clone();
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof ProxyConfig p
            && port == p.port && scheme.equals(p.scheme) && host.equals(p.host)
            && Objects.equals(username, p.username) && Arrays.equals(password, p.password);
    }

    @Override
    public int hashCode() {
        return Objects.hash(scheme, host, port, username) * 31 + Arrays.hashCode(password);
    }

    @Override
    public String toString() {
        return "ProxyConfig{" + scheme + "://" + host + ":" + port + (username != null ? ", user=***" : "") + "}";
    }
}
