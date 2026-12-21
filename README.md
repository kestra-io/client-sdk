<p align="center">
  <a href="https://www.kestra.io">
    <img src="https://kestra.io/banner.png"  alt="Kestra workflow orchestrator" />
  </a>
</p>

<h1 align="center" style="border-bottom: none">
    Event-Driven Declarative Orchestrator
</h1>

<div align="center">
 <a href="https://github.com/kestra-io/kestra/releases"><img src="https://img.shields.io/github/tag-pre/kestra-io/kestra.svg?color=blueviolet" alt="Last Version" /></a>
  <a href="https://github.com/kestra-io/kestra/blob/develop/LICENSE"><img src="https://img.shields.io/github/license/kestra-io/kestra?color=blueviolet" alt="License" /></a>
  <a href="https://github.com/kestra-io/kestra/stargazers"><img src="https://img.shields.io/github/stars/kestra-io/kestra?color=blueviolet&logo=github" alt="Github star" /></a> <br>
<a href="https://kestra.io"><img src="https://img.shields.io/badge/Website-kestra.io-192A4E?color=blueviolet" alt="Kestra infinitely scalable orchestration and scheduling platform"></a>
<a href="https://kestra.io/slack"><img src="https://img.shields.io/badge/Slack-Join%20Community-blueviolet?logo=slack" alt="Slack"></a>
</div>

<br />

<p align="center">
    <a href="https://twitter.com/kestra_io"><img height="25" src="https://kestra.io/twitter.svg" alt="twitter" /></a> &nbsp;
    <a href="https://www.linkedin.com/company/kestra/"><img height="25" src="https://kestra.io/linkedin.svg" alt="linkedin" /></a> &nbsp;
<a href="https://www.youtube.com/@kestra-io"><img height="25" src="https://kestra.io/youtube.svg" alt="youtube" /></a> &nbsp;
</p>

<br />
<p align="center">
    <a href="https://go.kestra.io/video/product-overview" target="_blank">
        <img src="https://kestra.io/startvideo.png" alt="Get started in 4 minutes with Kestra" width="640px" />
    </a>
</p>
<p align="center" style="color:grey;"><i>Get started with Kestra in 4 minutes.</i></p>


# Kestra client SDK

Kestra client SDK in various language to interact with a running Kestra instance.

Documention is avaible on https://kestra.io/docs/api-reference/kestra-sdk

## SDK usage by language

The repository currently ships SDKs for Python, Java, JavaScript, and Go. The snippets below show how to install each package, authenticate with either Basic credentials or a service account API key, and perform a basic flow lifecycle: create a flow, update it, then trigger a new execution.

### Python (`kestrapy`)

- Install with `pip install kestrapy` (Python 3.9+).
- Configure `Configuration.host` with the URL of your Kestra instance.
- For Basic authentication set `configuration.username` and `configuration.password`. For service accounts pass the API key as `KestraClient(host=..., token=...)` (`KestraClient` does not read `configuration.access_token`).

```python
from kestrapy import KestraClient, Configuration
from kestrapy.exceptions import ApiException

tenant = "main"
namespace = "demo"
flow_id = "hello_from_sdk"

flow_yaml = """id: hello_from_sdk
namespace: demo

tasks:
  - id: log
    type: io.kestra.plugin.core.log.Log
    message: Hello from the SDK
"""

configuration = Configuration()
configuration.host = "https://<kestra-host>"
configuration.username = "user@kestra.io"
configuration.password = "password"  # replace with your Basic auth secrets

client = KestraClient(configuration)
# Service account alternative:
# client = KestraClient(host="https://<kestra-host>", token="<service-account-api-key>")

try:
    client.flows.create_flow(tenant, flow_yaml)

    updated_flow_yaml = """id: hello_from_sdk
namespace: demo

tasks:
  - id: log
    type: io.kestra.plugin.core.log.Log
    message: Hello after update
"""

    client.flows.update_flow(
        id=flow_id,
        namespace=namespace,
        tenant=tenant,
        body=updated_flow_yaml,
    )

    execution = client.executions.create_execution(
        tenant=tenant,
        namespace=namespace,
        id=flow_id,
        wait=True,
    )
    print("Execution ID:", execution.id)
except ApiException as err:
    print("Kestra API error:", err)
```

### Java (`io.kestra:kestra-api-client`)

- Add the dependency to your build: `io.kestra:kestra-api-client:2.0.1` (Java 25+).
- Basic authentication uses the builder method `.basicAuth(username, password)`. Service accounts call `.tokenAuth("<service-account-api-key>")` instead.

<details>
<summary>Maven</summary>

```xml
<dependency>
  <groupId>io.kestra</groupId>
  <artifactId>kestra-api-client</artifactId>
  <version>2.0.1</version>
</dependency>
```

</details>

<details>
<summary>Gradle (Kotlin DSL)</summary>

```kotlin
implementation("io.kestra:kestra-api-client:2.0.1")
```

</details>

Build a client, then perform a basic flow lifecycle:

```java
import io.kestra.sdk.KestraClient;

KestraClient client = KestraClient.builder()
    .url("https://<kestra-host>")
    .basicAuth("user@kestra.io", "password")
    .build();
// Service account alternative:
// KestraClient client = KestraClient.builder()
//     .url("https://<kestra-host>")
//     .tokenAuth("<service-account-api-key>")
//     .build();

String tenant = "main";
```

The block below is injected from the CI-tested example
`java/java-sdk/java-sdk-test/src/main/java/io/kestra/example/BasicSDKUsageExample.java`
(issue #144). Do not edit it by hand — change the example and re-run
`java test-utils/EmbedSnippets.java --write README.md`.

<!-- snippet:flow-lifecycle src=java/java-sdk/java-sdk-test/src/main/java/io/kestra/example/BasicSDKUsageExample.java lang=java -->
```java
String namespace = "company.team";
String flowId = "hello_from_sdk";

// List the first page of flows in the tenant.
PagedResultsFlow flows = client.flows().searchFlows(tenant, 1, 10, null, List.of());
System.out.println("Found " + flows.getResults().size() + " flows");

// Create a flow from its YAML source.
String flowYaml = """
    id: hello_from_sdk
    namespace: company.team

    tasks:
      - id: hello
        type: io.kestra.plugin.core.log.Log
        message: Hello from the Kestra Java SDK!
    """;
FlowWithSource created = client.flows().createFlow(tenant, flowYaml);
System.out.println("Created flow " + created.getNamespace() + "." + created.getId()
    + " (revision " + created.getRevision() + ")");

// Update the flow — updateFlow takes (namespace, id, tenant, body).
String updatedYaml = """
    id: hello_from_sdk
    namespace: company.team

    tasks:
      - id: hello
        type: io.kestra.plugin.core.log.Log
        message: Hello after update!
    """;
client.flows().updateFlow(namespace, flowId, tenant, updatedYaml);

// Trigger an execution and wait for it to complete.
ExecutionControllerExecutionResponse execution = client.executions()
    .createExecution(tenant, namespace, flowId, null, true, null, null, null, null);
System.out.println("Execution " + execution.getId()
    + " finished in state " + execution.getState().getCurrent());
```
<!-- /snippet -->

### JavaScript (`@kestra-io/kestra-sdk`)

- Install with `npm install @kestra-io/kestra-sdk` or `yarn add @kestra-io/kestra-sdk`.
- Configure the shared client once with `configureClient({ baseUrl, auth })`, then import the operations of each domain from its module (`@kestra-io/kestra-sdk/flows`, `/executions`, ...).
- For Basic authentication return `"<username>:<password>"` from `auth`. For service accounts return the API key for the `bearer` scheme only — see [README_JAVASCRIPT_SDK.md](./README_JAVASCRIPT_SDK.md#configure-the-client).

```typescript
import { configureClient } from "@kestra-io/kestra-sdk";
import * as FlowsAPI from "@kestra-io/kestra-sdk/flows";
import * as ExecutionsAPI from "@kestra-io/kestra-sdk/executions";

configureClient({
  baseUrl: "https://<kestra-host>",
  auth: () => "user@kestra.io:password",
  // Service account alternative:
  // auth: (auth) => (auth.scheme === "bearer" ? "<service-account-api-key>" : undefined),
});

const tenant = "main";
const namespace = "demo";
const flowId = "hello_from_sdk";

await FlowsAPI.createFlow({
  tenant,
  body: `id: hello_from_sdk
namespace: demo

tasks:
  - id: log
    type: io.kestra.plugin.core.log.Log
    message: Hello from the SDK
`,
});

await FlowsAPI.updateFlow({
  tenant,
  namespace,
  id: flowId,
  body: `id: hello_from_sdk
namespace: demo

tasks:
  - id: log
    type: io.kestra.plugin.core.log.Log
    message: Hello after update
`,
});

const execution = await ExecutionsAPI.createExecution({ tenant, namespace, id: flowId, wait: true });
console.log("Execution ID:", execution.id);
```

### Go (`github.com/kestra-io/client-sdk/go-sdk/v2`)

- Pull the module into your project with `go get github.com/kestra-io/client-sdk/go-sdk/v2@latest`.
- Build a `KestraClient` with `NewClient`, pointing it at your Kestra host.
- Authenticate with Basic credentials via `WithBasicAuth`, or with a service-account token via `WithTokenAuth`.

Build a client, then perform a basic flow lifecycle:

```go
package main

import (
	"context"
	"fmt"
	"log"

	kestra "github.com/kestra-io/client-sdk/go-sdk/v2/kestra_api_client"
)

func main() {
	client := kestra.NewClient(
		"https://<kestra-host>",
		kestra.WithBasicAuth("user@kestra.io", "password"),
	)
	// Service account alternative:
	// client := kestra.NewClient(
	// 	"https://<kestra-host>",
	// 	kestra.WithTokenAuth("<service-account-api-key>"),
	// )

	if _, err := flowLifecycle(context.Background(), client, "main"); err != nil {
		log.Fatal(err)
	}
}
```

The `flowLifecycle` function below is injected from the CI-tested example
`go-sdk/test/basic_sdk_usage_example.go` (issue #144). Do not edit it by hand —
change the example and re-run `java test-utils/EmbedSnippets.java --write README.md`.

<!-- snippet:flow-lifecycle src=go-sdk/test/basic_sdk_usage_example.go lang=go -->
```go
// flowLifecycle lists the tenant's flows, creates one from YAML, updates it,
// then triggers an execution and waits for it to finish, returning its id.
func flowLifecycle(ctx context.Context, client *kestra.KestraClient, tenant string) (string, error) {
	namespace := "company.team"
	flowID := "hello_from_sdk"

	// List the first page of flows in the tenant.
	flows, err := client.Flows().SearchFlows(ctx, tenant, kestra.PtrInt(1), kestra.PtrInt(10), nil, nil)
	if err != nil {
		return "", err
	}
	fmt.Printf("Found %d flows\n", flows.GetTotal())

	// Create a flow from its YAML source.
	flowYAML := `id: hello_from_sdk
namespace: company.team

tasks:
  - id: hello
    type: io.kestra.plugin.core.log.Log
    message: Hello from the Kestra Go SDK!
`
	created, err := client.Flows().CreateFlow(ctx, tenant, flowYAML)
	if err != nil {
		return "", err
	}
	fmt.Printf("Created flow %s.%s (revision %d)\n", created.GetNamespace(), created.GetId(), created.GetRevision())

	// Update the flow — UpdateFlow takes (namespace, id, tenant, body).
	updatedYAML := `id: hello_from_sdk
namespace: company.team

tasks:
  - id: hello
    type: io.kestra.plugin.core.log.Log
    message: Hello after update!
`
	if _, err := client.Flows().UpdateFlow(ctx, namespace, flowID, tenant, updatedYAML); err != nil {
		return "", err
	}

	// Trigger an execution and wait for it to complete.
	execution, err := client.Executions().CreateExecution(ctx, tenant, namespace, flowID, nil, kestra.PtrBool(true), nil, nil, nil, nil)
	if err != nil {
		return "", err
	}
	state := execution.GetState()
	fmt.Printf("Execution %s finished in state %s\n", execution.GetId(), state.GetCurrent())

	return execution.GetId(), nil
}
```
<!-- /snippet -->

## Complex queries (AND / OR filters)

Every `*ByQuery` / search endpoint accepts grouped filters (Kestra
[#16197](https://github.com/kestra-io/kestra/pull/16197)). Each SDK ships a small `query` DSL so you
build `AND` / `OR` groups (one level of nesting) without hand-encoding `filters[...]` strings — and a
plain flat filter list keeps producing the exact same wire format as before.

```java
// Java
List<QueryFilter> filters = where(and(
    eq(QueryFilterField.NAMESPACE, "company.team"),
    or(eq(QueryFilterField.STATE, "SUCCESS"), eq(QueryFilterField.STATE, "WARNING"))));
```
```python
# Python
filters = where(and_(
    eq(F.NAMESPACE, "company.team"),
    or_(eq(F.STATE, "SUCCESS"), eq(F.STATE, "WARNING"))))
```
```go
// Go
filters := kestra.Where(kestra.And(
    kestra.Eq(kestra.FilterNamespace, "company.team"),
    kestra.Or(kestra.Eq(kestra.FilterState, "SUCCESS"), kestra.Eq(kestra.FilterState, "WARNING"))))
```

See [README_JAVA_SDK.md](./README_JAVA_SDK.md), [README_PYTHON_SDK.md](./README_PYTHON_SDK.md) and
[README_GO_SDK.md](./README_GO_SDK.md) for the full helper list. The shared serialization contract is
pinned by golden vectors in [`test-utils/query-filter-golden.json`](./test-utils/query-filter-golden.json),
asserted by every SDK's offline test. (JavaScript support is tracked separately — it lives in the
`@kestra-io/hey-api-plugin` package.)

## Branches, releases and snapshots

| Branch | Holds | Tests run against | Publishes |
|---|---|---|---|
| `main` | SDK for the latest released Kestra MAJOR.MINOR (pinned as `MAIN_KESTRA_LINE` in `.github/actions/compute-version`) | latest patch of that line, e.g. `v2.0.7` | releases, from tags |
| `next/v<X.Y>` (e.g. `next/v2.1`) | changes that need the upcoming, unreleased Kestra X.Y | `develop` | snapshots, on every push |
| `releases/v<X.Y>.x` (e.g. `releases/v1.3.x`) | maintenance of an older line | latest patch of that line | releases, from tags |

**Where to target a PR:** `main` if the change works against the released Kestra, `next/v<X.Y>` if it needs an endpoint or behaviour that only exists on Kestra `develop`.

**Releases** are cut by tags on `main` or `releases/*` only (Java RCs excepted, see below), one tag per language (`vX.Y.Z-java`, `vX.Y.Z-python`, `vX.Y.Z-javascript`, `go-sdk/vX.Y.Z`), pushed one at a time: GitHub creates no `push` event when more than three tags arrive in one push. The release workflows refuse a tag that is not reachable from `main` or `releases/*`, and refuse snapshot versions (`-SNAPSHOT`, `.dev`).

**Java RC releases** are the one exception: when Kestra publishes `X.Y.0-rcN`, `vX.Y.0-rcN-java` may be tagged on `next/v<X.Y>`. The Java release workflow accepts it, runs the Java tests against the `vX.Y.0-rcN` Kestra EE image, then publishes `io.kestra:kestra-api-client:X.Y.0-rcN` as a pre-release, so plugin-kestra can release against the Kestra RC. Other languages never tag on `next/*`.

**Snapshots** of `next/v<X.Y>` (after its tests pass):

- Java: `io.kestra:kestra-api-client:<X.Y>.0-SNAPSHOT`, from the Maven Central snapshots repository:
  ```groovy
  repositories {
      mavenCentral()
      maven { url "https://central.sonatype.com/repository/maven-snapshots/" }
  }
  ```
- JavaScript: `npm install @kestra-io/kestra-sdk@snapshot` (versions `<X.Y>.0-SNAPSHOT.<run>`, dist-tag `snapshot`; `latest` is never moved).
- Python: `pip install --pre "kestrapy==<X.Y>.0.dev*"` (PEP 440 dev releases `<X.Y>.0.dev<run>`, ignored by pip without `--pre`).
- Go: nothing is published, depend on the branch. The default module proxy rejects branch names containing `/`, so either skip it or pin a commit:
  ```bash
  GOPROXY=direct go get github.com/kestra-io/client-sdk/go-sdk/v2@next/v2.1
  go get github.com/kestra-io/client-sdk/go-sdk/v2@<commit-sha>
  ```
  Both resolve to a pseudo-version such as `v2.0.2-0.20261021152846-791a6b78682c`. Never tag `go-sdk/v*` on a `next/*` branch: for Go the tag is the release.

**When Kestra X.Y is released:** squash-merge `next/v<X.Y>` into `main` in a PR that sets `MAIN_KESTRA_LINE` to `X.Y`. Squash, not rebase: `next/v<X.Y>` holds the squashed `main` syncs, which a rebase merge would replay onto `main` a second time. The bump makes `main` test against `vX.Y.<latest>`. Then cut the releases from `main` and delete `next/v<X.Y>`. Create `next/v<X.Y+1>` from `main` once work for the following Kestra starts. If the previous line still needs fixes, create `releases/v<X.Y-1>.x` from the last `main` commit before the merge.

plugin-kestra follows: its `next/v<X.Y>` depends on `io.kestra:kestra-api-client:<X.Y>.0-SNAPSHOT`. Once the stable `<X.Y>.0` Java SDK is on Maven Central (the release workflow goes green before the Central sync), push the bump to `<X.Y>.0` onto plugin-kestra `next/v<X.Y>`, merge that branch into plugin-kestra `main`, then release plugin-kestra as usual.

## How to update the SDK
- Generate openapi from Kestra-EE: `./gradlew clean build updateOpenapiVersion -xtest`
- Move `kestra-ee.yml` from `webserver-ee/build/classes/java/main/META-INF/swagger` to the root of the SDK repository
- Generate the JavaScript SDK using `./generate-sdks.sh javascript 1.0.12` (change the version to SDK-current-version + 1). JavaScript is the **only** generated SDK — Java (#222), Go (#230) and Python (#237) are hand-written, and `generate-sdks.sh` refuses to run for them because generating would delete and overwrite hand-written code. Add the equivalent code to those three by hand.
- Tags can be excluded from every SDK via `tagsToSkip` in `configurations/kestra-openapi-sdk-customizer.json`
- Create the tests for the added functionality in each SDK tests folder
- Run tests of all SDKs: `TMP=~/IdeaProjects/client-sdk && cd $TMP/java/java-sdk && chmod 755 gradlew && ./run-tests.sh develop && cd $TMP/go-sdk && bash ./run-tests.sh develop && cd $TMP/javascript && bash ./run-tests.sh develop && cd $TMP/python/python-sdk && bash ./run-tests.sh develop`
  (`develop` is the Kestra of a `next/*` branch; on `main` pass the latest patch of its line instead, e.g. `v2.0.7`)
- ⚠ If an existing test fails, you're probably introducing a breaking change (or someone's prior commit did). If that's the case, make sure it's safe to introduce that before merging
- Commit and make a PR

## CI: daily SDK freshness check

The per-PR pipelines test each SDK against the Kestra version resolved for the
branch and only run when that SDK's files change. To catch upstream API
breaking changes early, `.github/workflows/sdk-freshness-check.yml` runs **every
day (05:00 UTC)** — and on manual `workflow_dispatch` — exercising all four
SDK test suites twice: the newest `next/v<X.Y>` branch (or `main` if there is
none) against a Kestra server built from the **latest line** (`develop`), and
`main` against the latest patch of its Kestra line.

The job is **non-blocking**: it only runs on a schedule / manual trigger, never
on PRs, and must not be added to branch-protection required checks. A red run is
an early-warning signal, not a merge gate. On failure it posts to Slack
(`#_int_alert-plugins-build`, via the `SLACK_PLUGINS_WEBHOOK_URL` secret) naming the
SDK that broke, the Kestra version under test, and a link to the run.

**Triaging an alert** — when a leg goes red, decide which case applies:
- *The committed spec is stale* — `develop` added/changed an endpoint the SDK
  doesn't know about yet. Regenerate from the latest spec (see *How to update
  the SDK* above) and update tests.
- *A real upstream breaking change* — `develop` removed or altered behaviour the
  SDK relies on. Surface it to the plugin squad / upstream; the SDK (and
  downstream consumers like `kestractl`) will need to absorb it before the next
  major.

## License
Apache 2.0 © [Kestra Technologies](https://kestra.io)


## Stay up to date

We release new versions every month. Give the [main repository](https://github.com/kestra-io/kestra) a star to stay up to date with the latest releases and get notified about future updates.

![Star the repo](https://kestra.io/star.gif)
