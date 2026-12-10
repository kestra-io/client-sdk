/*
 * This class is the only class that is not generated.
 * It is an easy-to-use entry point to create a client and access the different API endpoints.
 */
package io.kestra.sdk;


import io.kestra.sdk.api.*;
import io.kestra.sdk.api.*;
import io.kestra.sdk.internal.ApiClient;
import io.kestra.sdk.internal.ProxyConfig;

import javax.net.ssl.SSLContext;
import java.time.Duration;
import java.util.Base64;
import java.util.Objects;

/**
 * KestraClient is the main entry point to the Kestra API SDK.
 * You can create a client via its builder, then you can call any of its methods to access API endpoints.
 * <p>
 * For example, to access the Flows endpoint:
 * <pre>
 *     var kestraClient = KestraClient.builder().url("https://my-kestra-instance.org").build();
 *     var flowApi = kestraClient.flows();
 * </pre>
 */
// TODO we may want to generate it via a template
public class KestraClient {
    private final ApiClient apiClient;

    /**
     * Creates a KestraClient builder.
     * Use this build to instantiate a new client.
     */
    public static KestraClientBuilder builder() {
        return new KestraClientBuilder();
    }

    KestraClient(ApiClient apiClient) {
        this.apiClient = apiClient;
    }

    /** Exposed for testing the client configuration without a live server. */
    ApiClient apiClient() {
        return apiClient;
    }

    // FIXME we may want to hide some API from the generator (and also from the OpenAPI spec) as some are only there for the UI
    // START -- Individual API


    public ExecutionsApi executions() {
        return new ExecutionsApi(this.apiClient);
    }

    public FlowsApi flows() {
        return new FlowsApi(this.apiClient);
    }

    public GroupsApi groups() {
        return new GroupsApi(this.apiClient);
    }

    public KvApi kv() {
        return new KvApi(this.apiClient);
    }

    public NamespacesApi namespaces() {
        return new NamespacesApi(this.apiClient);
    }

    public RolesApi roles() {
        return new RolesApi(this.apiClient);
    }

    public TriggersApi triggers() {
        return new TriggersApi(this.apiClient);
    }

    public UsersApi users() {
        return new UsersApi(this.apiClient);
    }

    public ServiceAccountApi serviceAccount() { return new ServiceAccountApi(this.apiClient); }

    public BindingsApi bindings() { return new BindingsApi(this.apiClient); }

    public InvitationsApi invitations() { return new InvitationsApi(this.apiClient); }

    public TenantAccessApi tenantAccess() { return new TenantAccessApi(this.apiClient); }

    public TestSuitesApi testSuites() { return new TestSuitesApi(this.apiClient); }

    public FilesApi files() { return new FilesApi(this.apiClient); }

    public DashboardsApi dashboards() { return new DashboardsApi(this.apiClient); }

    public AppsApi apps() { return new AppsApi(this.apiClient); }

    public AssetsApi assets() { return new AssetsApi(this.apiClient); }

    public LogsApi logs() { return new LogsApi(this.apiClient); }

    public BlueprintsApi blueprints() { return new BlueprintsApi(this.apiClient); }

    public CasesApi cases() { return new CasesApi(this.apiClient); }

    public OutputsApi outputs() { return new OutputsApi(this.apiClient); }

    public QuotasApi quotas() { return new QuotasApi(this.apiClient); }

    public TenantsApi tenants() { return new TenantsApi(this.apiClient); }

    public MiscApi misc() { return new MiscApi(this.apiClient); }

    public ReusableInputsApi reusableInputs() { return new ReusableInputsApi(this.apiClient); }

    public PluginsApi plugins() { return new PluginsApi(this.apiClient); }

    public InstanceApi instance() { return new InstanceApi(this.apiClient); }

    public AiApi ai() { return new AiApi(this.apiClient); }

    public PromotionTargetsApi promotionTargets() { return new PromotionTargetsApi(this.apiClient); }

    public AuditLogsApi auditLogs() { return new AuditLogsApi(this.apiClient); }

    public MeApi me() { return new MeApi(this.apiClient); }

    public SecurityIntegrationsApi securityIntegrations() { return new SecurityIntegrationsApi(this.apiClient); }

    public CredentialsApi credentials() { return new CredentialsApi(this.apiClient); }

    public PoliciesApi policies() { return new PoliciesApi(this.apiClient); }

    public McpServersApi mcpServers() { return new McpServersApi(this.apiClient); }

    public NotificationsApi notifications() { return new NotificationsApi(this.apiClient); }

    public MetricsApi metrics() { return new MetricsApi(this.apiClient); }

    public CaseTemplatesApi caseTemplates() { return new CaseTemplatesApi(this.apiClient); }

    public BannersApi banners() { return new BannersApi(this.apiClient); }

    public KillSwitchesApi killSwitches() { return new KillSwitchesApi(this.apiClient); }

    public ScimApi scim() { return new ScimApi(this.apiClient); }

    // END -- Individual API

    /**
     * Builder for a KestraClient.
     */
    public static class KestraClientBuilder {
        private String url = "http://localhost:8080";
        private Auth auth = Auth.NONE;
        private String token;
        private String username;
        private String password;
        private Duration connectTimeout;
        private Duration readTimeout;
        private SSLContext sslContext;
        private ProxyConfig proxy;

        /**
         * The base URL of the Kestra API.
         * Will default to http://localhost:8080 if not set.
         */
        public KestraClientBuilder url(String url) {
            this.url = Objects.requireNonNull(url);
            return this;
        }

        /**
         * Enable Bearer Token authentication.
         */
        public KestraClientBuilder tokenAuth(String token) {
            this.token = Objects.requireNonNull(token);
            this.auth = Auth.TOKEN;

            return this;
        }

        /**
         * Enable Basic authentication.
         */
        public KestraClientBuilder basicAuth(String username, String password) {
            this.username = Objects.requireNonNull(username);
            this.password = Objects.requireNonNull(password);
            this.auth = Auth.BASIC;

            return this;
        }

        /**
         * Disable authentication and reset any previously set credentials. This is the default.
         */
        public KestraClientBuilder noAuth() {
            this.token = null;
            this.username = null;
            this.password = null;
            this.auth = Auth.NONE;

            return this;
        }

        /**
         * Set the TCP connect timeout. {@code null} leaves the default (infinite).
         */
        public KestraClientBuilder connectTimeout(Duration connectTimeout) {
            this.connectTimeout = connectTimeout;
            return this;
        }

        /**
         * Set the read/response timeout. {@code null} (or a zero or negative duration) means no read
         * timeout, so a hung connection waits forever. Long-running callers should still set one.
         */
        public KestraClientBuilder readTimeout(Duration readTimeout) {
            this.readTimeout = readTimeout;
            return this;
        }

        /**
         * Set the {@link SSLContext} used to trust the server certificate, scoped to this client.
         * {@code null} (the default) uses the default truststore (cacerts or {@code javax.net.ssl.trustStore}),
         * not a context installed with {@code SSLContext.setDefault}. Hostname verification stays enabled.
         */
        public KestraClientBuilder sslContext(SSLContext sslContext) {
            this.sslContext = sslContext;
            return this;
        }

        /**
         * Route requests through an unauthenticated HTTP proxy, scoped to this client. The JVM proxy system
         * properties are not used.
         */
        public KestraClientBuilder proxy(String host, int port) {
            this.proxy = ProxyConfig.of(host, port);
            return this;
        }

        /**
         * Route requests through an HTTP proxy that requires Basic authentication. The credentials are only
         * sent to the proxy, never to Kestra.
         */
        public KestraClientBuilder proxy(String host, int port, String username, String password) {
            this.proxy = ProxyConfig.of(host, port, username, password);
            return this;
        }

        /**
         * Route requests through the given proxy. {@code null} (the default) is a direct connection.
         */
        public KestraClientBuilder proxy(ProxyConfig proxy) {
            this.proxy = proxy;
            return this;
        }

        public KestraClient build() {
            ApiClient apiClient = new ApiClient();
            apiClient.setBasePath(url);
            switch (auth) {
                case TOKEN: {
                    apiClient.addDefaultHeader("Authorization", "Bearer " + token);
                    break;
                }
                case BASIC: {
                    String basicAuth = username + ":" + password;
                    apiClient.addDefaultHeader("Authorization", "Basic " + new String(Base64.getEncoder().encode(basicAuth.getBytes())));
                    break;
                }
            }
            if (proxy != null) {
                apiClient.setProxy(proxy);
            }
            if (connectTimeout != null) {
                apiClient.setConnectTimeout((int) Math.min(connectTimeout.toMillis(), Integer.MAX_VALUE));
            }
            if (sslContext != null) {
                apiClient.setSslContext(sslContext);
            }
            if (readTimeout != null) {
                // round a positive sub-millisecond duration up to 1ms, 0 would mean no timeout
                long readMs = readTimeout.isNegative() || readTimeout.isZero() ? 0 : Math.max(1, readTimeout.toMillis());
                apiClient.setReadTimeout((int) Math.min(readMs, Integer.MAX_VALUE));
            }

            return new KestraClient(apiClient);
        }
    }

    public enum Auth { NONE, BASIC, TOKEN }
}
