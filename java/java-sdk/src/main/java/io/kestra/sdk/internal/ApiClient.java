/*
 * Kestra EE
 * All API operations, except for Superadmin-only endpoints, require a tenant identifier in the HTTP path.<br/> Endpoints designated as Superadmin-only are not tenant-scoped.
 *
 *
 *
 */

package io.kestra.sdk.internal;

import com.fasterxml.jackson.annotation.*;
import com.fasterxml.jackson.databind.*;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import io.kestra.sdk.model.QueryFilter;
import io.kestra.sdk.model.QueryFilterField;
import io.kestra.sdk.model.QueryFilterLogical;
import java.time.OffsetDateTime;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JavaType;
import org.openapitools.jackson.nullable.JsonNullableModule;

import org.apache.hc.client5.http.config.ConnectionConfig;
import org.apache.hc.client5.http.config.RequestConfig;
import org.apache.hc.client5.http.cookie.BasicCookieStore;
import org.apache.hc.client5.http.cookie.Cookie;
import org.apache.hc.client5.http.entity.UrlEncodedFormEntity;
import org.apache.hc.client5.http.entity.mime.MultipartEntityBuilder;
import org.apache.hc.client5.http.impl.TunnelRefusedException;
import org.apache.hc.client5.http.impl.classic.CloseableHttpClient;
import org.apache.hc.client5.http.impl.classic.CloseableHttpResponse;
import org.apache.hc.client5.http.impl.classic.HttpClients;
import org.apache.hc.client5.http.impl.cookie.BasicClientCookie;
import org.apache.hc.client5.http.impl.io.PoolingHttpClientConnectionManagerBuilder;
import org.apache.hc.client5.http.protocol.HttpClientContext;
import org.apache.hc.client5.http.ssl.SSLConnectionSocketFactoryBuilder;
import org.apache.hc.client5.http.auth.AuthScope;
import org.apache.hc.client5.http.impl.auth.BasicAuthCache;
import org.apache.hc.client5.http.impl.auth.BasicScheme;
import org.apache.hc.client5.http.auth.AuthCache;
import org.apache.hc.client5.http.auth.UsernamePasswordCredentials;
import org.apache.hc.client5.http.impl.auth.BasicCredentialsProvider;
import org.apache.hc.core5.http.HttpHost;
import org.apache.hc.core5.util.Timeout;
import org.apache.hc.core5.http.ClassicHttpResponse;
import org.apache.hc.core5.http.ContentType;
import org.apache.hc.core5.http.Header;
import org.apache.hc.core5.http.HttpEntity;
import org.apache.hc.core5.http.HttpResponse;
import org.apache.hc.core5.http.HttpStatus;
import org.apache.hc.core5.http.NameValuePair;
import org.apache.hc.core5.http.ParseException;
import org.apache.hc.core5.http.io.entity.ByteArrayEntity;
import org.apache.hc.core5.http.io.entity.EntityUtils;
import org.apache.hc.core5.http.io.entity.FileEntity;
import org.apache.hc.core5.http.io.entity.StringEntity;
import org.apache.hc.core5.http.io.support.ClassicRequestBuilder;
import org.apache.hc.core5.http.message.BasicNameValuePair;

import java.util.Collection;
import java.util.Collections;
import java.util.Map;
import java.util.Map.Entry;
import java.util.HashMap;
import java.util.HashSet;
import java.util.TreeMap;
import java.util.List;
import java.util.Arrays;
import java.util.ArrayList;
import java.util.Date;
import java.util.function.Supplier;
import java.util.TimeZone;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import java.net.URLEncoder;

import java.io.File;
import java.io.InputStream;
import java.io.IOException;
import java.io.UnsupportedEncodingException;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.charset.UnsupportedCharsetException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.nio.file.Paths;
import java.lang.reflect.Type;
import java.net.URI;
import javax.net.ssl.SSLContext;

import java.text.DateFormat;

import io.kestra.sdk.internal.auth.Authentication;
import io.kestra.sdk.internal.auth.HttpBasicAuth;
import io.kestra.sdk.internal.auth.HttpBearerAuth;

public class ApiClient extends JavaTimeFormatter {
  protected Map<String, String> defaultHeaderMap = new HashMap<String, String>();
  protected Map<String, String> defaultCookieMap = new HashMap<String, String>();
  protected String basePath = "http://localhost";
  protected List<ServerConfiguration> servers = new ArrayList<ServerConfiguration>(Arrays.asList(
    new ServerConfiguration(
      "",
      "No description provided",
      new HashMap<String, ServerVariable>()
    )
  ));
  protected Integer serverIndex = 0;
  protected Map<String, String> serverVariables = null;
  protected boolean debugging = false;
  protected int connectionTimeout = 0;
  protected int readTimeout = 0;

  protected CloseableHttpClient httpClient;
  protected ObjectMapper objectMapper;
  protected String tempFolderPath = null;

  protected Map<String, Authentication> authentications;

  private SSLContext sslContext;
  private ProxyConfig proxy;
  // Shared by all requests (httpclient5 keeps it per request) so proxy credentials are sent preemptively, without a 407 round trip
  private volatile AuthCache proxyAuthCache;

  protected ThreadLocal<Integer> lastStatusCode = new ThreadLocal<>();
  protected ThreadLocal<Map<String, List<String>>> lastResponseHeaders = new ThreadLocal<>();

  protected ThreadLocal<DateFormat> dateFormat;

  // Methods that can have a request body
  protected static List<String> bodyMethods = Arrays.asList("POST", "PUT", "DELETE", "PATCH");

  // The 407 in "CONNECT refused by proxy: HTTP/1.1 407 Proxy Authentication Required"
  private static final Pattern TUNNEL_STATUS = Pattern.compile("HTTP/\\S+ 407\\b");

  private static CloseableHttpClient buildHttpClient(int connectMs, int readMs, SSLContext sslContext, ProxyConfig proxy) {
    var cmBuilder = PoolingHttpClientConnectionManagerBuilder.create()
        .setDefaultConnectionConfig(connectionConfig(connectMs, readMs));
    if (sslContext != null) {
      // httpclient5 5.2.1 has no TlsSocketStrategy; the default (strict) hostname verifier is kept
      cmBuilder.setSSLSocketFactory(SSLConnectionSocketFactoryBuilder.create().setSslContext(sslContext).build());
    }
    var cm = cmBuilder.build();

    var builder = HttpClients.custom()
        .setConnectionManager(cm)
        .setDefaultRequestConfig(requestConfig(readMs));
    if (proxy != null) {
      var proxyHost = proxyHost(proxy);
      builder.setProxy(proxyHost);
      if (proxy.hasCredentials()) {
        // Scoped to the proxy host:port, so the credentials are never offered to the Kestra server.
        var provider = new BasicCredentialsProvider();
        provider.setCredentials(new AuthScope(proxyHost),
            new UsernamePasswordCredentials(proxy.getUsername(), proxy.getPassword()));
        builder.setDefaultCredentialsProvider(provider);
      }
    }
    return builder.build();
  }

  // An unset (<= 0) timeout must mean "no limit". HttpCore5 otherwise falls back to a
  // 3 minute socket timeout, so both the socket and the response timeout are set explicitly.
  static ConnectionConfig connectionConfig(int connectMs, int readMs) {
    return ConnectionConfig.custom()
        .setConnectTimeout(toTimeout(connectMs))
        .setSocketTimeout(toTimeout(readMs))
        .build();
  }

  static RequestConfig requestConfig(int readMs) {
    return RequestConfig.custom()
        .setResponseTimeout(toTimeout(readMs))
        .build();
  }

  private static AuthCache buildProxyAuthCache(ProxyConfig proxy) {
    if (proxy == null || !proxy.hasCredentials()) {
      return null;
    }
    var scheme = new BasicScheme();
    scheme.initPreemptive(new UsernamePasswordCredentials(proxy.getUsername(), proxy.getPassword()));
    var cache = new BasicAuthCache();
    cache.put(proxyHost(proxy), scheme);
    return cache;
  }

  // The route and the auth cache key must be the same host, or the credentials are no longer sent preemptively
  private static HttpHost proxyHost(ProxyConfig proxy) {
    return new HttpHost("http", proxy.getHost(), proxy.getPort());
  }

  private void applyProxyAuthCache(HttpClientContext context) {
    var cache = this.proxyAuthCache;
    if (cache != null) {
      context.setAuthCache(cache);
    }
  }

  private static Timeout toTimeout(int ms) {
    return ms > 0 ? Timeout.ofMilliseconds(ms) : Timeout.DISABLED;
  }

  private void replaceHttpClient(CloseableHttpClient next) {
    var old = this.httpClient;
    this.httpClient = next;
    if (old != null) {
      try { old.close(); } catch (Exception ignored) {}
    }
  }

  public ApiClient(CloseableHttpClient httpClient) {
    objectMapper = new ObjectMapper();
    objectMapper.setSerializationInclusion(JsonInclude.Include.NON_NULL);
    objectMapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
    objectMapper.configure(DeserializationFeature.FAIL_ON_INVALID_SUBTYPE, false);
    objectMapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
    objectMapper.enable(SerializationFeature.WRITE_ENUMS_USING_TO_STRING);
    objectMapper.enable(DeserializationFeature.READ_ENUMS_USING_TO_STRING);
    objectMapper.registerModule(new JavaTimeModule());
    objectMapper.registerModule(new JsonNullableModule());
    objectMapper.registerModule(new RFC3339JavaTimeModule());
    objectMapper.setDateFormat(ApiClient.buildDefaultDateFormat());

    dateFormat = ThreadLocal.withInitial(ApiClient::buildDefaultDateFormat);

    // Set default User-Agent.
    setUserAgent("OpenAPI-Generator/v1.0.5/java");

    // Setup authentications (key: authentication name, value: authentication).
    authentications = new HashMap<String, Authentication>();
    authentications.put("basicAuth", new HttpBasicAuth());
    authentications.put("bearerAuth", new HttpBearerAuth("bearer"));
    // Prevent the authentications from being modified.
    authentications = Collections.unmodifiableMap(authentications);

    this.httpClient = httpClient;
  }

  public ApiClient() {
    this(buildHttpClient(0, 0, null, null));
  }

  public static DateFormat buildDefaultDateFormat() {
    return new RFC3339DateFormat();
  }

  /**
   * Returns the current object mapper used for JSON serialization/deserialization.
   * <p>
   * Note: If you make changes to the object mapper, remember to set it back via
   * <code>setObjectMapper</code> in order to trigger HTTP client rebuilding.
   * </p>
   * @return Object mapper
   */
  public ObjectMapper getObjectMapper() {
    return objectMapper;
  }

  /**
   * Sets the object mapper.
   *
   * @param objectMapper object mapper
   * @return API client
   */
  public ApiClient setObjectMapper(ObjectMapper objectMapper) {
    this.objectMapper = objectMapper;
    return this;
  }

  public CloseableHttpClient getHttpClient() {
    return httpClient;
  }

  /**
   * Sets the HTTP client.
   *
   * @param httpClient HTTP client
   * @return API client
   */
  public ApiClient setHttpClient(CloseableHttpClient httpClient) {
    this.httpClient = httpClient;
    return this;
  }

  public String getBasePath() {
    return basePath;
  }

  /**
   * Sets the base path.
   *
   * @param basePath base path
   * @return API client
   */
  public ApiClient setBasePath(String basePath) {
    this.basePath = basePath;
    this.serverIndex = null;
    return this;
  }

  public List<ServerConfiguration> getServers() {
    return servers;
  }

  /**
   * Sets the server.
   *
   * @param servers a list of server configuration
   * @return API client
   */
  public ApiClient setServers(List<ServerConfiguration> servers) {
    this.servers = servers;
    return this;
  }

  public Integer getServerIndex() {
    return serverIndex;
  }

  /**
   * Sets the server index.
   *
   * @param serverIndex server index
   * @return API client
   */
  public ApiClient setServerIndex(Integer serverIndex) {
    this.serverIndex = serverIndex;
    return this;
  }

  public Map<String, String> getServerVariables() {
    return serverVariables;
  }

  /**
   * Sets the server variables.
   *
   * @param serverVariables server variables
   * @return API client
   */
  public ApiClient setServerVariables(Map<String, String> serverVariables) {
    this.serverVariables = serverVariables;
    return this;
  }

  /**
   * Gets the status code of the previous request
   *
   * @return Status code
   */
  @Deprecated
  public int getStatusCode() {
    return lastStatusCode.get();
  }

  /**
   * Gets the response headers of the previous request
   * @return Response headers
   */
  @Deprecated
  public Map<String, List<String>> getResponseHeaders() {
    return lastResponseHeaders.get();
  }

  /**
   * Get authentications (key: authentication name, value: authentication).
   * @return Map of authentication
   */
  public Map<String, Authentication> getAuthentications() {
    return authentications;
  }

  /**
   * Get authentication for the given name.
   *
   * @param authName The authentication name
   * @return The authentication, null if not found
   */
  public Authentication getAuthentication(String authName) {
    return authentications.get(authName);
  }

  /**
   * The path of temporary folder used to store downloaded files from endpoints
   * with file response. The default value is <code>null</code>, i.e. using
   * the system's default temporary folder.
   *
   * @return Temp folder path
   */
  public String getTempFolderPath() {
    return tempFolderPath;
  }

  /**
   * Helper method to set access token for the first Bearer authentication.
   * @param bearerToken Bearer token
   * @return API client
   */
  public ApiClient setBearerToken(String bearerToken) {
    for (Authentication auth : authentications.values()) {
      if (auth instanceof HttpBearerAuth) {
        ((HttpBearerAuth) auth).setBearerToken(bearerToken);
        return this;
      }
    }
    throw new RuntimeException("No Bearer authentication configured!");
  }

  /**
   * Helper method to set the supplier of access tokens for Bearer authentication.
   *
   * @param tokenSupplier the token supplier function
   */
  public void setBearerToken(Supplier<String> tokenSupplier) {
    for (Authentication auth : authentications.values()) {
      if (auth instanceof HttpBearerAuth) {
        ((HttpBearerAuth) auth).setBearerToken(tokenSupplier);
        return;
      }
    }
    throw new RuntimeException("No Bearer authentication configured!");
  }

  /**
   * Helper method to set username for the first HTTP basic authentication.
   * @param username Username
   * @return API client
   */
  public ApiClient setUsername(String username) {
    for (Authentication auth : authentications.values()) {
      if (auth instanceof HttpBasicAuth) {
        ((HttpBasicAuth) auth).setUsername(username);
        return this;
      }
    }
    throw new RuntimeException("No HTTP basic authentication configured!");
  }

  /**
   * Helper method to set password for the first HTTP basic authentication.
   * @param password Password
   * @return API client
   */
  public ApiClient setPassword(String password) {
    for (Authentication auth : authentications.values()) {
      if (auth instanceof HttpBasicAuth) {
        ((HttpBasicAuth) auth).setPassword(password);
        return this;
      }
    }
    throw new RuntimeException("No HTTP basic authentication configured!");
  }




  /**
   * Set the User-Agent header's value (by adding to the default header map).
   * @param userAgent User agent
   * @return API client
   */
  public final ApiClient setUserAgent(String userAgent) {
    addDefaultHeader("User-Agent", userAgent);
    return this;
  }

  /**
   * Set temp folder path
   * @param tempFolderPath Temp folder path
   * @return API client
   */
  public ApiClient setTempFolderPath(String tempFolderPath) {
    this.tempFolderPath = tempFolderPath;
    return this;
  }

  /**
   * Add a default header.
   *
   * @param key The header's key
   * @param value The header's value
   * @return API client
   */
  public final ApiClient addDefaultHeader(String key, String value) {
    defaultHeaderMap.put(key, value);
    return this;
  }

  /**
   * Get the default headers sent with every request.
   *
   * @return An immutable snapshot of the default headers
   */
  public Map<String, String> getDefaultHeaders() {
    return Map.copyOf(defaultHeaderMap);
  }

  /**
   * Add a default cookie.
   *
   * @param key The cookie's key
   * @param value The cookie's value
   * @return API client
   */
  public ApiClient addDefaultCookie(String key, String value) {
    defaultCookieMap.put(key, value);
    return this;
  }

  /**
   * Check that whether debugging is enabled for this API client.
   * @return True if debugging is on
   */
  public boolean isDebugging() {
    return debugging;
  }

  /**
   * Enable/disable debugging for this API client.
   *
   * @param debugging To enable (true) or disable (false) debugging
   * @return API client
   */
  public ApiClient setDebugging(boolean debugging) {
    // TODO: implement debugging mode
    this.debugging = debugging;
    return this;
  }

  /**
   * Connect timeout (in milliseconds).
   * @return Connection timeout
   */
  public int getConnectTimeout() {
    return connectionTimeout;
  }

  /**
   * Set the connect timeout (in milliseconds).
   * A value of 0 means no timeout (infinite), otherwise values must be between 1 and
   * {@link Integer#MAX_VALUE}.
   * @param connectionTimeout Connection timeout in milliseconds
   * @return API client
   */
   public ApiClient setConnectTimeout(int connectionTimeout) {
     this.connectionTimeout = connectionTimeout;
     replaceHttpClient(buildHttpClient(this.connectionTimeout, this.readTimeout, this.sslContext, this.proxy));
     return this;
   }

  /**
   * @return The custom {@link SSLContext}, or {@code null} for the default truststore
   */
  public SSLContext getSslContext() {
    return sslContext;
  }

  /**
   * Set the {@link SSLContext} used for HTTPS connections, scoped to this client only. {@code null}
   * means the default truststore (cacerts or {@code javax.net.ssl.trustStore}), not a context installed
   * with {@code SSLContext.setDefault}. Hostname verification stays enabled.
   * Like the timeout setters, this replaces the underlying HTTP client, including one given through
   * {@link #ApiClient(CloseableHttpClient)} or {@link #setHttpClient}.
   * @param sslContext SSL context, or null for the default truststore
   * @return API client
   */
  public ApiClient setSslContext(SSLContext sslContext) {
    this.sslContext = sslContext;
    replaceHttpClient(buildHttpClient(this.connectionTimeout, this.readTimeout, this.sslContext, this.proxy));
    return this;
  }

  /**
   * @return The proxy settings, or {@code null} for a direct connection
   */
  public ProxyConfig getProxy() {
    return proxy;
  }

  /**
   * Route requests through an HTTP proxy, with optional Basic proxy authentication. {@code null} means a
   * direct connection. The JVM proxy system properties are not used.
   * Like the timeout setters, this replaces the underlying HTTP client, including one given through
   * {@link #ApiClient(CloseableHttpClient)} or {@link #setHttpClient}.
   * @param proxy Proxy settings, or null for a direct connection
   * @return API client
   */
  public ApiClient setProxy(ProxyConfig proxy) {
    this.proxy = proxy;
    this.proxyAuthCache = buildProxyAuthCache(proxy);
    replaceHttpClient(buildHttpClient(this.connectionTimeout, this.readTimeout, this.sslContext, this.proxy));
    return this;
  }

  /**
   * Read/response timeout (in milliseconds).
   * @return Read timeout, 0 means infinite
   */
  public int getReadTimeout() {
    return readTimeout;
  }

  /**
   * Set the read/response timeout (in milliseconds).
   * Zero or a negative value means no timeout (infinite), otherwise the value is at most
   * {@link Integer#MAX_VALUE}.
   * @param readTimeout Read timeout in milliseconds
   * @return API client
   */
  public ApiClient setReadTimeout(int readTimeout) {
    this.readTimeout = readTimeout;
    replaceHttpClient(buildHttpClient(this.connectionTimeout, this.readTimeout, this.sslContext, this.proxy));
    return this;
  }

  /**
   * Get the date format used to parse/format date parameters.
   * @return Date format
   */
  public DateFormat getDateFormat() {
    return dateFormat.get();
  }

  /**
   * Set the date format used to parse/format date parameters.
   * @param newDateFormat Date format
   * @return API client
   */
  public ApiClient setDateFormat(DateFormat newDateFormat) {
    this.dateFormat = ThreadLocal.withInitial(() -> (DateFormat) newDateFormat.clone());
    this.objectMapper.setDateFormat((DateFormat) newDateFormat.clone());
    return this;
  }

  /**
   * Parse the given string into Date object.
   * @param str String
   * @return Date
   */
  public Date parseDate(String str) {
    try {
      return dateFormat.get().parse(str);
    } catch (java.text.ParseException e) {
      throw new RuntimeException(e);
    }
  }

  /**
   * Format the given Date object into string.
   * @param date Date
   * @return Date in string format
   */
  public String formatDate(Date date) {
    return dateFormat.get().format(date);
  }

  /**
   * Format the given parameter object into string.
   * @param param Object
   * @return Object in string format
   */
  public String parameterToString(Object param) {
    if (param == null) {
      return "";
    } else if (param instanceof Date) {
      return formatDate((Date) param);
    } else if (param instanceof OffsetDateTime) {
      return formatOffsetDateTime((OffsetDateTime) param);
    } else if (param instanceof Collection) {
      StringBuilder b = new StringBuilder();
      for(Object o : (Collection<?>)param) {
        if(b.length() > 0) {
          b.append(',');
        }
        b.append(String.valueOf(o));
      }
      return b.toString();
    } else {
      return String.valueOf(param);
    }
  }

  /**
   * Formats the specified query parameter to a list containing a single {@code Pair} object.
   *
   * Note that {@code value} must not be a collection.
   *
   * @param name The name of the parameter.
   * @param value The value of the parameter.
   * @return A list containing a single {@code Pair} object.
   */
  public List<Pair> parameterToPair(String name, Object value) {
    List<Pair> params = new ArrayList<Pair>();

    // preconditions
    if (name == null || name.isEmpty() || value == null || value instanceof Collection) {
      return params;
    }

    params.add(new Pair(name, escapeString(parameterToString(value))));
    return params;
  }

    protected static String toCamelCaseFromFolder(String input) {
        if (input == null) {
            return null;
        }
        String trimmed = input.trim();
        if (trimmed.isEmpty()) {
            return "";
        }

        // split on underscores, hyphens or whitespace
        String[] parts = trimmed.split("[_\\-\\s]+");
        if (parts.length == 0) {
            return "";
        }

        StringBuilder sb = new StringBuilder(parts[0].toLowerCase());
        for (int i = 1; i < parts.length; i++) {
            String part = parts[i];
            if (part.isEmpty()) continue;
            sb.append(Character.toUpperCase(part.charAt(0)));
            if (part.length() > 1) {
                sb.append(part.substring(1).toLowerCase());
            }
        }
        return sb.toString();
    }

    private static String filterFieldName(String field) {
        if ("query".equalsIgnoreCase(field)) return "q";
        if ("min_level".equalsIgnoreCase(field)) return "level";
        return toCamelCaseFromFolder(field);
    }

  /**
   * Formats the specified collection query parameters to a list of {@code Pair} objects.
   *
   * Note that the values of each of the returned Pair objects are percent-encoded.
   *
   * @param collectionFormat The collection format of the parameter.
   * @param name The name of the parameter.
   * @param value The value of the parameter.
   * @return A list of {@code Pair} objects.
   */
  public List<Pair> parameterToPairs(String collectionFormat, String name, Collection<?> value) {
    List<Pair> params = new ArrayList<Pair>();

    // preconditions
    if (name == null || name.isEmpty() || value == null || value.isEmpty()) {
      return params;
    }

    if (value.stream().findFirst().get() instanceof QueryFilter) {
        appendQueryFilters(params, value);
        return params;
    }

    // create the params based on the collection format
    if ("multi".equals(collectionFormat)) {
      for (Object item : value) {
        params.add(new Pair(name, escapeString(parameterToString(item))));
      }
      return params;
    }

    // collectionFormat is assumed to be "csv" by default
    String delimiter = ",";

    // escape all delimiters except commas, which are URI reserved
    // characters
    if ("ssv".equals(collectionFormat)) {
      delimiter = escapeString(" ");
    } else if ("tsv".equals(collectionFormat)) {
      delimiter = escapeString("\t");
    } else if ("pipes".equals(collectionFormat)) {
      delimiter = escapeString("|");
    }

    StringBuilder sb = new StringBuilder() ;
    for (Object item : value) {
      sb.append(delimiter);
      sb.append(escapeString(parameterToString(item)));
    }

    params.add(new Pair(name, sb.substring(delimiter.length())));

    return params;
  }

  /**
   * Serializes a collection of {@link QueryFilter} (leaves and one-level AND/OR groups) into
   * ordered query-string {@code Pair}s, following the shared complex-filter algorithm
   * (issue #246). Values are percent-encoded, matching the rest of {@code parameterToPairs}.
   *
   * @param params the list to append the produced pairs to (order is preserved).
   * @param value  the top-level filter collection (implicit AND of its elements).
   */
  public void appendQueryFilters(List<Pair> params, Collection<?> value) {
    params.addAll(collectFilterPairs(value, true));
  }

  /**
   * Core of the complex-filter serializer. Produces the ordered raw pairs; when {@code escape}
   * is {@code true} the values are percent-encoded exactly as the legacy leaf path did, when
   * {@code false} the values are left verbatim (used by the offline golden test, whose expected
   * vectors are un-encoded). Package-private so the offline test can assert the pre-escape layer.
   */
  List<Pair> collectFilterPairs(Collection<?> value, boolean escape) {
    List<Pair> params = new ArrayList<Pair>();

    // Validate and normalize: drop empty groups, flatten single-child groups.
    List<QueryFilter> filters = new ArrayList<QueryFilter>();
    for (Object o : value) {
      if (o instanceof QueryFilter queryFilter) {
        QueryFilter normalized = normalizeFilter(queryFilter);
        if (normalized != null) {
          filters.add(normalized);
        }
      } else {
        throw new ApiException(400, "Filter parameters must be instance of QueryFilter");
      }
    }

    if (filters.isEmpty()) {
      return params;
    }

    // Determine (topLogical, units): a single top-level group is promoted to top level.
    // A group with no explicit logical defaults to AND (unified cross-SDK rule),
    // so getLogical() being null never NPEs.
    QueryFilterLogical topLogical;
    List<QueryFilter> units;
    if (filters.size() == 1 && isGroupNode(filters.get(0))) {
      QueryFilter group = filters.get(0);
      topLogical = logicalOrAnd(group);
      units = group.getChildren() == null ? new ArrayList<QueryFilter>() : group.getChildren();
    } else {
      topLogical = QueryFilterLogical.AND;
      units = filters;
    }

    // Flat (backward-compatible) form: top-level AND of leaves -> bare filters[field][OP].
    boolean allLeaves = true;
    for (QueryFilter unit : units) {
      if (isGroupNode(unit)) {
        allLeaves = false;
        break;
      }
    }
    if (topLogical == QueryFilterLogical.AND && allLeaves) {
      for (QueryFilter leaf : units) {
        params.addAll(emitLeaf("filters", leaf, escape));
      }
      return params;
    }

    // Grouped form: filters[<logical>][i]...
    for (int i = 0; i < units.size(); i++) {
      QueryFilter unit = units.get(i);
      String unitPrefix = "filters[" + topLogical.getValue() + "][" + i + "]";
      if (!isGroupNode(unit)) {
        params.addAll(emitLeaf(unitPrefix, unit, escape));
      } else {
        List<QueryFilter> children = unit.getChildren() == null ? new ArrayList<QueryFilter>() : unit.getChildren();
        String unitLogical = logicalOrAnd(unit).getValue();
        for (int j = 0; j < children.size(); j++) {
          QueryFilter child = children.get(j);
          if (isGroupNode(child)) {
            throw new ApiException(400, "nested groups are limited to one level; flatten the inner group");
          }
          params.addAll(emitLeaf(unitPrefix + "[" + unitLogical + "][" + j + "]", child, escape));
        }
      }
    }
    return params;
  }

  /**
   * Recursively drops empty groups and flattens single-child groups. Leaves are returned as-is.
   * Throws when a node is ambiguously both a leaf (has {@code field}) and a group.
   */
  private QueryFilter normalizeFilter(QueryFilter f) {
    if (f == null) {
      return null;
    }
    if (!isGroupNode(f)) {
      // leaf (isGroupNode throws if the node is both a leaf and a group)
      return f;
    }
    List<QueryFilter> normalizedChildren = new ArrayList<QueryFilter>();
    if (f.getChildren() != null) {
      for (QueryFilter child : f.getChildren()) {
        QueryFilter normalized = normalizeFilter(child);
        if (normalized != null) {
          normalizedChildren.add(normalized);
        }
      }
    }
    if (normalizedChildren.isEmpty()) {
      return null;
    }
    if (normalizedChildren.size() == 1) {
      return normalizedChildren.get(0);
    }
    return new QueryFilter().logical(f.getLogical()).children(normalizedChildren);
  }

  /**
   * Classifies a node as group ({@code true}) or leaf ({@code false}); throws when the node is
   * both (has a {@code field} and {@code logical}/{@code children}).
   */
  private static boolean isGroupNode(QueryFilter f) {
    boolean leaf = f.getField() != null;
    boolean group = f.getLogical() != null || (f.getChildren() != null && !f.getChildren().isEmpty());
    if (leaf && group) {
      throw new ApiException(400, "a filter node cannot be both a leaf and a group");
    }
    return group;
  }

  /**
   * A group's logical combinator, defaulting to AND when unset (unified cross-SDK rule). A group
   * built with children but no explicit logical (via the DSL or JSON deserialization) is an
   * implicit AND rather than an NPE.
   */
  private static QueryFilterLogical logicalOrAnd(QueryFilter f) {
    return f.getLogical() != null ? f.getLogical() : QueryFilterLogical.AND;
  }

  /**
   * Emits a single leaf filter under {@code prefix}. Generalization of the legacy leaf emission
   * (keeps {@code filterFieldName}, the map-value branch and {@code convertValueToString}).
   */
  private List<Pair> emitLeaf(String prefix, QueryFilter f) {
    return emitLeaf(prefix, f, true);
  }

  private List<Pair> emitLeaf(String prefix, QueryFilter f, boolean escape) {
    if (f.getLogical() != null || (f.getChildren() != null && !f.getChildren().isEmpty())) {
      throw new ApiException(400, "a filter node cannot be both a leaf and a group");
    }
    if (f.getField() == null) {
      throw new ApiException(400, "a leaf filter requires a field");
    }
    List<Pair> params = new ArrayList<Pair>();
    String baseFilterQuery = prefix + "[" +
        filterFieldName(f.getField().toString()) +
        "][" +
        f.getOperation() +
        "]";

    if (f.getValue() instanceof Map<?, ?> mapValue) {
      // sort keys for deterministic output
      TreeMap<String, Object> sorted = new TreeMap<String, Object>();
      for (Entry<?, ?> entry : mapValue.entrySet()) {
        sorted.put(String.valueOf(entry.getKey()), entry.getValue());
      }
      for (Entry<String, Object> entry : sorted.entrySet()) {
        params.add(new Pair(baseFilterQuery + "[" + entry.getKey() + "]",
            escape ? convertValueToString(entry.getValue()) : rawValueToString(entry.getValue())));
      }
    } else {
      params.add(new Pair(baseFilterQuery,
          escape ? convertValueToString(f.getValue()) : rawValueToString(f.getValue())));
    }
    return params;
  }

  private static String rawValueToString(Object value) {
    // A valueless leaf serializes to an empty string, matching the UI encoder and
    // the Go/Python serializers (rather than throwing an NPE on value.toString()).
    if (value == null) {
      return "";
    }
    if (value instanceof List<?> list) {
      return list.stream().map(item -> item == null ? "" : item.toString()).collect(Collectors.joining(","));
    }
    return value.toString();
  }

    private String convertValueToString(Object value){
        if (value == null) {
            return "";
        }
        // Filter values land in the query string via buildUrl, which escapes only the
        // parameter *name* and takes the value as already-escaped. Escape here, or any
        // value holding a space, '&', '=' or '#' produces a malformed URI. A multi-value
        // filter joins on a literal ',' separator, so each element is escaped on its own.
        if (value instanceof List<?> list) {
            return list.stream().map(item -> escapeString(item.toString())).collect(Collectors.joining(","));
        } else {
            return escapeString(value.toString());
        }
    }
                                                /**
   * Check if the given MIME is a JSON MIME.
   * JSON MIME examples:
   *   application/json
   *   application/json; charset=UTF8
   *   APPLICATION/JSON
   *   application/vnd.company+json
   * @param mime MIME
   * @return True if MIME type is boolean
   */
  public boolean isJsonMime(String mime) {
    String jsonMime = "(?i)^(application/json|text/json|[^;/ \t]+/[^;/ \t]+[+]json)[ \t]*(;.*)?$";
    return mime != null && (mime.matches(jsonMime) || mime.equals("*/*"));
  }

  /**
   * Select the Accept header's value from the given accepts array:
   *   if JSON exists in the given array, use it;
   *   otherwise use all of them (joining into a string)
   *
   * @param accepts The accepts array to select from
   * @return The Accept header to use. If the given array is empty,
   *   null will be returned (not to set the Accept header explicitly).
   */
  public String selectHeaderAccept(String[] accepts) {
    if (accepts.length == 0) {
      return null;
    }
    for (String accept : accepts) {
      if (isJsonMime(accept)) {
        return accept;
      }
    }
    return StringUtil.join(accepts, ",");
  }

  /**
   * Select the Content-Type header's value from the given array:
   *   if JSON exists in the given array, use it;
   *   otherwise use the first one of the array.
   *
   * @param contentTypes The Content-Type array to select from
   * @return The Content-Type header to use. If the given array is empty,
   *   or matches "any", JSON will be used.
   */
  public String selectHeaderContentType(String[] contentTypes) {
    if (contentTypes.length == 0 || contentTypes[0].equals("*/*")) {
      return "application/json";
    }
    for (String contentType : contentTypes) {
      if (isJsonMime(contentType)) {
        return contentType;
      }
    }
    return contentTypes[0];
  }

  /**
   * Escape the given string to be used as URL query value.
   * @param str String
   * @return Escaped string
   */
  public String escapeString(String str) {
    try {
      return URLEncoder.encode(str, "utf8").replaceAll("\\+", "%20");
    } catch (UnsupportedEncodingException e) {
      return str;
    }
  }

  /**
   * Transforms response headers into map.
   *
   * @param headers HTTP headers
   * @return a map of string array
   */
  protected Map<String, List<String>> transformResponseHeaders(Header[] headers) {
    Map<String, List<String>> headersMap = new HashMap<>();
    for (Header header : headers) {
      List<String> valuesList = headersMap.get(header.getName());
      if (valuesList != null) {
        valuesList.add(header.getValue());
      } else {
        valuesList = new ArrayList<>();
        valuesList.add(header.getValue());
        headersMap.put(header.getName(), valuesList);
      }
    }
    return headersMap;
  }

  /**
   * Parse content type object from header value
   */
  protected ContentType getContentType(String headerValue) throws ApiException {
    try {
      return ContentType.parse(headerValue);
    } catch (UnsupportedCharsetException e) {
      throw new ApiException("Could not parse content type " + headerValue);
    }
  }

  /**
   * Get content type of a response or null if one was not provided
   */
  protected String getResponseMimeType(HttpResponse response) throws ApiException {
    Header contentTypeHeader = response.getFirstHeader("Content-Type");
    if (contentTypeHeader != null) {
      return getContentType(contentTypeHeader.getValue()).getMimeType();
    }
    return null;
  }
    public boolean isYamlMime(String mime) {
        // This regex matches application/x-yaml, text/yaml, or any subtype like application/vnd.api+yaml
        String yamlMime = "(?i)^(application/x-yaml|text/yaml|[^;/ \t]+/[^;/ \t]+[+]yaml)[ \t]*(;.*)?$";
        return mime != null && mime.matches(yamlMime);
    }
  /**
   * Serialize the given Java object into string according the given
   * Content-Type (only JSON is supported for now).
   * @param obj Object
   * @param contentType Content type
   * @param formParams Form parameters
   * @return Object
   * @throws ApiException API exception
   */
  public HttpEntity serialize(Object obj, Map<String, Object> formParams, ContentType contentType) throws ApiException {
    String mimeType = contentType.getMimeType();
    if (isJsonMime(mimeType)) {
      try {
        return new StringEntity(objectMapper.writeValueAsString(obj), contentType.withCharset(StandardCharsets.UTF_8));
      } catch (JsonProcessingException e) {
        throw new ApiException(e);
      }
    } else if (mimeType.equals(ContentType.MULTIPART_FORM_DATA.getMimeType())) {
      MultipartEntityBuilder multiPartBuilder = MultipartEntityBuilder.create()
          .setMimeSubtype("form-data");
      for (Entry<String, Object> paramEntry : formParams.entrySet()) {
        Object value = paramEntry.getValue();
        if (value instanceof File) {
          multiPartBuilder.addBinaryBody(paramEntry.getKey(), (File) value);
        } else if (value instanceof byte[]) {
          multiPartBuilder.addBinaryBody(paramEntry.getKey(), (byte[]) value,
                  ContentType.DEFAULT_BINARY, paramEntry.getKey());
        } else {
          Charset charset = contentType.getCharset();
          if (charset != null) {
            ContentType customContentType = ContentType.create(ContentType.TEXT_PLAIN.getMimeType(), charset);
            multiPartBuilder.addTextBody(paramEntry.getKey(), parameterToString(paramEntry.getValue()),
                    customContentType);
          } else {
            multiPartBuilder.addTextBody(paramEntry.getKey(), parameterToString(paramEntry.getValue()));
          }
        }
      }
      return multiPartBuilder.build();
    } else if (mimeType.equals(ContentType.APPLICATION_FORM_URLENCODED.getMimeType())) {
      List<NameValuePair> formValues = new ArrayList<>();
      for (Entry<String, Object> paramEntry : formParams.entrySet()) {
        formValues.add(new BasicNameValuePair(paramEntry.getKey(), parameterToString(paramEntry.getValue())));
      }
      return new UrlEncodedFormEntity(formValues, contentType.getCharset());
    } else if (isYamlMime(mimeType)) {
        return new StringEntity((String) obj, contentType.withCharset(StandardCharsets.UTF_8));
    } else if (mimeType.equals(ContentType.TEXT_PLAIN.getMimeType())) {
        return new StringEntity((String)obj, contentType.withCharset(StandardCharsets.UTF_8));
    } else {
      // Handle files with unknown content type
      if (obj instanceof File) {
        return new FileEntity((File) obj, contentType);
      } else if (obj instanceof byte[]) {
        return new ByteArrayEntity((byte[]) obj, contentType);
      }
      throw new ApiException("Serialization for content type '" + contentType + "' not supported");
    }
  }

  /**
   * Deserialize response body to Java object according to the Content-Type.
   *
   * @param <T> Type
   * @param response Response
   * @param valueType Return type
   * @return Deserialized object
   * @throws ApiException API exception
   * @throws IOException IO exception
   */
  @SuppressWarnings("unchecked")
  public <T> T deserialize(CloseableHttpResponse response, TypeReference<T> valueType) throws ApiException, IOException, ParseException {
    if (valueType == null) {
      return null;
    }
    HttpEntity entity = response.getEntity();
    Type valueRawType = valueType.getType();
    if (valueRawType.equals(byte[].class)) {
      return (T) EntityUtils.toByteArray(entity);
    } else if (valueRawType.equals(File.class)) {
      return (T) downloadFileFromResponse(response);
    }
    String mimeType = getResponseMimeType(response);
    if (mimeType == null || isJsonMime(mimeType)) {
      // Assume json if no mime type
      // convert input stream to string
      String content = EntityUtils.toString(entity);

      if ("".equals(content)) { // returns null for empty body
        return null;
      }

      return objectMapper.readValue(content, valueType);
    } else if (mimeType.toLowerCase().startsWith("text/")
            || mimeType.toLowerCase().contains("yaml")) {
      return (T) EntityUtils.toString(entity);
    } else {
      Map<String, List<String>> responseHeaders = transformResponseHeaders(response.getHeaders());
      throw new ApiException(
          "Deserialization for content type '" + mimeType + "' not supported for type '" + valueType + "'",
          response.getCode(),
          responseHeaders,
          EntityUtils.toString(entity)
      );
    }
  }

  protected File downloadFileFromResponse(CloseableHttpResponse response) throws IOException {
    Header contentDispositionHeader = response.getFirstHeader("Content-Disposition");
    String contentDisposition = contentDispositionHeader == null ? null : contentDispositionHeader.getValue();
    File file = prepareDownloadFile(contentDisposition);
    Files.copy(response.getEntity().getContent(), file.toPath(), StandardCopyOption.REPLACE_EXISTING);
    return file;
  }

  protected File prepareDownloadFile(String contentDisposition) throws IOException {
    String filename = null;
    if (contentDisposition != null && !"".equals(contentDisposition)) {
      // Get filename from the Content-Disposition header.
      Pattern pattern = Pattern.compile("filename=['\"]?([^'\"\\s]+)['\"]?");
      Matcher matcher = pattern.matcher(contentDisposition);
      if (matcher.find())
        filename = matcher.group(1);
    }

    String prefix;
    String suffix = null;
    if (filename == null) {
      prefix = "download-";
      suffix = "";
    } else {
      int pos = filename.lastIndexOf('.');
      if (pos == -1) {
        prefix = filename + "-";
      } else {
        prefix = filename.substring(0, pos) + "-";
        suffix = filename.substring(pos);
      }
      // Files.createTempFile requires the prefix to be at least three characters long
      if (prefix.length() < 3)
        prefix = "download-";
    }

    if (tempFolderPath == null)
      return Files.createTempFile(prefix, suffix).toFile();
    else
      return Files.createTempFile(Paths.get(tempFolderPath), prefix, suffix).toFile();
  }

  /**
   * Returns the URL of the client as defined by the server (if exists) or the base path.
   *
   * @return The URL for the client.
   */
  public String getBaseURL() {
    String baseURL;
    if (serverIndex != null) {
      if (serverIndex < 0 || serverIndex >= servers.size()) {
        throw new ArrayIndexOutOfBoundsException(String.format(
          Locale.ROOT,
          "Invalid index %d when selecting the host settings. Must be less than %d", serverIndex, servers.size()
        ));
      }
      baseURL = servers.get(serverIndex).URL(serverVariables);
    } else {
      baseURL = basePath;
    }
    return baseURL;
  }

  /**
   * Build full URL by concatenating base URL, the given sub path and query parameters.
   *
   * @param path The sub path
   * @param queryParams The query parameters
   * @param collectionQueryParams The collection query parameters
   * @param urlQueryDeepObject URL query string of the deep object parameters
   * @return The full URL
   */
  protected String buildUrl(String path, List<Pair> queryParams, List<Pair> collectionQueryParams, String urlQueryDeepObject) {
    String baseURL = getBaseURL();

    final StringBuilder url = new StringBuilder();
    url.append(baseURL).append(path);

    if (queryParams != null && !queryParams.isEmpty()) {
      // support (constant) query string in `path`, e.g. "/posts?draft=1"
      String prefix = path.contains("?") ? "&" : "?";
      for (Pair param : queryParams) {
        if (param.getValue() != null) {
          if (prefix != null) {
            url.append(prefix);
            prefix = null;
          } else {
            url.append("&");
          }
          String value = parameterToString(param.getValue());
          // query parameter value already escaped as part of parameterToPair
          url.append(escapeString(param.getName())).append("=").append(value);
        }
      }
    }

    if (collectionQueryParams != null && !collectionQueryParams.isEmpty()) {
      String prefix = url.toString().contains("?") ? "&" : "?";
      for (Pair param : collectionQueryParams) {
        if (param.getValue() != null) {
          if (prefix != null) {
            url.append(prefix);
            prefix = null;
          } else {
            url.append("&");
          }
          String value = parameterToString(param.getValue());
          // collection query parameter value already escaped as part of parameterToPairs
          url.append(escapeString(param.getName())).append("=").append(value);
        }
      }
    }

    if (urlQueryDeepObject != null && urlQueryDeepObject.length() > 0) {
      url.append(url.toString().contains("?") ? "&" : "?");
      url.append(urlQueryDeepObject);
    }

    return url.toString();
  }

  /** The exception for a non-2xx response: reads its body, falling back to "HTTP &lt;status&gt;" when there is none. */
  ApiException errorResponse(ClassicHttpResponse response) throws IOException, ParseException {
    HttpEntity entity = response.getEntity();
    String body = entity != null ? EntityUtils.toString(entity) : "HTTP " + response.getCode();
    return errorResponse(response.getCode(), transformResponseHeaders(response.getHeaders()), body, null);
  }

  /**
   * A proxy's 407 (its body is often empty or an HTML page) says what failed and what to check instead.
   */
  private ApiException errorResponse(int statusCode, Map<String, List<String>> responseHeaders, String body, Throwable cause) {
    if (statusCode == HttpStatus.SC_PROXY_AUTHENTICATION_REQUIRED && proxy != null) {
      return new ApiException("Proxy authentication failed (HTTP 407) at %s:%d: %s".formatted(
              proxy.getHost(), proxy.getPort(), proxy.hasCredentials()
                  ? "check the proxy username and password"
                  : "the proxy requires authentication, configure a proxy username and password"),
          cause, statusCode, responseHeaders, body);
    }
    return new ApiException(body, cause, statusCode, responseHeaders, body);
  }

  /**
   * The exception for a failed exchange. On an HTTPS target the proxy answers the CONNECT, and httpclient reports a
   * refusal as a {@link TunnelRefusedException} with the status only in its message: map it like an HTTP response.
   */
  ApiException requestFailure(Exception e) {
    if (proxy == null) {
      return new ApiException(e);
    }
    for (Throwable t = e; t != null; t = t.getCause()) {
      // httpclient has no status getter here: if its message format changes, this falls back to the plain ApiException
      // below, and httpsTarget_wrongCredentials_failsWith407 fails.
      if (t instanceof TunnelRefusedException refused
          && TUNNEL_STATUS.matcher(String.valueOf(refused.getMessage())).find()) {
        return errorResponse(HttpStatus.SC_PROXY_AUTHENTICATION_REQUIRED, null, refused.getResponseMessage(), e);
      }
    }
    return new ApiException(e);
  }

  protected boolean isSuccessfulStatus(int statusCode) {
    return statusCode >= 200 && statusCode < 300;
  }

  protected boolean isBodyAllowed(String method) {
    return bodyMethods.contains(method);
  }

  protected Cookie buildCookie(String key, String value, URI uri) {
    BasicClientCookie cookie = new BasicClientCookie(key, value);
    cookie.setDomain(uri.getHost());
    cookie.setPath("/");
    return cookie;
  }

  protected <T> T processResponse(CloseableHttpResponse response, TypeReference<T> returnType) throws ApiException, IOException, ParseException {
    int statusCode = response.getCode();
    lastStatusCode.set(statusCode);
    if (statusCode == HttpStatus.SC_NO_CONTENT) {
      return null;
    }

    Map<String, List<String>> responseHeaders = transformResponseHeaders(response.getHeaders());
    lastResponseHeaders.set(responseHeaders);

    if (isSuccessfulStatus(statusCode)) {
      return this.deserialize(response, returnType);
    } else {
      throw errorResponse(response);
    }
  }

  /**
   * Invoke API by sending HTTP request with the given options.
   *
   * @param <T> Type
   * @param path The sub-path of the HTTP URL
   * @param method The request method, one of "GET", "POST", "PUT", and "DELETE"
   * @param queryParams The query parameters
   * @param collectionQueryParams The collection query parameters
   * @param urlQueryDeepObject A URL query string for deep object parameters
   * @param body The request body object - if it is not binary, otherwise null
   * @param headerParams The header parameters
   * @param cookieParams The cookie parameters
   * @param formParams The form parameters
   * @param accept The request's Accept header
   * @param contentType The request's Content-Type header
   * @param authNames The authentications to apply
   * @param returnType Return type
   * @return The response body in type of string
   * @throws ApiException API exception
   */
   public <T> T invokeAPI(
       String path,
       String method,
       List<Pair> queryParams,
       List<Pair> collectionQueryParams,
       String urlQueryDeepObject,
       Object body,
       Map<String, String> headerParams,
       Map<String, String> cookieParams,
       Map<String, Object> formParams,
       String accept,
       String contentType,
       String[] authNames,
       TypeReference<T> returnType) throws ApiException {
    if (body != null && !formParams.isEmpty()) {
      throw new ApiException("Cannot have body and form params");
    }

    updateParamsForAuth(authNames, queryParams, headerParams, cookieParams);
    final String url = buildUrl(path, queryParams, collectionQueryParams, urlQueryDeepObject);

    ClassicRequestBuilder builder = ClassicRequestBuilder.create(method);
    builder.setUri(url);

    if (accept != null) {
      builder.addHeader("Accept", accept);
    }
    for (Entry<String, String> keyValue : headerParams.entrySet()) {
      builder.addHeader(keyValue.getKey(), keyValue.getValue());
    }
    for (Map.Entry<String,String> keyValue : defaultHeaderMap.entrySet()) {
      if (!headerParams.containsKey(keyValue.getKey())) {
        builder.addHeader(keyValue.getKey(), keyValue.getValue());
      }
    }

    BasicCookieStore store = new BasicCookieStore();
    for (Entry<String, String> keyValue : cookieParams.entrySet()) {
      store.addCookie(buildCookie(keyValue.getKey(), keyValue.getValue(), builder.getUri()));
    }
    for (Entry<String,String> keyValue : defaultCookieMap.entrySet()) {
      if (!cookieParams.containsKey(keyValue.getKey())) {
        store.addCookie(buildCookie(keyValue.getKey(), keyValue.getValue(), builder.getUri()));
      }
    }

    HttpClientContext context = HttpClientContext.create();
    context.setCookieStore(store);
    applyProxyAuthCache(context);

    ContentType contentTypeObj = getContentType(contentType);
    boolean isMultipart = contentTypeObj != null
        && contentTypeObj.getMimeType().equals(ContentType.MULTIPART_FORM_DATA.getMimeType());
    if (body != null || !formParams.isEmpty() || isMultipart) {
      if (isBodyAllowed(method)) {
        // Add entity if we have content and a valid method. A multipart request is
        // serialized even with no form params: some endpoints (e.g. replay-with-inputs)
        // require a well-formed empty multipart body (with a boundary), which the server
        // binds — an empty text body is rejected with "Required Body not specified".
        builder.setEntity(serialize(body, formParams, contentTypeObj));
      } else {
        throw new ApiException("method " + method + " does not support a request body");
      }
    } else if (isBodyAllowed(method)) {
      builder.setEntity(new StringEntity("", contentTypeObj));
    }

    try (CloseableHttpResponse response = httpClient.execute(builder.build(), context)) {
      return processResponse(response, returnType);
    } catch (IOException | ParseException e) {
      throw requestFailure(e);
    }
  }

  /**
   * Update query and header parameters based on authentication settings.
   *
   * @param authNames The authentications to apply
   * @param queryParams Query parameters
   * @param headerParams Header parameters
   * @param cookieParams Cookie parameters
   */
  protected void updateParamsForAuth(String[] authNames, List<Pair> queryParams, Map<String, String> headerParams, Map<String, String> cookieParams) {
    for (String authName : authNames) {
      Authentication auth = authentications.get(authName);
      if (auth == null) throw new RuntimeException("Authentication undefined: " + authName);
      auth.applyToParams(queryParams, headerParams, cookieParams);
    }
  }


  public org.apache.hc.client5.http.impl.classic.CloseableHttpResponse openEventStream(
          String path,
          List<Pair> queryParams,
          List<Pair> collectionQueryParams,
          String urlQueryDeepObject,
          Map<String, String> headerParams,
          Map<String, String> cookieParams,
          String[] authNames) throws ApiException {
    return openEventStream(path, queryParams, collectionQueryParams, urlQueryDeepObject,
            headerParams, cookieParams, authNames, null);
  }

  /**
   * Opens an SSE stream. When {@code requestRef} is provided, the (cancellable)
   * request is exposed through it so callers can {@code abort()} the exchange:
   * closing the response of a live event stream would try to drain it to EOF
   * and block, while abort releases the connection immediately.
   */
  public org.apache.hc.client5.http.impl.classic.CloseableHttpResponse openEventStream(
          String path,
          List<Pair> queryParams,
          List<Pair> collectionQueryParams,
          String urlQueryDeepObject,
          Map<String, String> headerParams,
          Map<String, String> cookieParams,
          String[] authNames,
          java.util.concurrent.atomic.AtomicReference<org.apache.hc.client5.http.classic.methods.HttpUriRequestBase> requestRef) throws ApiException {
    updateParamsForAuth(authNames, queryParams, headerParams, cookieParams);
    final String url = buildUrl(path, queryParams, collectionQueryParams, urlQueryDeepObject);

    org.apache.hc.client5.http.classic.methods.HttpGet request =
            new org.apache.hc.client5.http.classic.methods.HttpGet(url);
    if (requestRef != null) {
      requestRef.set(request);
    }

    request.addHeader("Accept", "text/event-stream");
    // SSE must not be gzip-compressed: the decompressing stream buffers small
    // events and readLine() would block until the (never-ending) stream closes
    request.addHeader("Accept-Encoding", "identity");

    for (Entry<String, String> keyValue : headerParams.entrySet()) {
      request.addHeader(keyValue.getKey(), keyValue.getValue());
    }
    for (Map.Entry<String,String> keyValue : defaultHeaderMap.entrySet()) {
      if (!headerParams.containsKey(keyValue.getKey())) {
        request.addHeader(keyValue.getKey(), keyValue.getValue());
      }
    }

    BasicCookieStore store = new BasicCookieStore();
    try {
      for (Entry<String, String> keyValue : cookieParams.entrySet()) {
        store.addCookie(buildCookie(keyValue.getKey(), keyValue.getValue(), request.getUri()));
      }
      for (Entry<String,String> keyValue : defaultCookieMap.entrySet()) {
        if (!cookieParams.containsKey(keyValue.getKey())) {
          store.addCookie(buildCookie(keyValue.getKey(), keyValue.getValue(), request.getUri()));
        }
      }
    } catch (java.net.URISyntaxException e) {
      throw new ApiException(e);
    }

    HttpClientContext context = HttpClientContext.create();
    context.setCookieStore(store);
    applyProxyAuthCache(context);

    try {
      return httpClient.execute(request, context);
    } catch (IOException e) {
      throw requestFailure(e);
    }
  }



}
