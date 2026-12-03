package io.kestra.sdk.api;

import com.sun.net.httpserver.HttpServer;
import io.kestra.sdk.internal.ApiClient;
import io.kestra.sdk.model.AssetsControllerRunAssetOperationRequest;
import io.kestra.sdk.model.AssetsControllerRunAssetOperationResponse;
import org.junit.jupiter.api.Test;

import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RunAssetOperationTest {

    @Test
    void runAssetOperationPostsTheOperationAndReadsTheStartedExecution() throws Exception {
        var request = new AtomicReference<String>();
        var server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", exchange -> {
            request.set(exchange.getRequestMethod() + " " + exchange.getRequestURI().getRawPath() + " " + new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            byte[] body = "{\"executionId\":\"exec1\",\"namespace\":\"company.infra\",\"flowId\":\"deploy\"}".getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
        server.start();
        try {
            var api = new AssetsApi(new ApiClient().setBasePath("http://127.0.0.1:" + server.getAddress().getPort()));

            AssetsControllerRunAssetOperationResponse started = api.runAssetOperation(
                "gpdemo-1", "main", new AssetsControllerRunAssetOperationRequest().name("drift-check").flowId("deploy")
            );

            assertEquals("POST /api/v1/main/assets/gpdemo-1/operations/run {\"name\":\"drift-check\",\"flowId\":\"deploy\"}", request.get());
            assertEquals(new AssetsControllerRunAssetOperationResponse().executionId("exec1").namespace("company.infra").flowId("deploy"), started);
        } finally {
            server.stop(0);
        }
    }
}
