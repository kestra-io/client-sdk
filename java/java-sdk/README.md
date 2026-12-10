# kestra-api-client — Kestra Java SDK

Official Java SDK for the [Kestra](https://kestra.io) API. Use it to manage
flows, executions and other resources programmatically from a Java
application.

All API operations, except for Instance-owner-only endpoints, require a tenant
identifier in the HTTP path. Endpoints designated as Instance-owner-only are not
tenant-scoped.

- Artifact: [`io.kestra:kestra-api-client`](https://central.sonatype.com/artifact/io.kestra/kestra-api-client)
- Source: <https://github.com/kestra-io/client-sdk> (`java/java-sdk`)
- Requires Java 25+

> This SDK is hand-written. Do not regenerate it — edit the sources under
> `java/java-sdk` directly.

## Installation

### Maven

```xml
<dependency>
  <groupId>io.kestra</groupId>
  <artifactId>kestra-api-client</artifactId>
  <version>2.0.1</version>
</dependency>
```

### Gradle

```groovy
implementation "io.kestra:kestra-api-client:2.0.1"
```

To build it from source and install it to your local Maven repository, run
`./gradlew publishToMavenLocal`. Releases are published to Maven Central by CI
(see `.github/workflows/java-sdk-release.yml`).

## Getting started

Build a single `KestraClient` with the builder, then reach every API through its
accessors (`flows()`, `executions()`, `kv()`, ...):

```java
import io.kestra.sdk.KestraClient;
import io.kestra.sdk.model.FlowWithSource;
import io.kestra.sdk.model.PagedResultsFlow;

import java.util.List;

public class Example {
    public static void main(String[] args) {
        KestraClient kestraClient = KestraClient.builder()
            .url("http://localhost:8080")
            .basicAuth(System.getenv("KESTRA_USERNAME"), System.getenv("KESTRA_PASSWORD"))
            // ...or a bearer token (service-account API token / JWT):
            // .tokenAuth(System.getenv("KESTRA_TOKEN"))
            .build();
        String tenant = "main";

        // List the first page of flows in the tenant.
        PagedResultsFlow flows = kestraClient.flows().searchFlows(tenant, 1, 10, null, List.of());
        System.out.println("Found " + flows.getResults().size() + " flows");

        // Create a new flow from its YAML source.
        String flow = """
            id: hello_from_sdk
            namespace: company.team

            tasks:
              - id: hello
                type: io.kestra.plugin.core.log.Log
                message: Hello from the Kestra Java SDK!
            """;
        FlowWithSource created = kestraClient.flows().createFlow(tenant, flow);
        System.out.println("Created flow " + created.getNamespace() + "." + created.getId());
    }
}
```

## Errors

API calls throw `io.kestra.sdk.internal.ApiException` (an unchecked exception)
on non-2xx responses:

```java
import io.kestra.sdk.internal.ApiException;

try {
    kestraClient.flows().flow("company.team", "does_not_exist", tenant, null, null, null);
} catch (ApiException e) {
    System.err.println("Kestra API returned " + e.getCode() + ": " + e.getResponseBody());
}
```

## Documentation for API Endpoints

All URIs are relative to *http://localhost*

Class | Method | HTTP request | Description
------------ | ------------- | ------------- | -------------
*AppsApi* | [**app**](docs/AppsApi.md#app) | **GET** /api/v1/{tenant}/apps/{uid} | Retrieve an app
*AppsApi* | [**bulkDeleteApps**](docs/AppsApi.md#bulkDeleteApps) | **DELETE** /api/v1/{tenant}/apps | Delete existing apps
*AppsApi* | [**bulkDisableApps**](docs/AppsApi.md#bulkDisableApps) | **POST** /api/v1/{tenant}/apps/disable | Disable existing apps
*AppsApi* | [**bulkEnableApps**](docs/AppsApi.md#bulkEnableApps) | **POST** /api/v1/{tenant}/apps/enable | Enable existing apps
*AppsApi* | [**bulkExportApps**](docs/AppsApi.md#bulkExportApps) | **POST** /api/v1/{tenant}/apps/export | Export apps as a ZIP archive of YAML sources.
*AppsApi* | [**bulkImportApps**](docs/AppsApi.md#bulkImportApps) | **POST** /api/v1/{tenant}/apps/import |     Import apps as a ZIP archive of yaml sources or a multi-objects YAML file.     When sending a Yaml that contains one or more apps, a list of index is returned.     When sending a ZIP archive, a list of files that couldn&#39;t be imported is returned. 
*AppsApi* | [**createApp**](docs/AppsApi.md#createApp) | **POST** /api/v1/{tenant}/apps | Create a new app
*AppsApi* | [**deleteApp**](docs/AppsApi.md#deleteApp) | **DELETE** /api/v1/{tenant}/apps/{uid} | Delete an existing app
*AppsApi* | [**disableApp**](docs/AppsApi.md#disableApp) | **POST** /api/v1/{tenant}/apps/{uid}/disable | Disable the app.
*AppsApi* | [**enableApp**](docs/AppsApi.md#enableApp) | **POST** /api/v1/{tenant}/apps/{uid}/enable | Enable the app.
*AppsApi* | [**fileMetaFromAppExecution**](docs/AppsApi.md#fileMetaFromAppExecution) | **GET** /api/v1/{tenant}/apps/view/{id}/file/meta | Get file meta information from an app execution
*AppsApi* | [**filePreviewFromAppExecution**](docs/AppsApi.md#filePreviewFromAppExecution) | **GET** /api/v1/{tenant}/apps/view/{id}/file/preview | Get file preview from an app execution
*AppsApi* | [**listTags**](docs/AppsApi.md#listTags) | **GET** /api/v1/{tenant}/apps/tags | Get all the app tags
*AppsApi* | [**logsFromAppExecution**](docs/AppsApi.md#logsFromAppExecution) | **GET** /api/v1/{tenant}/apps/view/{uid}/logs/download | Download logs for an app execution
*AppsApi* | [**searchApps**](docs/AppsApi.md#searchApps) | **GET** /api/v1/{tenant}/apps/search | Search for apps
*AppsApi* | [**searchAppsFromCatalog**](docs/AppsApi.md#searchAppsFromCatalog) | **GET** /api/v1/{tenant}/apps/catalog | Search for apps from catalog
*AppsApi* | [**streamEventsFromApp**](docs/AppsApi.md#streamEventsFromApp) | **GET** /api/v1/{tenant}/apps/view/{id}/streams/{stream} | Get an event stream from a given app.
*AppsApi* | [**updateApp**](docs/AppsApi.md#updateApp) | **PUT** /api/v1/{tenant}/apps/{uid} | Update an existing app
*AssetsApi* | [**asset**](docs/AssetsApi.md#asset) | **GET** /api/v1/{tenant}/assets/{id} | Retrieve an asset
*AssetsApi* | [**assetDependencies**](docs/AssetsApi.md#assetDependencies) | **GET** /api/v1/{tenant}/assets/{id}/dependencies | Get the relation graph around an asset
*AssetsApi* | [**assetRelationSummary**](docs/AssetsApi.md#assetRelationSummary) | **GET** /api/v1/{tenant}/assets/{id}/relations/summary | Summarize the relations of an asset, grouped by kind and direction
*AssetsApi* | [**assetRelations**](docs/AssetsApi.md#assetRelations) | **GET** /api/v1/{tenant}/assets/{id}/relations | One page of the relations of an asset for one kind and direction
*AssetsApi* | [**clearAssetParent**](docs/AssetsApi.md#clearAssetParent) | **DELETE** /api/v1/{tenant}/assets/{id}/parent | Detach the asset from the one it is part of
*AssetsApi* | [**createAsset**](docs/AssetsApi.md#createAsset) | **POST** /api/v1/{tenant}/assets | Create a new asset
*AssetsApi* | [**createAssetRelation**](docs/AssetsApi.md#createAssetRelation) | **POST** /api/v1/{tenant}/assets/{id}/relations | Create a relation from an asset by hand
*AssetsApi* | [**deleteAsset**](docs/AssetsApi.md#deleteAsset) | **DELETE** /api/v1/{tenant}/assets/{id} | Delete an asset
*AssetsApi* | [**deleteAssetRelation**](docs/AssetsApi.md#deleteAssetRelation) | **DELETE** /api/v1/{tenant}/assets/{id}/relations/{uid} | Remove one relation of an asset
*AssetsApi* | [**deleteAssetUsagesByQuery**](docs/AssetsApi.md#deleteAssetUsagesByQuery) | **DELETE** /api/v1/{tenant}/assets/usages/by-query | Delete asset usages by query, hard-delete (purge) only
*AssetsApi* | [**deleteAssetsByIds**](docs/AssetsApi.md#deleteAssetsByIds) | **DELETE** /api/v1/{tenant}/assets/by-ids | Delete assets by asset ids
*AssetsApi* | [**deleteAssetsByQuery**](docs/AssetsApi.md#deleteAssetsByQuery) | **DELETE** /api/v1/{tenant}/assets/by-query | Delete assets by query
*AssetsApi* | [**flowAssetDependencies**](docs/AssetsApi.md#flowAssetDependencies) | **GET** /api/v1/{tenant}/flows/{namespace}/{id}/asset-dependencies | Get the relation graph around a flow
*AssetsApi* | [**searchAssetUsages**](docs/AssetsApi.md#searchAssetUsages) | **GET** /api/v1/{tenant}/assets/usages/search | Search for asset usages
*AssetsApi* | [**searchAssets**](docs/AssetsApi.md#searchAssets) | **GET** /api/v1/{tenant}/assets/search | Search for assets
*AssetsApi* | [**setAssetParent**](docs/AssetsApi.md#setAssetParent) | **PUT** /api/v1/{tenant}/assets/{id}/parent | Set the asset this one is part of
*AssetsApi* | [**updateAsset**](docs/AssetsApi.md#updateAsset) | **PUT** /api/v1/{tenant}/assets/{id} | Update an existing asset
*BlueprintsApi* | [**blueprint**](docs/BlueprintsApi.md#blueprint) | **GET** /api/v1/{tenant}/blueprints/community/{kind}/{id} | Retrieve a blueprint
*BlueprintsApi* | [**blueprintGraph**](docs/BlueprintsApi.md#blueprintGraph) | **GET** /api/v1/{tenant}/blueprints/community/{kind}/{id}/graph | Retrieve a blueprint graph
*BlueprintsApi* | [**blueprintSource**](docs/BlueprintsApi.md#blueprintSource) | **GET** /api/v1/{tenant}/blueprints/community/{kind}/{id}/source | Retrieve a blueprint source code
*BlueprintsApi* | [**createFlowBlueprint**](docs/BlueprintsApi.md#createFlowBlueprint) | **POST** /api/v1/{tenant}/blueprints/flows | Create a Flow Blueprint
*BlueprintsApi* | [**createInternalBlueprints**](docs/BlueprintsApi.md#createInternalBlueprints) | **POST** /api/v1/{tenant}/blueprints/custom | Create a new internal blueprint
*BlueprintsApi* | [**deleteFlowBlueprints**](docs/BlueprintsApi.md#deleteFlowBlueprints) | **DELETE** /api/v1/{tenant}/blueprints/flows/{id} | Delete an Flow Blueprint
*BlueprintsApi* | [**deleteInternalBlueprints**](docs/BlueprintsApi.md#deleteInternalBlueprints) | **DELETE** /api/v1/{tenant}/blueprints/custom/{id} | Delete an internal blueprint
*BlueprintsApi* | [**flowBlueprint**](docs/BlueprintsApi.md#flowBlueprint) | **GET** /api/v1/{tenant}/blueprints/flow/{id} | Retrieve an flow blueprint
*BlueprintsApi* | [**flowBlueprintById**](docs/BlueprintsApi.md#flowBlueprintById) | **GET** /api/v1/{tenant}/blueprints/flows/{id} | Retrieve an flow blueprint
*BlueprintsApi* | [**internalBlueprint**](docs/BlueprintsApi.md#internalBlueprint) | **GET** /api/v1/{tenant}/blueprints/custom/{id} | Retrieve an internal blueprint
*BlueprintsApi* | [**internalBlueprintFlow**](docs/BlueprintsApi.md#internalBlueprintFlow) | **GET** /api/v1/{tenant}/blueprints/custom/{id}/source | Retrieve an internal blueprint source code
*BlueprintsApi* | [**searchBlueprints**](docs/BlueprintsApi.md#searchBlueprints) | **GET** /api/v1/{tenant}/blueprints/community/{kind} | List all blueprints
*BlueprintsApi* | [**searchInternalBlueprints**](docs/BlueprintsApi.md#searchInternalBlueprints) | **GET** /api/v1/{tenant}/blueprints/custom | List all internal blueprints
*BlueprintsApi* | [**updateFlowBlueprint**](docs/BlueprintsApi.md#updateFlowBlueprint) | **PUT** /api/v1/{tenant}/blueprints/flows/{id} | Update a Flow Blueprint
*BlueprintsApi* | [**updateInternalBlueprints**](docs/BlueprintsApi.md#updateInternalBlueprints) | **PUT** /api/v1/{tenant}/blueprints/custom/{id} | Update an internal blueprint
*BlueprintsApi* | [**useBlueprintTemplate**](docs/BlueprintsApi.md#useBlueprintTemplate) | **POST** /api/v1/{tenant}/blueprints/flows/{id}/use-template | Use a Flow Blueprint template to generate a Flow source
*DashboardsApi* | [**createDashboard**](docs/DashboardsApi.md#createDashboard) | **POST** /api/v1/{tenant}/dashboards | Create a dashboard from yaml source
*DashboardsApi* | [**dashboard**](docs/DashboardsApi.md#dashboard) | **GET** /api/v1/{tenant}/dashboards/{id} | Get a dashboard
*DashboardsApi* | [**dashboardChartData**](docs/DashboardsApi.md#dashboardChartData) | **POST** /api/v1/{tenant}/dashboards/{id}/charts/{chartId} | Generate a dashboard chart data
*DashboardsApi* | [**defaultDashboards**](docs/DashboardsApi.md#defaultDashboards) | **GET** /api/v1/{tenant}/dashboards/settings/default-dashboards | Get default dashboards
*DashboardsApi* | [**deleteDashboard**](docs/DashboardsApi.md#deleteDashboard) | **DELETE** /api/v1/{tenant}/dashboards/{id} | Delete a dashboard
*DashboardsApi* | [**exportChart**](docs/DashboardsApi.md#exportChart) | **POST** /api/v1/{tenant}/dashboards/charts/export | Export a chart data to CSV or ION
*DashboardsApi* | [**exportDashboardChart**](docs/DashboardsApi.md#exportDashboardChart) | **POST** /api/v1/{tenant}/dashboards/{id}/charts/{chartId}/export | Export a dashboard chart data to CSV or ION
*DashboardsApi* | [**previewChart**](docs/DashboardsApi.md#previewChart) | **POST** /api/v1/{tenant}/dashboards/charts/preview | Preview a chart data
*DashboardsApi* | [**searchDashboards**](docs/DashboardsApi.md#searchDashboards) | **GET** /api/v1/{tenant}/dashboards | Search for dashboards
*DashboardsApi* | [**updateDashboard**](docs/DashboardsApi.md#updateDashboard) | **PUT** /api/v1/{tenant}/dashboards/{id} | Update a dashboard
*DashboardsApi* | [**validateChart**](docs/DashboardsApi.md#validateChart) | **POST** /api/v1/{tenant}/dashboards/validate/chart | Validate a chart from yaml source
*DashboardsApi* | [**validateDashboard**](docs/DashboardsApi.md#validateDashboard) | **POST** /api/v1/{tenant}/dashboards/validate | Validate dashboard from yaml source
*ExecutionsApi* | [**createExecution**](docs/ExecutionsApi.md#createExecution) | **POST** /api/v1/{tenant}/executions/{namespace}/{id} | Create a new execution for a flow
*ExecutionsApi* | [**deleteExecution**](docs/ExecutionsApi.md#deleteExecution) | **DELETE** /api/v1/{tenant}/executions/{executionId} | Delete an execution
*ExecutionsApi* | [**deleteExecutionsByIds**](docs/ExecutionsApi.md#deleteExecutionsByIds) | **DELETE** /api/v1/{tenant}/executions/by-ids | Delete a list of executions
*ExecutionsApi* | [**deleteExecutionsByIdsInBackground**](docs/ExecutionsApi.md#deleteExecutionsByIdsInBackground) | **DELETE** /api/v1/{tenant}/executions/by-ids | Delete a list of executions in the background
*ExecutionsApi* | [**deleteExecutionsByQuery**](docs/ExecutionsApi.md#deleteExecutionsByQuery) | **DELETE** /api/v1/{tenant}/executions/by-query | Delete executions filter by query parameters
*ExecutionsApi* | [**deleteExecutionsByQueryInBackground**](docs/ExecutionsApi.md#deleteExecutionsByQueryInBackground) | **DELETE** /api/v1/{tenant}/executions/by-query | Delete executions filter by query parameters in the background
*ExecutionsApi* | [**downloadFileFromExecution**](docs/ExecutionsApi.md#downloadFileFromExecution) | **GET** /api/v1/{tenant}/executions/{executionId}/file | Download file for an execution
*ExecutionsApi* | [**evalExpression**](docs/ExecutionsApi.md#evalExpression) | **POST** /api/v1/{tenant}/executions/{executionId}/eval | Evaluate a variable expression for this execution
*ExecutionsApi* | [**execution**](docs/ExecutionsApi.md#execution) | **GET** /api/v1/{tenant}/executions/{executionId} | Get an execution
*ExecutionsApi* | [**executionFlowGraph**](docs/ExecutionsApi.md#executionFlowGraph) | **GET** /api/v1/{tenant}/executions/{executionId}/graph | Generate a graph for an execution
*ExecutionsApi* | [**fileMetadatasFromExecution**](docs/ExecutionsApi.md#fileMetadatasFromExecution) | **GET** /api/v1/{tenant}/executions/{executionId}/file/metas | Get file meta information for an execution
*ExecutionsApi* | [**flowFromExecution**](docs/ExecutionsApi.md#flowFromExecution) | **GET** /api/v1/{tenant}/executions/flows/{namespace}/{flowId} | Get flow information&#39;s for an execution
*ExecutionsApi* | [**flowFromExecutionById**](docs/ExecutionsApi.md#flowFromExecutionById) | **GET** /api/v1/{tenant}/executions/{executionId}/flow | Get flow information&#39;s for an execution
*ExecutionsApi* | [**followDependenciesExecution**](docs/ExecutionsApi.md#followDependenciesExecution) | **GET** /api/v1/{tenant}/executions/{executionId}/follow-dependencies | Follow all execution dependencies executions
*ExecutionsApi* | [**followExecution**](docs/ExecutionsApi.md#followExecution) | **GET** /api/v1/{tenant}/executions/{executionId}/follow | Follow an execution
*ExecutionsApi* | [**forceRunByIds**](docs/ExecutionsApi.md#forceRunByIds) | **POST** /api/v1/{tenant}/executions/force-run/by-ids | Force run a list of executions asynchronously
*ExecutionsApi* | [**forceRunExecution**](docs/ExecutionsApi.md#forceRunExecution) | **POST** /api/v1/{tenant}/executions/{executionId}/force-run | Force run an execution
*ExecutionsApi* | [**forceRunExecutionsByQuery**](docs/ExecutionsApi.md#forceRunExecutionsByQuery) | **POST** /api/v1/{tenant}/executions/force-run/by-query | Force run executions filter by query parameters asynchronously
*ExecutionsApi* | [**killExecution**](docs/ExecutionsApi.md#killExecution) | **DELETE** /api/v1/{tenant}/executions/{executionId}/kill | Kill an execution
*ExecutionsApi* | [**killExecutionsByIds**](docs/ExecutionsApi.md#killExecutionsByIds) | **DELETE** /api/v1/{tenant}/executions/kill/by-ids | Kill a list of executions asynchronously
*ExecutionsApi* | [**killExecutionsByQuery**](docs/ExecutionsApi.md#killExecutionsByQuery) | **DELETE** /api/v1/{tenant}/executions/kill/by-query | Kill executions filter by query parameters
*ExecutionsApi* | [**latestExecutions**](docs/ExecutionsApi.md#latestExecutions) | **POST** /api/v1/{tenant}/executions/latest | Get the latest execution for given flows
*ExecutionsApi* | [**pauseExecution**](docs/ExecutionsApi.md#pauseExecution) | **POST** /api/v1/{tenant}/executions/{executionId}/pause | Pause a running execution.
*ExecutionsApi* | [**pauseExecutionsByIds**](docs/ExecutionsApi.md#pauseExecutionsByIds) | **POST** /api/v1/{tenant}/executions/pause/by-ids | Pause a list of running executions asynchronously
*ExecutionsApi* | [**pauseExecutionsByQuery**](docs/ExecutionsApi.md#pauseExecutionsByQuery) | **POST** /api/v1/{tenant}/executions/pause/by-query | Pause executions filter by query parameters asynchronously
*ExecutionsApi* | [**replayExecution**](docs/ExecutionsApi.md#replayExecution) | **POST** /api/v1/{tenant}/executions/{executionId}/replay | Create a new execution from an old one and start it from a specified task run id
*ExecutionsApi* | [**replayExecutionWithInputs**](docs/ExecutionsApi.md#replayExecutionWithInputs) | **POST** /api/v1/{tenant}/executions/{executionId}/replay-with-inputs | Create a new execution from an old one and start it from a specified task run id
*ExecutionsApi* | [**replayExecutionsByIds**](docs/ExecutionsApi.md#replayExecutionsByIds) | **POST** /api/v1/{tenant}/executions/replay/by-ids | Create new executions from old ones asynchronously. Keep the flow revision
*ExecutionsApi* | [**replayExecutionsByQuery**](docs/ExecutionsApi.md#replayExecutionsByQuery) | **POST** /api/v1/{tenant}/executions/replay/by-query | Create new executions from old ones filter by query parameters asynchronously. Keep the flow revision
*ExecutionsApi* | [**restartExecution**](docs/ExecutionsApi.md#restartExecution) | **POST** /api/v1/{tenant}/executions/{executionId}/restart | Restart a new execution from an old one
*ExecutionsApi* | [**restartExecutionsByIds**](docs/ExecutionsApi.md#restartExecutionsByIds) | **POST** /api/v1/{tenant}/executions/restart/by-ids | Restart a list of executions asynchronously
*ExecutionsApi* | [**restartExecutionsByQuery**](docs/ExecutionsApi.md#restartExecutionsByQuery) | **POST** /api/v1/{tenant}/executions/restart/by-query | Restart executions filter by query parameters asynchronously
*ExecutionsApi* | [**resumeExecution**](docs/ExecutionsApi.md#resumeExecution) | **POST** /api/v1/{tenant}/executions/{executionId}/resume | Resume a paused execution.
*ExecutionsApi* | [**resumeExecutionsByIds**](docs/ExecutionsApi.md#resumeExecutionsByIds) | **POST** /api/v1/{tenant}/executions/resume/by-ids | Resume a list of paused executions asynchronously
*ExecutionsApi* | [**resumeExecutionsByQuery**](docs/ExecutionsApi.md#resumeExecutionsByQuery) | **POST** /api/v1/{tenant}/executions/resume/by-query | Resume executions filter by query parameters asynchronously
*ExecutionsApi* | [**searchExecutions**](docs/ExecutionsApi.md#searchExecutions) | **GET** /api/v1/{tenant}/executions/search | Search for executions
*ExecutionsApi* | [**searchExecutionsByFlowId**](docs/ExecutionsApi.md#searchExecutionsByFlowId) | **GET** /api/v1/{tenant}/executions | Search for executions for a flow
*ExecutionsApi* | [**setLabelsOnTerminatedExecution**](docs/ExecutionsApi.md#setLabelsOnTerminatedExecution) | **POST** /api/v1/{tenant}/executions/{executionId}/labels | Add or update labels of a terminated execution
*ExecutionsApi* | [**setLabelsOnTerminatedExecutionsByIds**](docs/ExecutionsApi.md#setLabelsOnTerminatedExecutionsByIds) | **POST** /api/v1/{tenant}/executions/labels/by-ids | Set labels on a list of executions asynchronously
*ExecutionsApi* | [**setLabelsOnTerminatedExecutionsByQuery**](docs/ExecutionsApi.md#setLabelsOnTerminatedExecutionsByQuery) | **POST** /api/v1/{tenant}/executions/labels/by-query | Set label on executions filter by query parameters asynchronously
*ExecutionsApi* | [**triggerExecutionByGetWebhook**](docs/ExecutionsApi.md#triggerExecutionByGetWebhook) | **GET** /api/v1/{tenant}/executions/webhook/{namespace}/{id}/{key} | Trigger a new execution by GET webhook trigger
*ExecutionsApi* | [**triggerExecutionByGetWebhookWithPath**](docs/ExecutionsApi.md#triggerExecutionByGetWebhookWithPath) | **GET** /api/v1/{tenant}/executions/webhook/{namespace}/{id}/{key}/{path} | Trigger a new execution by GET webhook trigger
*ExecutionsApi* | [**triggerExecutionByPostWebhookWithPath**](docs/ExecutionsApi.md#triggerExecutionByPostWebhookWithPath) | **POST** /api/v1/{tenant}/executions/webhook/{namespace}/{id}/{key}/{path} | Trigger a new execution by POST webhook trigger
*ExecutionsApi* | [**triggerExecutionByPutWebhookWithPath**](docs/ExecutionsApi.md#triggerExecutionByPutWebhookWithPath) | **PUT** /api/v1/{tenant}/executions/webhook/{namespace}/{id}/{key}/{path} | Trigger a new execution by PUT webhook trigger
*ExecutionsApi* | [**unqueueExecution**](docs/ExecutionsApi.md#unqueueExecution) | **POST** /api/v1/{tenant}/executions/{executionId}/unqueue | Unqueue an execution
*ExecutionsApi* | [**unqueueExecutionsByIds**](docs/ExecutionsApi.md#unqueueExecutionsByIds) | **POST** /api/v1/{tenant}/executions/unqueue/by-ids | Unqueue a list of executions asynchronously
*ExecutionsApi* | [**unqueueExecutionsByQuery**](docs/ExecutionsApi.md#unqueueExecutionsByQuery) | **POST** /api/v1/{tenant}/executions/unqueue/by-query | Unqueue executions filter by query parameters asynchronously
*ExecutionsApi* | [**updateExecutionStatus**](docs/ExecutionsApi.md#updateExecutionStatus) | **POST** /api/v1/{tenant}/executions/{executionId}/change-status | Change the state of an execution
*ExecutionsApi* | [**updateExecutionsStatusByIds**](docs/ExecutionsApi.md#updateExecutionsStatusByIds) | **POST** /api/v1/{tenant}/executions/change-status/by-ids | Change executions state by id asynchronously
*ExecutionsApi* | [**updateExecutionsStatusByQuery**](docs/ExecutionsApi.md#updateExecutionsStatusByQuery) | **POST** /api/v1/{tenant}/executions/change-status/by-query | Change executions state by query parameters asynchronously
*ExecutionsApi* | [**updateTaskRunState**](docs/ExecutionsApi.md#updateTaskRunState) | **POST** /api/v1/{tenant}/executions/{executionId}/state | Change state for a taskrun in an execution
*FilesApi* | [**createNamespaceDirectory**](docs/FilesApi.md#createNamespaceDirectory) | **POST** /api/v1/{tenant}/namespaces/{namespace}/files/directory | Create a directory
*FilesApi* | [**createNamespaceFile**](docs/FilesApi.md#createNamespaceFile) | **POST** /api/v1/{tenant}/namespaces/{namespace}/files | Create a file
*FilesApi* | [**deleteFileDirectory**](docs/FilesApi.md#deleteFileDirectory) | **DELETE** /api/v1/{tenant}/namespaces/{namespace}/files | Delete a file or directory
*FilesApi* | [**exportNamespaceFiles**](docs/FilesApi.md#exportNamespaceFiles) | **GET** /api/v1/{tenant}/namespaces/{namespace}/files/export | Export namespace files as a ZIP
*FilesApi* | [**fileContent**](docs/FilesApi.md#fileContent) | **GET** /api/v1/{tenant}/namespaces/{namespace}/files | Get namespace file content
*FilesApi* | [**fileMetadatas**](docs/FilesApi.md#fileMetadatas) | **GET** /api/v1/{tenant}/namespaces/{namespace}/files/stats | Get namespace file stats such as size, creation &amp; modification dates and type
*FilesApi* | [**fileRevisions**](docs/FilesApi.md#fileRevisions) | **GET** /api/v1/{tenant}/namespaces/{namespace}/files/revisions | Get namespace file revisions
*FilesApi* | [**listNamespaceDirectoryFiles**](docs/FilesApi.md#listNamespaceDirectoryFiles) | **GET** /api/v1/{tenant}/namespaces/{namespace}/files/directory | List directory content
*FilesApi* | [**moveFileDirectory**](docs/FilesApi.md#moveFileDirectory) | **PUT** /api/v1/{tenant}/namespaces/{namespace}/files | Move a file or directory
*FilesApi* | [**searchNamespaceFiles**](docs/FilesApi.md#searchNamespaceFiles) | **GET** /api/v1/{tenant}/namespaces/{namespace}/files/search | Find files which path contain the given string in their URI
*FlowsApi* | [**bulkUpdateFlows**](docs/FlowsApi.md#bulkUpdateFlows) | **POST** /api/v1/{tenant}/flows/bulk | Update from multiples yaml sources
*FlowsApi* | [**concurrencyLimit**](docs/FlowsApi.md#concurrencyLimit) | **GET** /api/v1/{tenant}/concurrency-limit/{namespace}/{flowId} | Get the concurrency limit of a flow
*FlowsApi* | [**createFlow**](docs/FlowsApi.md#createFlow) | **POST** /api/v1/{tenant}/flows | Create a flow from yaml source
*FlowsApi* | [**deleteFlow**](docs/FlowsApi.md#deleteFlow) | **DELETE** /api/v1/{tenant}/flows/{namespace}/{id} | Delete a flow
*FlowsApi* | [**deleteFlowsByIds**](docs/FlowsApi.md#deleteFlowsByIds) | **DELETE** /api/v1/{tenant}/flows/delete/by-ids | Delete flows by their IDs.
*FlowsApi* | [**deleteFlowsByQuery**](docs/FlowsApi.md#deleteFlowsByQuery) | **DELETE** /api/v1/{tenant}/flows/delete/by-query | Delete flows returned by the query parameters.
*FlowsApi* | [**deleteRevisions**](docs/FlowsApi.md#deleteRevisions) | **DELETE** /api/v1/{tenant}/flows/{namespace}/{id}/revisions | Delete revisions for a flow
*FlowsApi* | [**disableFlowsByIds**](docs/FlowsApi.md#disableFlowsByIds) | **POST** /api/v1/{tenant}/flows/disable/by-ids | Disable flows by their IDs.
*FlowsApi* | [**disableFlowsByQuery**](docs/FlowsApi.md#disableFlowsByQuery) | **POST** /api/v1/{tenant}/flows/disable/by-query | Disable flows returned by the query parameters.
*FlowsApi* | [**enableFlowsByIds**](docs/FlowsApi.md#enableFlowsByIds) | **POST** /api/v1/{tenant}/flows/enable/by-ids | Enable flows by their IDs.
*FlowsApi* | [**enableFlowsByQuery**](docs/FlowsApi.md#enableFlowsByQuery) | **POST** /api/v1/{tenant}/flows/enable/by-query | Enable flows returned by the query parameters.
*FlowsApi* | [**exportFlowsByIds**](docs/FlowsApi.md#exportFlowsByIds) | **POST** /api/v1/{tenant}/flows/export/by-ids | Export flows as a ZIP archive of yaml sources.
*FlowsApi* | [**exportFlowsByQuery**](docs/FlowsApi.md#exportFlowsByQuery) | **GET** /api/v1/{tenant}/flows/export/by-query | Export flows as a ZIP archive of yaml sources.
*FlowsApi* | [**expressions**](docs/FlowsApi.md#expressions) | **POST** /api/v1/{tenant}/flows/expressions | Get available Pebble expressions for a flow
*FlowsApi* | [**flow**](docs/FlowsApi.md#flow) | **GET** /api/v1/{tenant}/flows/{namespace}/{id} | Get a flow
*FlowsApi* | [**flowDependencies**](docs/FlowsApi.md#flowDependencies) | **GET** /api/v1/{tenant}/flows/{namespace}/{id}/dependencies | Get flow dependencies
*FlowsApi* | [**flowDependenciesFromNamespace**](docs/FlowsApi.md#flowDependenciesFromNamespace) | **GET** /api/v1/{tenant}/namespaces/{namespace}/dependencies | Retrieve flow dependencies
*FlowsApi* | [**generateFlowGraph**](docs/FlowsApi.md#generateFlowGraph) | **GET** /api/v1/{tenant}/flows/{namespace}/{id}/graph | Generate a graph for a flow
*FlowsApi* | [**generateFlowGraphFromSource**](docs/FlowsApi.md#generateFlowGraphFromSource) | **POST** /api/v1/{tenant}/flows/graph | Generate a graph for a flow source
*FlowsApi* | [**importFlows**](docs/FlowsApi.md#importFlows) | **POST** /api/v1/{tenant}/flows/import |     Import flows as a ZIP archive of yaml sources or a multi-objects YAML file.     When sending a Yaml that contains one or more flows, a list of index is returned.     When sending a ZIP archive, a list of files that couldn&#39;t be imported is returned. 
*FlowsApi* | [**listDeprecated**](docs/FlowsApi.md#listDeprecated) | **GET** /api/v1/{tenant}/flows/deprecated | List flows containing deprecated tasks
*FlowsApi* | [**listDistinctNamespaces**](docs/FlowsApi.md#listDistinctNamespaces) | **GET** /api/v1/{tenant}/flows/distinct-namespaces | List all distinct namespaces
*FlowsApi* | [**listFlowRevisions**](docs/FlowsApi.md#listFlowRevisions) | **GET** /api/v1/{tenant}/flows/{namespace}/{id}/revisions | Get revisions for a flow
*FlowsApi* | [**listFlowsByNamespace**](docs/FlowsApi.md#listFlowsByNamespace) | **GET** /api/v1/{tenant}/flows/{namespace} | Retrieve all flows from a given namespace
*FlowsApi* | [**searchConcurrencyLimits**](docs/FlowsApi.md#searchConcurrencyLimits) | **GET** /api/v1/{tenant}/concurrency-limit/search | Search for flow, namespace and tenant concurrency limits
*FlowsApi* | [**searchFlows**](docs/FlowsApi.md#searchFlows) | **GET** /api/v1/{tenant}/flows/search | Search for flows
*FlowsApi* | [**searchFlowsBySourceCode**](docs/FlowsApi.md#searchFlowsBySourceCode) | **GET** /api/v1/{tenant}/flows/source | Search for flows source code
*FlowsApi* | [**taskFromFlow**](docs/FlowsApi.md#taskFromFlow) | **GET** /api/v1/{tenant}/flows/{namespace}/{id}/tasks/{taskId} | Get a flow task
*FlowsApi* | [**updateConcurrencyLimit**](docs/FlowsApi.md#updateConcurrencyLimit) | **PUT** /api/v1/{tenant}/concurrency-limit | Update a flow, namespace or tenant concurrency limit
*FlowsApi* | [**updateFlow**](docs/FlowsApi.md#updateFlow) | **PUT** /api/v1/{tenant}/flows/{namespace}/{id} | Update a flow
*FlowsApi* | [**updateFlowsInNamespace**](docs/FlowsApi.md#updateFlowsInNamespace) | **POST** /api/v1/{tenant}/flows/{namespace} | Update a complete namespace from yaml source
*FlowsApi* | [**validateFlows**](docs/FlowsApi.md#validateFlows) | **POST** /api/v1/{tenant}/flows/validate | Validate a list of flows
*FlowsApi* | [**validateTask**](docs/FlowsApi.md#validateTask) | **POST** /api/v1/{tenant}/flows/validate/task | Validate a task
*FlowsApi* | [**validateTrigger**](docs/FlowsApi.md#validateTrigger) | **POST** /api/v1/{tenant}/flows/validate/trigger | Validate trigger
*GroupsApi* | [**addUserToGroup**](docs/GroupsApi.md#addUserToGroup) | **PUT** /api/v1/{tenant}/groups/{id}/members/{userId} | Add a user to a group
*GroupsApi* | [**autocompleteGroups**](docs/GroupsApi.md#autocompleteGroups) | **POST** /api/v1/{tenant}/groups/autocomplete | List groups for autocomplete
*GroupsApi* | [**createGroup**](docs/GroupsApi.md#createGroup) | **POST** /api/v1/{tenant}/groups | Create a group
*GroupsApi* | [**deleteGroup**](docs/GroupsApi.md#deleteGroup) | **DELETE** /api/v1/{tenant}/groups/{id} | Delete a group
*GroupsApi* | [**deleteUserFromGroup**](docs/GroupsApi.md#deleteUserFromGroup) | **DELETE** /api/v1/{tenant}/groups/{id}/members/{userId} | Remove a user from a group
*GroupsApi* | [**group**](docs/GroupsApi.md#group) | **GET** /api/v1/{tenant}/groups/{id} | Retrieve a group
*GroupsApi* | [**listGroupIds**](docs/GroupsApi.md#listGroupIds) | **POST** /api/v1/{tenant}/groups/ids | List groups by ids
*GroupsApi* | [**searchGroupMembers**](docs/GroupsApi.md#searchGroupMembers) | **GET** /api/v1/{tenant}/groups/{id}/members | Search for users in a group
*GroupsApi* | [**searchGroups**](docs/GroupsApi.md#searchGroups) | **GET** /api/v1/{tenant}/groups/search | Search for groups
*GroupsApi* | [**setUserMembershipForGroup**](docs/GroupsApi.md#setUserMembershipForGroup) | **PUT** /api/v1/{tenant}/groups/{id}/members/membership/{userId} | Update a user&#39;s membership type in a group
*GroupsApi* | [**updateGroup**](docs/GroupsApi.md#updateGroup) | **PUT** /api/v1/{tenant}/groups/{id} | Update a group
*KvApi* | [**deleteKeyValue**](docs/KvApi.md#deleteKeyValue) | **DELETE** /api/v1/{tenant}/namespaces/{namespace}/kv/{key} | Delete a key-value pair
*KvApi* | [**deleteKeyValues**](docs/KvApi.md#deleteKeyValues) | **DELETE** /api/v1/{tenant}/namespaces/{namespace}/kv | Bulk-delete multiple key/value pairs from the given namespace.
*KvApi* | [**keyValue**](docs/KvApi.md#keyValue) | **GET** /api/v1/{tenant}/namespaces/{namespace}/kv/{key} | Get value for a key
*KvApi* | [**listAllKeys**](docs/KvApi.md#listAllKeys) | **GET** /api/v1/{tenant}/kv | List all keys
*KvApi* | [**listKeysWithInheritance**](docs/KvApi.md#listKeysWithInheritance) | **GET** /api/v1/{tenant}/namespaces/{namespace}/kv/inheritance | List all keys for inherited namespaces
*KvApi* | [**setKeyValue**](docs/KvApi.md#setKeyValue) | **PUT** /api/v1/{tenant}/namespaces/{namespace}/kv/{key} | Puts a key-value pair in store
*LogsApi* | [**deleteLogsFromExecution**](docs/LogsApi.md#deleteLogsFromExecution) | **DELETE** /api/v1/{tenant}/logs/{executionId} | Delete logs for a specific execution, taskrun or task
*LogsApi* | [**deleteLogsFromFlow**](docs/LogsApi.md#deleteLogsFromFlow) | **DELETE** /api/v1/{tenant}/logs/{namespace}/{flowId} | Delete logs for a specific execution, taskrun or task
*LogsApi* | [**downloadLogsFromExecution**](docs/LogsApi.md#downloadLogsFromExecution) | **GET** /api/v1/{tenant}/logs/{executionId}/download | Download logs for a specific execution, taskrun or task
*LogsApi* | [**followLogsFromExecution**](docs/LogsApi.md#followLogsFromExecution) | **GET** /api/v1/{tenant}/logs/{executionId}/follow | Follow logs for a specific execution
*LogsApi* | [**listLogsFromExecution**](docs/LogsApi.md#listLogsFromExecution) | **GET** /api/v1/{tenant}/logs/{executionId} | Get logs for a specific execution, taskrun or task
*LogsApi* | [**searchLogs**](docs/LogsApi.md#searchLogs) | **GET** /api/v1/{tenant}/logs/search | Search for logs
*NamespacesApi* | [**autocompleteNamespaces**](docs/NamespacesApi.md#autocompleteNamespaces) | **POST** /api/v1/{tenant}/namespaces/autocomplete | List namespaces for autocomplete
*NamespacesApi* | [**createNamespace**](docs/NamespacesApi.md#createNamespace) | **POST** /api/v1/{tenant}/namespaces | Create a namespace
*NamespacesApi* | [**deleteNamespace**](docs/NamespacesApi.md#deleteNamespace) | **DELETE** /api/v1/{tenant}/namespaces/{id} | Delete a namespace
*NamespacesApi* | [**deleteSecret**](docs/NamespacesApi.md#deleteSecret) | **DELETE** /api/v1/{tenant}/namespaces/{namespace}/secrets/{key} | Delete a secret for a namespace
*NamespacesApi* | [**inheritedSecrets**](docs/NamespacesApi.md#inheritedSecrets) | **GET** /api/v1/{tenant}/namespaces/{namespace}/inherited-secrets | List inherited secrets
*NamespacesApi* | [**inheritedVariables**](docs/NamespacesApi.md#inheritedVariables) | **GET** /api/v1/{tenant}/namespaces/{id}/inherited-variables | List inherited variables
*NamespacesApi* | [**namespace**](docs/NamespacesApi.md#namespace) | **GET** /api/v1/{tenant}/namespaces/{id} | Get a namespace
*NamespacesApi* | [**patchSecret**](docs/NamespacesApi.md#patchSecret) | **PATCH** /api/v1/{tenant}/namespaces/{namespace}/secrets/{key} | Patch a secret metadata for a namespace
*NamespacesApi* | [**putSecrets**](docs/NamespacesApi.md#putSecrets) | **PUT** /api/v1/{tenant}/namespaces/{namespace}/secrets | Update secrets for a namespace
*NamespacesApi* | [**searchNamespaces**](docs/NamespacesApi.md#searchNamespaces) | **GET** /api/v1/{tenant}/namespaces/search | Search for namespaces
*NamespacesApi* | [**updateNamespace**](docs/NamespacesApi.md#updateNamespace) | **PUT** /api/v1/{tenant}/namespaces/{id} | Update a namespace
*RolesApi* | [**autocompleteRoles**](docs/RolesApi.md#autocompleteRoles) | **POST** /api/v1/{tenant}/roles/autocomplete | List roles for autocomplete
*RolesApi* | [**createRole**](docs/RolesApi.md#createRole) | **POST** /api/v1/{tenant}/roles | Create a role
*RolesApi* | [**deleteRole**](docs/RolesApi.md#deleteRole) | **DELETE** /api/v1/{tenant}/roles/{id} | Delete a role
*RolesApi* | [**listRolesFromGivenIds**](docs/RolesApi.md#listRolesFromGivenIds) | **POST** /api/v1/{tenant}/roles/ids | List roles by ids
*RolesApi* | [**role**](docs/RolesApi.md#role) | **GET** /api/v1/{tenant}/roles/{id} | Retrieve a role
*RolesApi* | [**searchRoles**](docs/RolesApi.md#searchRoles) | **GET** /api/v1/{tenant}/roles/search | Search for roles
*RolesApi* | [**updateRole**](docs/RolesApi.md#updateRole) | **PUT** /api/v1/{tenant}/roles/{id} | Update a role
*ServiceAccountApi* | [**createApiTokensForServiceAccount**](docs/ServiceAccountApi.md#createApiTokensForServiceAccount) | **POST** /api/v1/service-accounts/{id}/api-tokens | Create new API Token for a specific service account
*ServiceAccountApi* | [**createApiTokensForServiceAccountWithTenant**](docs/ServiceAccountApi.md#createApiTokensForServiceAccountWithTenant) | **POST** /api/v1/{tenant}/service-accounts/{id}/api-tokens | Create new API Token for a specific service account
*ServiceAccountApi* | [**createServiceAccount**](docs/ServiceAccountApi.md#createServiceAccount) | **POST** /api/v1/service-accounts | Create a service account
*ServiceAccountApi* | [**createServiceAccountForTenant**](docs/ServiceAccountApi.md#createServiceAccountForTenant) | **POST** /api/v1/{tenant}/service-accounts | Create a service account for the given tenant
*ServiceAccountApi* | [**deleteApiTokenForServiceAccount**](docs/ServiceAccountApi.md#deleteApiTokenForServiceAccount) | **DELETE** /api/v1/service-accounts/{id}/api-tokens/{tokenId} | Delete an API Token for specific service account and token id
*ServiceAccountApi* | [**deleteApiTokenForServiceAccountWithTenant**](docs/ServiceAccountApi.md#deleteApiTokenForServiceAccountWithTenant) | **DELETE** /api/v1/{tenant}/service-accounts/{id}/api-tokens/{tokenId} | Delete an API Token for specific service account and token id
*ServiceAccountApi* | [**deleteServiceAccount**](docs/ServiceAccountApi.md#deleteServiceAccount) | **DELETE** /api/v1/service-accounts/{id} | Delete a service account
*ServiceAccountApi* | [**deleteServiceAccountForTenant**](docs/ServiceAccountApi.md#deleteServiceAccountForTenant) | **DELETE** /api/v1/{tenant}/service-accounts/{id} | Delete a service account
*ServiceAccountApi* | [**listApiTokensForServiceAccount**](docs/ServiceAccountApi.md#listApiTokensForServiceAccount) | **GET** /api/v1/service-accounts/{id}/api-tokens | List API tokens for a specific service account
*ServiceAccountApi* | [**listApiTokensForServiceAccountWithTenant**](docs/ServiceAccountApi.md#listApiTokensForServiceAccountWithTenant) | **GET** /api/v1/{tenant}/service-accounts/{id}/api-tokens | List API tokens for a specific service account
*ServiceAccountApi* | [**listServiceAccounts**](docs/ServiceAccountApi.md#listServiceAccounts) | **GET** /api/v1/service-accounts | List service accounts. Superadmin-only. 
*ServiceAccountApi* | [**patchServiceAccountDetails**](docs/ServiceAccountApi.md#patchServiceAccountDetails) | **PATCH** /api/v1/service-accounts/{id} | Update service account details
*ServiceAccountApi* | [**patchServiceAccountSuperAdmin**](docs/ServiceAccountApi.md#patchServiceAccountSuperAdmin) | **PATCH** /api/v1/service-accounts/{id}/superadmin | Update service account superadmin privileges
*ServiceAccountApi* | [**serviceAccount**](docs/ServiceAccountApi.md#serviceAccount) | **GET** /api/v1/service-accounts/{id} | Get a service account
*ServiceAccountApi* | [**serviceAccountForTenant**](docs/ServiceAccountApi.md#serviceAccountForTenant) | **GET** /api/v1/{tenant}/service-accounts/{id} | Retrieve a service account
*ServiceAccountApi* | [**updateServiceAccount**](docs/ServiceAccountApi.md#updateServiceAccount) | **PUT** /api/v1/{tenant}/service-accounts/{id} | Update a user service account
*TestSuitesApi* | [**createTestSuite**](docs/TestSuitesApi.md#createTestSuite) | **POST** /api/v1/{tenant}/tests | Create a test from YAML source
*TestSuitesApi* | [**deleteTestSuite**](docs/TestSuitesApi.md#deleteTestSuite) | **DELETE** /api/v1/{tenant}/tests/{namespace}/{id} | Delete a test
*TestSuitesApi* | [**deleteTestSuitesByIds**](docs/TestSuitesApi.md#deleteTestSuitesByIds) | **DELETE** /api/v1/{tenant}/tests/by-ids | Delete multiple tests by id
*TestSuitesApi* | [**disableTestSuitesByIds**](docs/TestSuitesApi.md#disableTestSuitesByIds) | **POST** /api/v1/{tenant}/tests/disable/by-ids | Disable multiple tests by id
*TestSuitesApi* | [**enableTestSuitesByIds**](docs/TestSuitesApi.md#enableTestSuitesByIds) | **POST** /api/v1/{tenant}/tests/enable/by-ids | Enable multiple tests by id
*TestSuitesApi* | [**runTestSuite**](docs/TestSuitesApi.md#runTestSuite) | **POST** /api/v1/{tenant}/tests/{namespace}/{id}/run | Run a full test
*TestSuitesApi* | [**runTestSuitesByQuery**](docs/TestSuitesApi.md#runTestSuitesByQuery) | **POST** /api/v1/{tenant}/tests/run | Run multiple TestSuites by query
*TestSuitesApi* | [**searchTestSuites**](docs/TestSuitesApi.md#searchTestSuites) | **GET** /api/v1/{tenant}/tests/search | Search for tests
*TestSuitesApi* | [**searchTestSuitesResults**](docs/TestSuitesApi.md#searchTestSuitesResults) | **GET** /api/v1/{tenant}/tests/results/search | Search for tests results
*TestSuitesApi* | [**testResult**](docs/TestSuitesApi.md#testResult) | **GET** /api/v1/{tenant}/tests/results/{id} | Get a test result
*TestSuitesApi* | [**testSuite**](docs/TestSuitesApi.md#testSuite) | **GET** /api/v1/{tenant}/tests/{namespace}/{id} | Retrieve a test
*TestSuitesApi* | [**testsLastResult**](docs/TestSuitesApi.md#testsLastResult) | **POST** /api/v1/{tenant}/tests/results/search/last | Get tests last result
*TestSuitesApi* | [**updateTestSuite**](docs/TestSuitesApi.md#updateTestSuite) | **PUT** /api/v1/{tenant}/tests/{namespace}/{id} | Update a test from YAML source
*TestSuitesApi* | [**validateTestSuite**](docs/TestSuitesApi.md#validateTestSuite) | **POST** /api/v1/{tenant}/tests/validate | Validate a test
*TriggersApi* | [**createBackfill**](docs/TriggersApi.md#createBackfill) | **PUT** /api/v1/{tenant}/triggers/backfill/create | Create a backfill
*TriggersApi* | [**deleteBackfill**](docs/TriggersApi.md#deleteBackfill) | **POST** /api/v1/{tenant}/triggers/backfill/delete | Delete a backfill
*TriggersApi* | [**deleteBackfillByIds**](docs/TriggersApi.md#deleteBackfillByIds) | **POST** /api/v1/{tenant}/triggers/backfill/delete/by-triggers | Delete backfill for given triggers asynchronously
*TriggersApi* | [**deleteBackfillByQuery**](docs/TriggersApi.md#deleteBackfillByQuery) | **POST** /api/v1/{tenant}/triggers/backfill/delete/by-query | Delete backfill for triggers matching query asynchronously
*TriggersApi* | [**deleteTrigger**](docs/TriggersApi.md#deleteTrigger) | **DELETE** /api/v1/{tenant}/triggers/{namespace}/{flowId}/{triggerId} | Delete orphan trigger state
*TriggersApi* | [**deleteTriggersByIds**](docs/TriggersApi.md#deleteTriggersByIds) | **DELETE** /api/v1/{tenant}/triggers/delete/by-triggers | Delete orphan trigger state for the given triggers
*TriggersApi* | [**deleteTriggersByQuery**](docs/TriggersApi.md#deleteTriggersByQuery) | **DELETE** /api/v1/{tenant}/triggers/delete/by-query | Delete orphan trigger state matching the query
*TriggersApi* | [**disableTriggerById**](docs/TriggersApi.md#disableTriggerById) | **PUT** /api/v1/{tenant}/triggers/set-disabled | Disable/enable a trigger
*TriggersApi* | [**disabledTriggersByIds**](docs/TriggersApi.md#disabledTriggersByIds) | **POST** /api/v1/{tenant}/triggers/set-disabled/by-triggers | Disable/enable given triggers asynchronously
*TriggersApi* | [**disabledTriggersByQuery**](docs/TriggersApi.md#disabledTriggersByQuery) | **POST** /api/v1/{tenant}/triggers/set-disabled/by-query | Disable/enable triggers by query parameters asynchronously
*TriggersApi* | [**exportTriggers**](docs/TriggersApi.md#exportTriggers) | **GET** /api/v1/{tenant}/triggers/export/by-query/csv | Export all triggers as a streamed CSV file
*TriggersApi* | [**pauseBackfill**](docs/TriggersApi.md#pauseBackfill) | **PUT** /api/v1/{tenant}/triggers/backfill/pause | Pause a backfill
*TriggersApi* | [**pauseBackfillByIds**](docs/TriggersApi.md#pauseBackfillByIds) | **POST** /api/v1/{tenant}/triggers/backfill/pause/by-triggers | Pause backfill for given triggers asynchronously
*TriggersApi* | [**pauseBackfillByQuery**](docs/TriggersApi.md#pauseBackfillByQuery) | **POST** /api/v1/{tenant}/triggers/backfill/pause/by-query | Pause backfill for triggers matching query asynchronously
*TriggersApi* | [**restartTrigger**](docs/TriggersApi.md#restartTrigger) | **POST** /api/v1/{tenant}/triggers/{namespace}/{flowId}/{triggerId}/restart | Restart a trigger
*TriggersApi* | [**searchTriggers**](docs/TriggersApi.md#searchTriggers) | **GET** /api/v1/{tenant}/triggers/search | Search for triggers
*TriggersApi* | [**searchTriggersForFlow**](docs/TriggersApi.md#searchTriggersForFlow) | **GET** /api/v1/{tenant}/triggers/{namespace}/{flowId} | Get all triggers for a flow
*TriggersApi* | [**unlockTrigger**](docs/TriggersApi.md#unlockTrigger) | **POST** /api/v1/{tenant}/triggers/{namespace}/{flowId}/{triggerId}/unlock | Unlock a trigger
*TriggersApi* | [**unlockTriggersByIds**](docs/TriggersApi.md#unlockTriggersByIds) | **POST** /api/v1/{tenant}/triggers/unlock/by-triggers | Unlock given triggers asynchronously
*TriggersApi* | [**unlockTriggersByQuery**](docs/TriggersApi.md#unlockTriggersByQuery) | **POST** /api/v1/{tenant}/triggers/unlock/by-query | Unlock triggers by query parameters asynchronously
*TriggersApi* | [**unpauseBackfill**](docs/TriggersApi.md#unpauseBackfill) | **PUT** /api/v1/{tenant}/triggers/backfill/unpause | Unpause a backfill
*TriggersApi* | [**unpauseBackfillByIds**](docs/TriggersApi.md#unpauseBackfillByIds) | **POST** /api/v1/{tenant}/triggers/backfill/unpause/by-triggers | Unpause backfill for given triggers asynchronously
*TriggersApi* | [**unpauseBackfillByQuery**](docs/TriggersApi.md#unpauseBackfillByQuery) | **POST** /api/v1/{tenant}/triggers/backfill/unpause/by-query | Unpause backfill for triggers matching query asynchronously
*UsersApi* | [**autocompleteUsers**](docs/UsersApi.md#autocompleteUsers) | **POST** /api/v1/{tenant}/tenant-access/autocomplete | List users for autocomplete
*UsersApi* | [**createApiTokensForUser**](docs/UsersApi.md#createApiTokensForUser) | **POST** /api/v1/users/{id}/api-tokens | Create new API Token for a specific user
*UsersApi* | [**createUser**](docs/UsersApi.md#createUser) | **POST** /api/v1/users | Create a new user account
*UsersApi* | [**deleteApiTokenForUser**](docs/UsersApi.md#deleteApiTokenForUser) | **DELETE** /api/v1/users/{id}/api-tokens/{tokenId} | Delete an API Token for specific user and token id
*UsersApi* | [**deleteRefreshToken**](docs/UsersApi.md#deleteRefreshToken) | **DELETE** /api/v1/users/{id}/refresh-token | Delete a user refresh token
*UsersApi* | [**deleteUser**](docs/UsersApi.md#deleteUser) | **DELETE** /api/v1/users/{id} | Delete a user
*UsersApi* | [**deleteUserAuthMethod**](docs/UsersApi.md#deleteUserAuthMethod) | **DELETE** /api/v1/users/{id}/auths/{auth} | Update user password
*UsersApi* | [**impersonate**](docs/UsersApi.md#impersonate) | **POST** /api/v1/users/{id}/impersonate | Impersonate a user
*UsersApi* | [**listApiTokensForUser**](docs/UsersApi.md#listApiTokensForUser) | **GET** /api/v1/users/{id}/api-tokens | List API tokens for a specific user
*UsersApi* | [**listUsers**](docs/UsersApi.md#listUsers) | **GET** /api/v1/users | Retrieve users
*UsersApi* | [**patchUser**](docs/UsersApi.md#patchUser) | **PATCH** /api/v1/users/{id} | Update user details
*UsersApi* | [**patchUserDemo**](docs/UsersApi.md#patchUserDemo) | **PATCH** /api/v1/users/{id}/restricted | Update user demo
*UsersApi* | [**patchUserPassword**](docs/UsersApi.md#patchUserPassword) | **PATCH** /api/v1/users/{id}/password | Update user password
*UsersApi* | [**patchUserSuperAdmin**](docs/UsersApi.md#patchUserSuperAdmin) | **PATCH** /api/v1/users/{id}/superadmin | Update user superadmin privileges
*UsersApi* | [**updateCurrentUserPassword**](docs/UsersApi.md#updateCurrentUserPassword) | **PUT** /api/v1/me/password | Update authenticated user password
*UsersApi* | [**updateUser**](docs/UsersApi.md#updateUser) | **PUT** /api/v1/users/{id} | Update a user account
*UsersApi* | [**updateUserGroups**](docs/UsersApi.md#updateUserGroups) | **PUT** /api/v1/{tenant}/users/{id}/groups | Update the list of groups a user belongs to for the given tenant
*UsersApi* | [**user**](docs/UsersApi.md#user) | **GET** /api/v1/users/{id} | Get a user


## Documentation for Models

 - [AbstractFlow](docs/AbstractFlow.md)
 - [AbstractGraph](docs/AbstractGraph.md)
 - [AbstractGraphBranchType](docs/AbstractGraphBranchType.md)
 - [AbstractTrigger](docs/AbstractTrigger.md)
 - [AbstractTriggerForExecution](docs/AbstractTriggerForExecution.md)
 - [AbstractUser](docs/AbstractUser.md)
 - [AbstractUserTenantIdentityProvider](docs/AbstractUserTenantIdentityProvider.md)
 - [Action](docs/Action.md)
 - [AiControllerAiProviderResponse](docs/AiControllerAiProviderResponse.md)
 - [AiControllerDashboardGenerationPrompt](docs/AiControllerDashboardGenerationPrompt.md)
 - [AiControllerFlowGenerationPrompt](docs/AiControllerFlowGenerationPrompt.md)
 - [ApiAsyncOperationResponse](docs/ApiAsyncOperationResponse.md)
 - [ApiAuth](docs/ApiAuth.md)
 - [ApiAutocomplete](docs/ApiAutocomplete.md)
 - [ApiExecution](docs/ApiExecution.md)
 - [ApiGroupSummary](docs/ApiGroupSummary.md)
 - [ApiIds](docs/ApiIds.md)
 - [ApiLightExecution](docs/ApiLightExecution.md)
 - [ApiPatchSuperAdminRequest](docs/ApiPatchSuperAdminRequest.md)
 - [ApiRoleSummary](docs/ApiRoleSummary.md)
 - [ApiSecretListResponseApiSecretMeta](docs/ApiSecretListResponseApiSecretMeta.md)
 - [ApiSecretMeta](docs/ApiSecretMeta.md)
 - [ApiSecretMetaEE](docs/ApiSecretMetaEE.md)
 - [ApiSecretTag](docs/ApiSecretTag.md)
 - [ApiSecretValue](docs/ApiSecretValue.md)
 - [ApiTaskRun](docs/ApiTaskRun.md)
 - [ApiTenant](docs/ApiTenant.md)
 - [ApiTenantSummary](docs/ApiTenantSummary.md)
 - [ApiToken](docs/ApiToken.md)
 - [ApiTokenList](docs/ApiTokenList.md)
 - [ApiTriggerAndState](docs/ApiTriggerAndState.md)
 - [ApiTriggerState](docs/ApiTriggerState.md)
 - [ApiUser](docs/ApiUser.md)
 - [AppGenerationPrompt](docs/AppGenerationPrompt.md)
 - [AppResponse](docs/AppResponse.md)
 - [AppResponseUILayout](docs/AppResponseUILayout.md)
 - [AppsControllerApiApp](docs/AppsControllerApiApp.md)
 - [AppsControllerApiAppCatalogItem](docs/AppsControllerApiAppCatalogItem.md)
 - [AppsControllerApiAppSource](docs/AppsControllerApiAppSource.md)
 - [AppsControllerApiAppTags](docs/AppsControllerApiAppTags.md)
 - [AppsControllerApiBulkImportResponse](docs/AppsControllerApiBulkImportResponse.md)
 - [AppsControllerApiBulkImportResponseError](docs/AppsControllerApiBulkImportResponseError.md)
 - [AppsControllerApiBulkOperationRequest](docs/AppsControllerApiBulkOperationRequest.md)
 - [Assertion](docs/Assertion.md)
 - [AssertionResult](docs/AssertionResult.md)
 - [AssertionRunError](docs/AssertionRunError.md)
 - [Asset](docs/Asset.md)
 - [AssetIdentifier](docs/AssetIdentifier.md)
 - [AssetRelationGraph](docs/AssetRelationGraph.md)
 - [AssetRelationGraphEdge](docs/AssetRelationGraphEdge.md)
 - [AssetRelationGraphNode](docs/AssetRelationGraphNode.md)
 - [AssetRelationRef](docs/AssetRelationRef.md)
 - [AssetWriteSummary](docs/AssetWriteSummary.md)
 - [AssetsControllerApiAsset](docs/AssetsControllerApiAsset.md)
 - [AssetsControllerApiAssetUsage](docs/AssetsControllerApiAssetUsage.md)
 - [AssetsControllerApiParentRequest](docs/AssetsControllerApiParentRequest.md)
 - [AssetsControllerApiRelation](docs/AssetsControllerApiRelation.md)
 - [AssetsControllerApiRelationGroup](docs/AssetsControllerApiRelationGroup.md)
 - [AssetsControllerApiRelationItem](docs/AssetsControllerApiRelationItem.md)
 - [AssetsControllerApiRelationNode](docs/AssetsControllerApiRelationNode.md)
 - [AssetsControllerApiRelationPage](docs/AssetsControllerApiRelationPage.md)
 - [AssetsControllerApiRelationRequest](docs/AssetsControllerApiRelationRequest.md)
 - [AssetsControllerApiRelationSummary](docs/AssetsControllerApiRelationSummary.md)
 - [AssetsDeclaration](docs/AssetsDeclaration.md)
 - [AssetsInOut](docs/AssetsInOut.md)
 - [AttributeReference](docs/AttributeReference.md)
 - [AuditLog](docs/AuditLog.md)
 - [AuditLogControllerApiAuditLogItem](docs/AuditLogControllerApiAuditLogItem.md)
 - [AuditLogControllerAuditLogDiff](docs/AuditLogControllerAuditLogDiff.md)
 - [AuditLogControllerAuditLogOption](docs/AuditLogControllerAuditLogOption.md)
 - [AuditLogControllerFindRequest](docs/AuditLogControllerFindRequest.md)
 - [AuditLogDetail](docs/AuditLogDetail.md)
 - [AuthControllerAuth](docs/AuthControllerAuth.md)
 - [AuthControllerInvitationUserRequest](docs/AuthControllerInvitationUserRequest.md)
 - [AuthControllerResetPasswordRequest](docs/AuthControllerResetPasswordRequest.md)
 - [Backfill](docs/Backfill.md)
 - [Banner](docs/Banner.md)
 - [BannerType](docs/BannerType.md)
 - [BaseAuditLog](docs/BaseAuditLog.md)
 - [BaseResourcePatchRequest](docs/BaseResourcePatchRequest.md)
 - [BaseResourceScimResource](docs/BaseResourceScimResource.md)
 - [BaseResourceSearchRequest](docs/BaseResourceSearchRequest.md)
 - [Binding](docs/Binding.md)
 - [BindingType](docs/BindingType.md)
 - [Blueprint](docs/Blueprint.md)
 - [BlueprintControllerApiBlueprintItem](docs/BlueprintControllerApiBlueprintItem.md)
 - [BlueprintControllerApiBlueprintItemWithSource](docs/BlueprintControllerApiBlueprintItemWithSource.md)
 - [BlueprintControllerApiBlueprintTagItem](docs/BlueprintControllerApiBlueprintTagItem.md)
 - [BlueprintControllerApiFlowBlueprint](docs/BlueprintControllerApiFlowBlueprint.md)
 - [BlueprintControllerFlowBlueprintCreateOrUpdate](docs/BlueprintControllerFlowBlueprintCreateOrUpdate.md)
 - [BlueprintControllerKind](docs/BlueprintControllerKind.md)
 - [BlueprintControllerUseBlueprintTemplateRequest](docs/BlueprintControllerUseBlueprintTemplateRequest.md)
 - [BlueprintControllerUseBlueprintTemplateResponse](docs/BlueprintControllerUseBlueprintTemplateResponse.md)
 - [BlueprintTemplate](docs/BlueprintTemplate.md)
 - [BlueprintWithFlowEntity](docs/BlueprintWithFlowEntity.md)
 - [Breakpoint](docs/Breakpoint.md)
 - [BulkErrorResponse](docs/BulkErrorResponse.md)
 - [BulkImportAppsRequest](docs/BulkImportAppsRequest.md)
 - [BulkResponse](docs/BulkResponse.md)
 - [Cache](docs/Cache.md)
 - [ChartChartOption](docs/ChartChartOption.md)
 - [ChartFiltersOverrides](docs/ChartFiltersOverrides.md)
 - [Check](docs/Check.md)
 - [CheckBehavior](docs/CheckBehavior.md)
 - [CheckStyle](docs/CheckStyle.md)
 - [Concurrency](docs/Concurrency.md)
 - [ConcurrencyBehavior](docs/ConcurrencyBehavior.md)
 - [ConcurrencyLimit](docs/ConcurrencyLimit.md)
 - [CreateApiTokenRequest](docs/CreateApiTokenRequest.md)
 - [CreateApiTokenResponse](docs/CreateApiTokenResponse.md)
 - [CreateNamespaceFileRequest](docs/CreateNamespaceFileRequest.md)
 - [CreateSecurityIntegrationRequest](docs/CreateSecurityIntegrationRequest.md)
 - [CrudEventType](docs/CrudEventType.md)
 - [DailyExecutionStatistics](docs/DailyExecutionStatistics.md)
 - [DailyExecutionStatisticsDuration](docs/DailyExecutionStatisticsDuration.md)
 - [DailyExecutionStatisticsExecutionCounts](docs/DailyExecutionStatisticsExecutionCounts.md)
 - [DashboardControllerDashboardResponse](docs/DashboardControllerDashboardResponse.md)
 - [DashboardControllerPreviewRequest](docs/DashboardControllerPreviewRequest.md)
 - [DashboardGenerationPrompt](docs/DashboardGenerationPrompt.md)
 - [DashboardSettings](docs/DashboardSettings.md)
 - [DeleteTriggersByQueryRequest](docs/DeleteTriggersByQueryRequest.md)
 - [DependsOn](docs/DependsOn.md)
 - [DocumentationWithSchema](docs/DocumentationWithSchema.md)
 - [EditionProviderEdition](docs/EditionProviderEdition.md)
 - [Email](docs/Email.md)
 - [EvaluationType](docs/EvaluationType.md)
 - [EventAppResponse](docs/EventAppResponse.md)
 - [EventExecution](docs/EventExecution.md)
 - [EventExecutionStatusEvent](docs/EventExecutionStatusEvent.md)
 - [ExecutableTaskSubflowId](docs/ExecutableTaskSubflowId.md)
 - [Execution](docs/Execution.md)
 - [ExecutionControllerEvalResult](docs/ExecutionControllerEvalResult.md)
 - [ExecutionControllerExecutionResponse](docs/ExecutionControllerExecutionResponse.md)
 - [ExecutionControllerLastExecutionResponse](docs/ExecutionControllerLastExecutionResponse.md)
 - [ExecutionControllerSetLabelsByIdsRequest](docs/ExecutionControllerSetLabelsByIdsRequest.md)
 - [ExecutionControllerStateRequest](docs/ExecutionControllerStateRequest.md)
 - [ExecutionKind](docs/ExecutionKind.md)
 - [ExecutionMetadata](docs/ExecutionMetadata.md)
 - [ExecutionRepositoryInterfaceFlowFilter](docs/ExecutionRepositoryInterfaceFlowFilter.md)
 - [ExecutionStatusEvent](docs/ExecutionStatusEvent.md)
 - [ExecutionTrigger](docs/ExecutionTrigger.md)
 - [ExecutionUsage](docs/ExecutionUsage.md)
 - [ExpressionContext](docs/ExpressionContext.md)
 - [ExpressionContextCategories](docs/ExpressionContextCategories.md)
 - [FileAttributes](docs/FileAttributes.md)
 - [FileAttributesFileType](docs/FileAttributesFileType.md)
 - [FileMetas](docs/FileMetas.md)
 - [Filter](docs/Filter.md)
 - [Fixtures](docs/Fixtures.md)
 - [Flow](docs/Flow.md)
 - [FlowControllerFlowWithDeprecatedTasks](docs/FlowControllerFlowWithDeprecatedTasks.md)
 - [FlowControllerTaskValidationType](docs/FlowControllerTaskValidationType.md)
 - [FlowForExecution](docs/FlowForExecution.md)
 - [FlowGenerationPrompt](docs/FlowGenerationPrompt.md)
 - [FlowGraph](docs/FlowGraph.md)
 - [FlowGraphCluster](docs/FlowGraphCluster.md)
 - [FlowGraphEdge](docs/FlowGraphEdge.md)
 - [FlowId](docs/FlowId.md)
 - [FlowInterface](docs/FlowInterface.md)
 - [FlowNode](docs/FlowNode.md)
 - [FlowRelation](docs/FlowRelation.md)
 - [FlowServiceTaskDeprecation](docs/FlowServiceTaskDeprecation.md)
 - [FlowTopologyGraph](docs/FlowTopologyGraph.md)
 - [FlowTopologyGraphEdge](docs/FlowTopologyGraphEdge.md)
 - [FlowUsage](docs/FlowUsage.md)
 - [FlowWithSource](docs/FlowWithSource.md)
 - [FollowLogEvent](docs/FollowLogEvent.md)
 - [ForwardSupportTicketRequest](docs/ForwardSupportTicketRequest.md)
 - [GroupIdentifier](docs/GroupIdentifier.md)
 - [GroupIdentifierMembership](docs/GroupIdentifierMembership.md)
 - [GroupUsage](docs/GroupUsage.md)
 - [IAMBindingControllerApiBindingDetail](docs/IAMBindingControllerApiBindingDetail.md)
 - [IAMBindingControllerApiBindingGroup](docs/IAMBindingControllerApiBindingGroup.md)
 - [IAMBindingControllerApiBindingUser](docs/IAMBindingControllerApiBindingUser.md)
 - [IAMBindingControllerApiCreateBindingRequest](docs/IAMBindingControllerApiCreateBindingRequest.md)
 - [IAMBindingControllerApiRole](docs/IAMBindingControllerApiRole.md)
 - [IAMGroupControllerApiCreateGroupRequest](docs/IAMGroupControllerApiCreateGroupRequest.md)
 - [IAMGroupControllerApiGroupDetail](docs/IAMGroupControllerApiGroupDetail.md)
 - [IAMGroupControllerApiGroupMember](docs/IAMGroupControllerApiGroupMember.md)
 - [IAMGroupControllerApiGroupMembership](docs/IAMGroupControllerApiGroupMembership.md)
 - [IAMGroupControllerApiUpdateGroupRequest](docs/IAMGroupControllerApiUpdateGroupRequest.md)
 - [IAMInvitationControllerApiInvitationCreateRequest](docs/IAMInvitationControllerApiInvitationCreateRequest.md)
 - [IAMInvitationControllerApiInvitationDetail](docs/IAMInvitationControllerApiInvitationDetail.md)
 - [IAMInvitationControllerApiInvitationRole](docs/IAMInvitationControllerApiInvitationRole.md)
 - [IAMRoleControllerApiRoleCreateOrUpdateRequest](docs/IAMRoleControllerApiRoleCreateOrUpdateRequest.md)
 - [IAMRoleControllerApiRoleCreateOrUpdateRequestPermissions](docs/IAMRoleControllerApiRoleCreateOrUpdateRequestPermissions.md)
 - [IAMRoleControllerApiRoleDetail](docs/IAMRoleControllerApiRoleDetail.md)
 - [IAMServiceAccountControllerApiCreateServiceAccountRequest](docs/IAMServiceAccountControllerApiCreateServiceAccountRequest.md)
 - [IAMServiceAccountControllerApiGroup](docs/IAMServiceAccountControllerApiGroup.md)
 - [IAMServiceAccountControllerApiPatchServiceAccountRequest](docs/IAMServiceAccountControllerApiPatchServiceAccountRequest.md)
 - [IAMServiceAccountControllerApiServiceAccountDetail](docs/IAMServiceAccountControllerApiServiceAccountDetail.md)
 - [IAMServiceAccountControllerApiServiceAccountRequest](docs/IAMServiceAccountControllerApiServiceAccountRequest.md)
 - [IAMServiceAccountControllerApiServiceAccountResponse](docs/IAMServiceAccountControllerApiServiceAccountResponse.md)
 - [IAMTenantAccessControllerApiAuthentication](docs/IAMTenantAccessControllerApiAuthentication.md)
 - [IAMTenantAccessControllerApiCreateTenantAccessRequest](docs/IAMTenantAccessControllerApiCreateTenantAccessRequest.md)
 - [IAMTenantAccessControllerApiGroup](docs/IAMTenantAccessControllerApiGroup.md)
 - [IAMTenantAccessControllerApiRoleAssignment](docs/IAMTenantAccessControllerApiRoleAssignment.md)
 - [IAMTenantAccessControllerApiTenantAccess](docs/IAMTenantAccessControllerApiTenantAccess.md)
 - [IAMTenantAccessControllerApiUserPermission](docs/IAMTenantAccessControllerApiUserPermission.md)
 - [IAMTenantAccessControllerApiUserTenantAccess](docs/IAMTenantAccessControllerApiUserTenantAccess.md)
 - [IAMTenantAccessControllerUserApiAutocomplete](docs/IAMTenantAccessControllerUserApiAutocomplete.md)
 - [IAMUserControllerApiCreateOrUpdateUserRequest](docs/IAMUserControllerApiCreateOrUpdateUserRequest.md)
 - [IAMUserControllerApiGroup](docs/IAMUserControllerApiGroup.md)
 - [IAMUserControllerApiPatchRestrictedRequest](docs/IAMUserControllerApiPatchRestrictedRequest.md)
 - [IAMUserControllerApiPatchUserPasswordRequest](docs/IAMUserControllerApiPatchUserPasswordRequest.md)
 - [IAMUserControllerApiUser](docs/IAMUserControllerApiUser.md)
 - [IAMUserControllerApiUserAuth](docs/IAMUserControllerApiUserAuth.md)
 - [IAMUserControllerApiUserSummary](docs/IAMUserControllerApiUserSummary.md)
 - [IAMUserGroupControllerApiUpdateUserGroupsRequest](docs/IAMUserGroupControllerApiUpdateUserGroupsRequest.md)
 - [IdentityProvider](docs/IdentityProvider.md)
 - [IdWithNamespace](docs/IdWithNamespace.md)
 - [InputObject](docs/InputObject.md)
 - [InputType](docs/InputType.md)
 - [InstanceControllerApiActiveService](docs/InstanceControllerApiActiveService.md)
 - [InstanceControllerApiActiveServiceList](docs/InstanceControllerApiActiveServiceList.md)
 - [InstanceControllerApiCreateOrUpdateWorkerGroupRequest](docs/InstanceControllerApiCreateOrUpdateWorkerGroupRequest.md)
 - [InstanceControllerApiPluginArtifact](docs/InstanceControllerApiPluginArtifact.md)
 - [InstanceControllerApiPluginArtifactListPluginArtifact](docs/InstanceControllerApiPluginArtifactListPluginArtifact.md)
 - [InstanceControllerApiPluginArtifactListPluginResolutionResult](docs/InstanceControllerApiPluginArtifactListPluginResolutionResult.md)
 - [InstanceControllerApiPluginListRequest](docs/InstanceControllerApiPluginListRequest.md)
 - [InstanceControllerApiPluginVersionDetails](docs/InstanceControllerApiPluginVersionDetails.md)
 - [InstanceControllerApiPluginVersionDetailsApiPluginClass](docs/InstanceControllerApiPluginVersionDetailsApiPluginClass.md)
 - [InstanceControllerApiPluginVersionDetailsApiPluginClasses](docs/InstanceControllerApiPluginVersionDetailsApiPluginClasses.md)
 - [InstanceControllerApiPluginVersions](docs/InstanceControllerApiPluginVersions.md)
 - [InstanceControllerApiPluginVersionsApiPluginVersionAndMetadata](docs/InstanceControllerApiPluginVersionsApiPluginVersionAndMetadata.md)
 - [InstanceControllerApiServerInstance](docs/InstanceControllerApiServerInstance.md)
 - [InstanceControllerApiServiceInstance](docs/InstanceControllerApiServiceInstance.md)
 - [InstanceControllerApiWorkerGroup](docs/InstanceControllerApiWorkerGroup.md)
 - [InstanceControllerApiWorkerGroupDetails](docs/InstanceControllerApiWorkerGroupDetails.md)
 - [InstanceControllerApiWorkerGroupItem](docs/InstanceControllerApiWorkerGroupItem.md)
 - [InstanceControllerApiWorkerGroupList](docs/InstanceControllerApiWorkerGroupList.md)
 - [Invitation](docs/Invitation.md)
 - [InvitationInvitationStatus](docs/InvitationInvitationStatus.md)
 - [Isolation](docs/Isolation.md)
 - [KillSwitch](docs/KillSwitch.md)
 - [KVControllerApiDeleteBulkRequest](docs/KVControllerApiDeleteBulkRequest.md)
 - [KVControllerApiDeleteBulkResponse](docs/KVControllerApiDeleteBulkResponse.md)
 - [KVControllerKvDetail](docs/KVControllerKvDetail.md)
 - [KVEntry](docs/KVEntry.md)
 - [KVType](docs/KVType.md)
 - [Label](docs/Label.md)
 - [LeftSidebarConfiguration](docs/LeftSidebarConfiguration.md)
 - [Level](docs/Level.md)
 - [LogEntry](docs/LogEntry.md)
 - [LoopRun](docs/LoopRun.md)
 - [LoopRunParent](docs/LoopRunParent.md)
 - [MapObjectObject](docs/MapObjectObject.md)
 - [MeControllerApiMe](docs/MeControllerApiMe.md)
 - [MeControllerApiOwnedGroup](docs/MeControllerApiOwnedGroup.md)
 - [MeControllerApiProfile](docs/MeControllerApiProfile.md)
 - [MeControllerApiTenant](docs/MeControllerApiTenant.md)
 - [MeControllerApiUpdatePasswordRequest](docs/MeControllerApiUpdatePasswordRequest.md)
 - [MeControllerApiUserDetailsRequest](docs/MeControllerApiUserDetailsRequest.md)
 - [Meta](docs/Meta.md)
 - [Metric](docs/Metric.md)
 - [MetricAggregation](docs/MetricAggregation.md)
 - [MetricAggregations](docs/MetricAggregations.md)
 - [MetricEntry](docs/MetricEntry.md)
 - [MetricTag](docs/MetricTag.md)
 - [MiscControllerApiUsage](docs/MiscControllerApiUsage.md)
 - [MiscControllerConfiguration](docs/MiscControllerConfiguration.md)
 - [MiscControllerEEConfiguration](docs/MiscControllerEEConfiguration.md)
 - [MiscControllerEnvironment](docs/MiscControllerEnvironment.md)
 - [MiscControllerLicenseInfo](docs/MiscControllerLicenseInfo.md)
 - [MiscControllerPluginIdAndVersion](docs/MiscControllerPluginIdAndVersion.md)
 - [MiscControllerPreview](docs/MiscControllerPreview.md)
 - [MiscControllerTenantConfigurationInfo](docs/MiscControllerTenantConfigurationInfo.md)
 - [Name](docs/Name.md)
 - [Namespace](docs/Namespace.md)
 - [NamespaceAllowedNamespace](docs/NamespaceAllowedNamespace.md)
 - [NamespaceFileRevision](docs/NamespaceFileRevision.md)
 - [NamespaceLight](docs/NamespaceLight.md)
 - [NodeType](docs/NodeType.md)
 - [Output](docs/Output.md)
 - [OutputControllerTaskOutputInformation](docs/OutputControllerTaskOutputInformation.md)
 - [OutputType](docs/OutputType.md)
 - [OutputValue](docs/OutputValue.md)
 - [PagedResultsApiGroupSummary](docs/PagedResultsApiGroupSummary.md)
 - [PagedResultsApiLightExecution](docs/PagedResultsApiLightExecution.md)
 - [PagedResultsApiRoleSummary](docs/PagedResultsApiRoleSummary.md)
 - [PagedResultsApiTriggerAndState](docs/PagedResultsApiTriggerAndState.md)
 - [PagedResultsApiTriggerState](docs/PagedResultsApiTriggerState.md)
 - [PagedResultsAppsControllerApiApp](docs/PagedResultsAppsControllerApiApp.md)
 - [PagedResultsAppsControllerApiAppCatalogItem](docs/PagedResultsAppsControllerApiAppCatalogItem.md)
 - [PagedResultsAssetsControllerApiAsset](docs/PagedResultsAssetsControllerApiAsset.md)
 - [PagedResultsAssetsControllerApiAssetUsage](docs/PagedResultsAssetsControllerApiAssetUsage.md)
 - [PagedResultsAuditLogControllerApiAuditLogItem](docs/PagedResultsAuditLogControllerApiAuditLogItem.md)
 - [PagedResultsBlueprint](docs/PagedResultsBlueprint.md)
 - [PagedResultsBlueprintControllerApiBlueprintItem](docs/PagedResultsBlueprintControllerApiBlueprintItem.md)
 - [PagedResultsConcurrencyLimit](docs/PagedResultsConcurrencyLimit.md)
 - [PagedResultsDashboardControllerDashboardResponse](docs/PagedResultsDashboardControllerDashboardResponse.md)
 - [PagedResultsFlow](docs/PagedResultsFlow.md)
 - [PagedResultsIAMBindingControllerApiBindingDetail](docs/PagedResultsIAMBindingControllerApiBindingDetail.md)
 - [PagedResultsIAMGroupControllerApiGroupMember](docs/PagedResultsIAMGroupControllerApiGroupMember.md)
 - [PagedResultsIAMInvitationControllerApiInvitationDetail](docs/PagedResultsIAMInvitationControllerApiInvitationDetail.md)
 - [PagedResultsIAMServiceAccountControllerApiServiceAccountDetail](docs/PagedResultsIAMServiceAccountControllerApiServiceAccountDetail.md)
 - [PagedResultsIAMTenantAccessControllerApiUserTenantAccess](docs/PagedResultsIAMTenantAccessControllerApiUserTenantAccess.md)
 - [PagedResultsIAMUserControllerApiUserSummary](docs/PagedResultsIAMUserControllerApiUserSummary.md)
 - [PagedResultsInstanceControllerApiPluginArtifact](docs/PagedResultsInstanceControllerApiPluginArtifact.md)
 - [PagedResultsInstanceControllerApiServiceInstance](docs/PagedResultsInstanceControllerApiServiceInstance.md)
 - [PagedResultsKVEntry](docs/PagedResultsKVEntry.md)
 - [PagedResultsLogEntry](docs/PagedResultsLogEntry.md)
 - [PagedResultsMapStringObject](docs/PagedResultsMapStringObject.md)
 - [PagedResultsMetricEntry](docs/PagedResultsMetricEntry.md)
 - [PagedResultsNamespace](docs/PagedResultsNamespace.md)
 - [PagedResultsSearchResultFlow](docs/PagedResultsSearchResultFlow.md)
 - [PagedResultsSecurityIntegration](docs/PagedResultsSecurityIntegration.md)
 - [PagedResultsTenant](docs/PagedResultsTenant.md)
 - [PagedResultsTestSuite](docs/PagedResultsTestSuite.md)
 - [PagedResultsTestSuiteRunResult](docs/PagedResultsTestSuiteRunResult.md)
 - [PageRequest](docs/PageRequest.md)
 - [PasswordConfiguration](docs/PasswordConfiguration.md)
 - [PasswordConfigurationPasswordReset](docs/PasswordConfigurationPasswordReset.md)
 - [PasswordConfigurationRateLimit](docs/PasswordConfigurationRateLimit.md)
 - [PatchOperation](docs/PatchOperation.md)
 - [PatchOperationPath](docs/PatchOperationPath.md)
 - [PatchOperationType](docs/PatchOperationType.md)
 - [PatchRequest](docs/PatchRequest.md)
 - [PebbleFunction](docs/PebbleFunction.md)
 - [PebbleFunctionArgument](docs/PebbleFunctionArgument.md)
 - [Permission](docs/Permission.md)
 - [Plugin](docs/Plugin.md)
 - [PluginArtifact](docs/PluginArtifact.md)
 - [PluginArtifactMetadata](docs/PluginArtifactMetadata.md)
 - [PluginControllerApiPluginVersions](docs/PluginControllerApiPluginVersions.md)
 - [PluginIcon](docs/PluginIcon.md)
 - [PluginPluginElementMetadata](docs/PluginPluginElementMetadata.md)
 - [PluginSchema](docs/PluginSchema.md)
 - [PluginSubGroupPluginCategory](docs/PluginSubGroupPluginCategory.md)
 - [PluginUiManifest](docs/PluginUiManifest.md)
 - [PluginUiModuleWithGroup](docs/PluginUiModuleWithGroup.md)
 - [PropertyBoolean](docs/PropertyBoolean.md)
 - [PropertyDouble](docs/PropertyDouble.md)
 - [PropertyDuration](docs/PropertyDuration.md)
 - [PropertyListAsset](docs/PropertyListAsset.md)
 - [PropertyListAssetIdentifier](docs/PropertyListAssetIdentifier.md)
 - [PropertyListString](docs/PropertyListString.md)
 - [PropertyObject](docs/PropertyObject.md)
 - [PropertyString](docs/PropertyString.md)
 - [QueryFilter](docs/QueryFilter.md)
 - [QueryFilterField](docs/QueryFilterField.md)
 - [QueryFilterOp](docs/QueryFilterOp.md)
 - [Quota](docs/Quota.md)
 - [QuotaBehavior](docs/QuotaBehavior.md)
 - [RBACServiceRoleAssignmentRoleOrigin](docs/RBACServiceRoleAssignmentRoleOrigin.md)
 - [Relation1](docs/Relation1.md)
 - [RelationDirection](docs/RelationDirection.md)
 - [RelationKind](docs/RelationKind.md)
 - [RelationOrigin](docs/RelationOrigin.md)
 - [RelationProvenance](docs/RelationProvenance.md)
 - [RelationState](docs/RelationState.md)
 - [RelationType](docs/RelationType.md)
 - [ResourceType](docs/ResourceType.md)
 - [ScimResourceType](docs/ScimResourceType.md)
 - [ResourceTypeSchemaExtensionConfiguration](docs/ResourceTypeSchemaExtensionConfiguration.md)
 - [RightSidebarConfiguration](docs/RightSidebarConfiguration.md)
 - [RightSidebarConfigurationCustomLink](docs/RightSidebarConfigurationCustomLink.md)
 - [Role](docs/Role.md)
 - [RoleUsage](docs/RoleUsage.md)
 - [Schema](docs/Schema.md)
 - [SchemaAttribute](docs/SchemaAttribute.md)
 - [SchemaAttributeMutability](docs/SchemaAttributeMutability.md)
 - [SchemaAttributeReturned](docs/SchemaAttributeReturned.md)
 - [SchemaAttributeType](docs/SchemaAttributeType.md)
 - [SchemaAttributeUniqueness](docs/SchemaAttributeUniqueness.md)
 - [SchemaType](docs/SchemaType.md)
 - [ScimExtension](docs/ScimExtension.md)
 - [ScimResource](docs/ScimResource.md)
 - [ScimResourceWithOptionalId](docs/ScimResourceWithOptionalId.md)
 - [ScimUser](docs/ScimUser.md)
 - [SDKAuth](docs/SDKAuth.md)
 - [SearchRequest](docs/SearchRequest.md)
 - [SearchResultFlow](docs/SearchResultFlow.md)
 - [SecretConfigurationWorkerSecretManagerMode](docs/SecretConfigurationWorkerSecretManagerMode.md)
 - [SecurityIntegration](docs/SecurityIntegration.md)
 - [SecurityIntegrationType](docs/SecurityIntegrationType.md)
 - [ServerConfig](docs/ServerConfig.md)
 - [ServerConfigLiveness](docs/ServerConfigLiveness.md)
 - [ServerInstance](docs/ServerInstance.md)
 - [ServerInstanceType](docs/ServerInstanceType.md)
 - [ServiceInstance](docs/ServiceInstance.md)
 - [ServiceInstanceTimestampedEvent](docs/ServiceInstanceTimestampedEvent.md)
 - [ServiceProviderConfiguration](docs/ServiceProviderConfiguration.md)
 - [ServiceProviderConfigurationAuthenticationSchema](docs/ServiceProviderConfigurationAuthenticationSchema.md)
 - [ServiceProviderConfigurationAuthenticationSchemaType](docs/ServiceProviderConfigurationAuthenticationSchemaType.md)
 - [ServiceProviderConfigurationBulkConfiguration](docs/ServiceProviderConfigurationBulkConfiguration.md)
 - [ServiceProviderConfigurationFilterConfiguration](docs/ServiceProviderConfigurationFilterConfiguration.md)
 - [ServiceProviderConfigurationSupportedConfiguration](docs/ServiceProviderConfigurationSupportedConfiguration.md)
 - [ServiceServiceState](docs/ServiceServiceState.md)
 - [ServiceType](docs/ServiceType.md)
 - [SetAppsCatalogLogoRequest](docs/SetAppsCatalogLogoRequest.md)
 - [SetupConfiguration](docs/SetupConfiguration.md)
 - [SLA](docs/SLA.md)
 - [SLABehavior](docs/SLABehavior.md)
 - [SLALabels](docs/SLALabels.md)
 - [SLAType](docs/SLAType.md)
 - [SoftDeletableFlowInterface](docs/SoftDeletableFlowInterface.md)
 - [SortOrder](docs/SortOrder.md)
 - [SortRequest](docs/SortRequest.md)
 - [State](docs/State.md)
 - [StateHistory](docs/StateHistory.md)
 - [StateType](docs/StateType.md)
 - [SupportDebugInfo](docs/SupportDebugInfo.md)
 - [SupportDebugInfoAuthType](docs/SupportDebugInfoAuthType.md)
 - [SupportDebugInfoDeploymentType](docs/SupportDebugInfoDeploymentType.md)
 - [Task](docs/Task.md)
 - [TaskFixture](docs/TaskFixture.md)
 - [TaskForExecution](docs/TaskForExecution.md)
 - [TaskRun](docs/TaskRun.md)
 - [TaskRunAttempt](docs/TaskRunAttempt.md)
 - [TaskWithVersion](docs/TaskWithVersion.md)
 - [Tenant](docs/Tenant.md)
 - [TenantAppCatalogConfig](docs/TenantAppCatalogConfig.md)
 - [TenantControllerAppsCatalogConfigRequest](docs/TenantControllerAppsCatalogConfigRequest.md)
 - [TenantControllerAppsCatalogConfigResponse](docs/TenantControllerAppsCatalogConfigResponse.md)
 - [TenantControllerSetTenantDefaultDashboardsRequest](docs/TenantControllerSetTenantDefaultDashboardsRequest.md)
 - [TenantInterface](docs/TenantInterface.md)
 - [TenantPreferencesSettings](docs/TenantPreferencesSettings.md)
 - [TenantUsage](docs/TenantUsage.md)
 - [TestState](docs/TestState.md)
 - [TestSuite](docs/TestSuite.md)
 - [TestSuiteControllerRunRequest](docs/TestSuiteControllerRunRequest.md)
 - [TestSuiteControllerSearchTestsLastResult](docs/TestSuiteControllerSearchTestsLastResult.md)
 - [TestSuiteControllerTestsLastResultResponse](docs/TestSuiteControllerTestsLastResultResponse.md)
 - [TestSuiteControllerTestSuiteApiId](docs/TestSuiteControllerTestSuiteApiId.md)
 - [TestSuiteControllerTestSuiteBulkRequest](docs/TestSuiteControllerTestSuiteBulkRequest.md)
 - [TestSuiteGenerationPrompt](docs/TestSuiteGenerationPrompt.md)
 - [TestSuiteRunResult](docs/TestSuiteRunResult.md)
 - [TestSuiteServiceRunByQueryRequest](docs/TestSuiteServiceRunByQueryRequest.md)
 - [TestSuiteServiceTestRunByQueryResult](docs/TestSuiteServiceTestRunByQueryResult.md)
 - [TheLabelsToPassToTheExecutionCreated](docs/TheLabelsToPassToTheExecutionCreated.md)
 - [TimeWindow](docs/TimeWindow.md)
 - [TriggerControllerApiCreateBackfillRequest](docs/TriggerControllerApiCreateBackfillRequest.md)
 - [TriggerControllerApiCreateBackfillRequestBackfill](docs/TriggerControllerApiCreateBackfillRequestBackfill.md)
 - [TriggerControllerApiDisableTriggerRequest](docs/TriggerControllerApiDisableTriggerRequest.md)
 - [TriggerControllerApiTriggerId](docs/TriggerControllerApiTriggerId.md)
 - [TriggerControllerSetDisabledRequest](docs/TriggerControllerSetDisabledRequest.md)
 - [TriggerFixture](docs/TriggerFixture.md)
 - [Type](docs/Type.md)
 - [UnitTest](docs/UnitTest.md)
 - [UnitTestResult](docs/UnitTestResult.md)
 - [UploadVersionedPluginsRequest](docs/UploadVersionedPluginsRequest.md)
 - [UsageEE](docs/UsageEE.md)
 - [UserGroup](docs/UserGroup.md)
 - [UserGroupType](docs/UserGroupType.md)
 - [UsernamePasswordCredentials](docs/UsernamePasswordCredentials.md)
 - [UserType](docs/UserType.md)
 - [UserUsage](docs/UserUsage.md)
 - [ValidateConstraintViolation](docs/ValidateConstraintViolation.md)
 - [ValuePathExpression](docs/ValuePathExpression.md)
 - [WebhookResponse](docs/WebhookResponse.md)
 - [WorkerCredentialControllerApiWorkerCredential](docs/WorkerCredentialControllerApiWorkerCredential.md)
 - [WorkerCredentialControllerApiWorkerList](docs/WorkerCredentialControllerApiWorkerList.md)
 - [WorkerGroup](docs/WorkerGroup.md)
 - [WorkerGroupFallback](docs/WorkerGroupFallback.md)
 - [WorkerQueueFallback](docs/WorkerQueueFallback.md)
 - [WorkerRegistrationTokenControllerApiCreateTokenRequest](docs/WorkerRegistrationTokenControllerApiCreateTokenRequest.md)
 - [WorkerRegistrationTokenControllerApiCreateTokenResponse](docs/WorkerRegistrationTokenControllerApiCreateTokenResponse.md)
 - [WorkerRegistrationTokenControllerApiRegistrationToken](docs/WorkerRegistrationTokenControllerApiRegistrationToken.md)
 - [WorkerRegistrationTokenControllerApiTokenList](docs/WorkerRegistrationTokenControllerApiTokenList.md)
 - [WorkerSelector](docs/WorkerSelector.md)
 - [WorkerSelectorMatch](docs/WorkerSelectorMatch.md)
 - [WorkerTaskRestartStrategy](docs/WorkerTaskRestartStrategy.md)


<a id="documentation-for-authorization"></a>
## Documentation for Authorization


Authentication schemes defined for the API:
<a id="basicAuth"></a>
### basicAuth


- **Type**: HTTP basic authentication

<a id="bearerAuth"></a>
### bearerAuth


- **Type**: HTTP Bearer Token authentication (Bearer)

Both are optional: the `KestraClient` builder sends no `Authorization` header unless
`basicAuth(username, password)` or `tokenAuth(token)` is called, so an unsecured Kestra API can
be reached with `KestraClient.builder().url("http://localhost:8080").build()`. `noAuth()` states
this explicitly and resets any previously configured authentication.


## Configuring timeouts

Use the `KestraClient` builder to set timeouts before making any API call.
A value of `0` (or omitting the method entirely) means no timeout — the connection or read will wait indefinitely.

```java
import io.kestra.sdk.KestraClient;
import java.time.Duration;

var client = KestraClient.builder()
    .url("https://kestra.example.com")
    .tokenAuth("your-api-token")
    .connectTimeout(Duration.ofSeconds(10))   // 0 = infinite (default)
    .readTimeout(Duration.ofMinutes(30))       // 0 = infinite (default)
    .build();
```

Both `connectTimeout` and `readTimeout` accept any `java.time.Duration`.
Pass `Duration.ZERO` (or simply omit the call) to restore the infinite-wait default.

## Trusting a private CA

By default the client trusts the default truststore (`cacerts` or `javax.net.ssl.trustStore`); a context installed with `SSLContext.setDefault` is not used.
To trust another certificate authority for one client only, without touching the JVM-wide `SSLContext` or truststore, pass an `SSLContext` to the builder:

```java
import io.kestra.sdk.KestraClient;
import javax.net.ssl.SSLContext;

var client = KestraClient.builder()
    .url("https://kestra.internal")
    .tokenAuth("your-api-token")
    .sslContext(sslContext)   // null keeps the default truststore
    .build();
```

Hostname verification stays enabled. `ApiClient#setSslContext` does the same on an existing client and, like the timeout setters, replaces its underlying HTTP client.

## Using an HTTP proxy

To reach Kestra through an HTTP proxy, pass the proxy to the builder. The proxy applies to this client only: the JVM `http(s).proxyHost` system properties are not used.

```java
import io.kestra.sdk.KestraClient;

var client = KestraClient.builder()
    .url("https://kestra.example.com")
    .tokenAuth("your-api-token")
    .proxy("proxy.internal", 3128, "proxy-user", "proxy-password")   // or .proxy("proxy.internal", 3128) without authentication
    .build();
```

The proxy credentials (Basic authentication) are only sent to the proxy as `Proxy-Authorization`, never to Kestra, whose own `Authorization` header is unchanged. HTTPS targets are tunnelled with `CONNECT`, and a custom `sslContext` still applies to the Kestra server. The password is kept out of `toString()` and of error messages.
The proxy host must be a host name or an IP address only (IPv6 with or without brackets): a value holding a scheme, `user:password@`, a port or a path, such as one copied from `HTTP_PROXY`, is rejected with an `IllegalArgumentException` that does not repeat it.
The credentials are sent preemptively (no `407` round trip per request). When the proxy rejects them, on an HTTP target and on the `CONNECT` of an HTTPS target alike, the call fails with an `ApiException` whose code is `407` and the message `Proxy authentication failed (HTTP 407) at <host>:<port>: check the proxy username and password` (or, for a proxy set without credentials, `...: the proxy requires authentication, configure a proxy username and password`). On HTTPS, its cause is httpclient's `CONNECT refused by proxy`.

`ApiClient#setProxy(ProxyConfig)` does the same on an existing client (`null` means a direct connection) and, like the timeout setters, replaces its underlying HTTP client. Timeouts and the `SSLContext` can be set before or after the proxy. NTLM and Kerberos proxy authentication are not supported.
