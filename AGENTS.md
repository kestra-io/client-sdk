# Kestra Client SDK

## Prerequisites

### JavaScript SDK

Before running JavaScript SDK tests or working with the generated JavaScript SDK source, you **must** generate the SDK first:

```bash
./generate-sdks.sh javascript
```

This runs the OpenAPI generator, installs npm dependencies, and builds the SDK. The generated files live in `javascript/javascript-sdk/src/openapi/` and `javascript/javascript-sdk/dist/`.

> **Important:** Everything under `javascript/javascript-sdk/src/openapi/` is **auto-generated** and must not be edited by hand. Changes there will be overwritten on the next `./generate-sdks.sh javascript` run. To fix generated output, modify the generator sources instead:
>
> - `@kestra-io/hey-api-plugin` (an external package, wired in `javascript/javascript-sdk/openapi-ts.config.ts` via `defineConfigKestraHeyOptionalTenant`) and `javascript/javascript-sdk/scripts/convert-openapi-sdk-functions.mjs` — emit the human-friendly SDK wrappers
> - `javascript/javascript-sdk/src/flows.ts` and `src/executions.ts` — hand-written per-subpath overrides (extra helpers, typed overloads) that re-export the generated module; register each in `handWrittenEntryOverrides` in `tsdown.config.ts`
> - `javascript/javascript-sdk/src/index.ts` — hand-written client setup and interceptors

## Repository Structure

- `javascript/` — JavaScript/TypeScript SDK
  - `javascript-sdk/` — SDK source (partly generated, partly hand-written)
  - `test_javascript_sdk/` — Vitest test suite
- `java/` — Java SDK
  - `java-sdk/` — SDK source
  - `java-sdk/java-sdk-test/` — JUnit 5 test suite
- `python/` — Python SDK
- `go-sdk/` — Go SDK
- `test-utils/` — Shared test data (flow YAML fixtures, etc.)
- `generation-helpers/` — Custom OpenAPI generator plugins
- `configurations/` — OpenAPI generator config files

## Branches — Targeting an Unreleased Kestra

- `main` targets the latest released Kestra MAJOR.MINOR (`MAIN_KESTRA_LINE` in `.github/actions/compute-version`); its tests run on the latest patch image of that line (e.g. `v2.0.7`), and releases are cut from it by tags.
- Work needing an unreleased Kestra (an endpoint or behaviour only on `develop`) goes to `next/v<X.Y>` (e.g. `next/v2.1`); its tests run on the `develop` image, and every push publishes snapshots (Java `<X.Y>.0-SNAPSHOT`, npm `<X.Y>.0-SNAPSHOT.<run>` on the `snapshot` dist-tag, PyPI `<X.Y>.0.dev<run>`). Bring `main` into it regularly through a PR: `next/*` is protected like `main` (PR required, linear history), so branch from `next/v<X.Y>`, `git merge origin/main`, fix the `kestra-ee.yml` conflicts, open the PR against `next/v<X.Y>` and squash-merge it.
- Never tag a release on `next/*`, except the Java RC below: the release workflows refuse tags not reachable from `main`/`releases/*`, and Go has no such guard on the registry side (the tag is the release).
- The one exception, Java only: a `vX.Y.0-rcN-java` tag may be cut on `next/v<X.Y>` when Kestra publishes `X.Y.0-rcN`, so plugin-kestra can release against the RC before the final Kestra image is built (that image includes the newest plugin-kestra already released). The Java release workflow accepts it (`allow-rc-from-next`), runs the Java tests against the `vX.Y.0-rcN` Kestra EE image before publishing (`next/*` itself is tested on `develop`, which may already be on X.Y+1), and marks the GitHub release as a pre-release. Never cut an RC tag for Go, Python or JavaScript on `next/*`.
- Once Kestra X.Y is released: merge `next/v<X.Y>` into `main` with **squash and merge** (its history holds the squashed `main` syncs, which a rebase merge would replay onto `main` a second time), set `MAIN_KESTRA_LINE` to `X.Y` in the same PR, then delete the branch.
- plugin-kestra then bumps `kestra-api-client` from `<X.Y>.0-SNAPSHOT` to the released `<X.Y>.0` on its own `next/v<X.Y>` (only once it is on Maven Central), merges it into its `main` and releases.
- `releases/v<X.Y>.x` keeps maintaining older lines (tests on that line's latest patch).
- Local live tests: pass the image tag the branch targets to `run-tests.sh` (`develop` on `next/*`, e.g. `v2.0.7` on `main`).

See README "Branches, releases and snapshots" for how consumers pick snapshots up.

## Running JavaScript Tests

```bash
cd javascript
npm test                        # run all tests
npm run check:types          # TypeScript type checking
```

Tests require a running Kestra instance at `http://localhost:9903` with credentials `root@root.com` / `Root!1234`.

## Generating SDKs

JavaScript is the only generated SDK:

```bash
./generate-sdks.sh javascript   # JavaScript only
```

Java (#222), Go (#230) and Python (#237) are hand-written. `./generate-sdks.sh` refuses
to run for all three and tells you to edit the sources directly — running the generator
would delete and overwrite hand-written code, which is exactly the silent-signature-drop
the section below warns about.

### Hand-maintained docs (not regenerated)

The published reference docs for the hand-written SDKs are edited by hand, not
regenerated — keep them in sync with the code when you change a signature:

- `python/python-sdk/README.md` is the PyPI `kestrapy` page; `go-sdk/kestra_api_client/README.md`
  is the pkg.go.dev page. Fix these directly (do not restore generator boilerplate).
- The per-method `docs/*.md` under `python/python-sdk` and `java/java-sdk` are gated in
  CI by each SDK's `scripts/validate_doc_examples.py --check`, which validates every
  `kestraClient`/`kestra_client` example call against the live signatures. Run it after
  editing a method or its docs; a drifted example fails the build (#122).

## Signature Changes — Notify, Don't Block

Java, Python and Go are **hand-written**, not generated — a manual rewrite can silently drop a parameter with no generator to catch it. This already happened to `resumeExecution`'s `inputs` param in Java, and independently to `create_execution` / `resume_execution` / `replay_execution_with_inputs` in Python.

When touching a hand-written or generated API class, for every public method you change:

1. Diff the method's previous signature (params, types, arity) against the new one.
2. If it changed, add a line to the PR description under a `### ⚠️ Signature change` heading: `old signature → new signature`.
3. **Never block the change or revert it just because a signature changed** — a deliberate change is fine. The note exists so the reviewer and downstream SDK consumers (e.g. plugin-kestra) can catch an *unintended* drop before merge, not to gate the PR.

Unit tests alone won't catch this — they only fail if a test explicitly exercises the changed parameter. Plugin repos consuming this SDK run an analogous non-blocking check on their side (`kestra-plugin-developer` in `engineering-ai-hub`); a note here lets them catch a break sooner too.
