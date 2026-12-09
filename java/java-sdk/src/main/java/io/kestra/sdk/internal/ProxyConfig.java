package io.kestra.sdk.internal;

import java.net.InetAddress;

/**
 * Immutable HTTP proxy settings for an {@link ApiClient}. Credentials are optional and used for
 * Basic proxy authentication ({@code Proxy-Authorization}), scoped to the proxy only and never sent to the Kestra server.
 * The password never appears in {@link #toString()}.
 */
public final class ProxyConfig {
    private final String host;
    private final int port;
    private final String username;
    private final char[] password;

    private ProxyConfig(String host, int port, String username, char[] password) {
        this.host = validHost(host);
        if (port < 1 || port > 65535) {
            throw new IllegalArgumentException("Proxy port must be between 1 and 65535, got %d".formatted(port));
        }
        if ((username == null) != (password == null)) {
            throw new IllegalArgumentException("Proxy username and password must be both set or both unset");
        }
        this.port = port;
        this.username = username;
        this.password = password == null ? null : password.clone();
    }

    /**
     * Accepts a host name or an IP address (IPv6 with or without brackets) and returns it without brackets.
     * The rejected value is never echoed: a host copied from {@code HTTP_PROXY} may hold {@code user:password@}.
     */
    private static String validHost(String host) {
        if (host == null || host.isBlank()) {
            throw new IllegalArgumentException("Proxy host must not be blank");
        }
        var bracketed = host.startsWith("[") && host.endsWith("]");
        var bare = bracketed ? host.substring(1, host.length() - 1) : host;
        var invalid = bare.chars().anyMatch(c -> Character.isWhitespace(c) || "@/?#[]".indexOf(c) >= 0)
            || ((bracketed || bare.indexOf(':') >= 0) && !isIpLiteral(bare));
        if (invalid) {
            throw new IllegalArgumentException(
                "Proxy host must be a host name or an IP address only, without scheme, credentials, port or path");
        }
        return bare;
    }

    // Only called on a host holding a ':' or brackets; "[1.2.3.4]" parses too, which is harmless.
    private static boolean isIpLiteral(String host) {
        try {
            InetAddress.ofLiteral(host);
            return true;
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    /** Unauthenticated proxy reached over plain HTTP. */
    public static ProxyConfig of(String host, int port) {
        return new ProxyConfig(host, port, null, null);
    }

    /** Proxy reached over plain HTTP, with Basic authentication. */
    public static ProxyConfig of(String host, int port, String username, String password) {
        return new ProxyConfig(host, port, username, password == null ? null : password.toCharArray());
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
    public String toString() {
        return "ProxyConfig{http://%s:%d%s}".formatted(host, port, username != null ? ", user=***" : "");
    }
}
