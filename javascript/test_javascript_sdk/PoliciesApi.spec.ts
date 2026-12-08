// PoliciesApi.spec.ts
import { describe, it, expect } from 'vitest';
import { randomId, getSimpleFlowAndId, asText, expectStatus } from './_utils.js';
import { tenantId } from './_setup.js';
import * as Policies from '@kestra-io/kestra-sdk/policies';
import * as Namespaces from '@kestra-io/kestra-sdk/namespaces';
import * as Flows from '@kestra-io/kestra-sdk/flows';
import * as TenantsAdmin from '@kestra-io/kestra-sdk/tenants-admin';

// Policies are created and updated from their YAML source (`application/x-yaml`): the API
// parses it, stamps the scope/tenant/namespace from the URL and stores the source alongside
// the parsed model, so the body is a plain string rather than a structured request object.
//
// `io.kestra.plugin.ee.rules.Require` is a built-in FLOW-scoped governance rule: it reports
// a violation when the listed properties are missing from a flow after mutation.
function policySource(id: string, overrides: Record<string, string> = {}): string {
    const fields: Record<string, string> = {
        id,
        displayName: `Test policy ${id}`,
        enforcement: 'EVALUATE',
        ...overrides,
    };
    return [
        ...Object.entries(fields).map(([key, value]) => `${key}: ${value}`),
        'rules:',
        '  - type: io.kestra.plugin.ee.rules.Require',
        '    on: FLOW',
        '    action: WARN',
        '    errorMessage: timeout is required',
        '    properties:',
        '      - timeout',
    ].join('\n') + '\n';
}

async function createTestNamespace() {
    const nsId = `test_policy_ns_${randomId()}`;
    return Namespaces.createNamespace({ id: nsId, deleted: false, tenant: tenantId });
}

const sleep = (ms: number): Promise<void> => new Promise((r) => setTimeout(r, ms));

// Policy search reads from an index that's updated asynchronously after a create,
// so a search issued immediately afterwards can miss a just-created policy. Poll
// until it shows up (or give up after timeoutMs) instead of asserting on a single read.
async function waitForPolicyInSearch(
    search: () => Promise<{ results?: any[] } | undefined>,
    id: string,
    timeoutMs = 5000,
    pollMs = 200,
) {
    const start = Date.now();
    // eslint-disable-next-line no-constant-condition
    while (true) {
        const result = await search();
        const results = result?.results ?? [];
        if (results.some((p: any) => p.id === id)) return results;
        if (Date.now() - start > timeoutMs) return results;
        await sleep(pollMs);
    }
}

/** The policy ids of an export: YAML documents joined by '---', one `id:` line each. */
async function exportedIds(payload: string | Blob | File): Promise<string[]> {
    const text = await asText(payload);
    return [...text.matchAll(/^id: (.+)$/gm)].map(m => m[1].trim());
}

// An enforcement mode that does not exist: the only error in an otherwise valid source.
const INVALID_ENFORCEMENT = 'NOT_A_MODE';

describe('PoliciesApi (instance scope)', () => {
    it('createInstancePolicy + instancePolicy: creates and retrieves a policy', async () => {
        const id = `test-instance-policy-${randomId()}`;
        const created = await Policies.createInstancePolicy({ body: policySource(id) });
        expect(created.id).toBe(id);

        const fetched = await Policies.instancePolicy({ id });
        expect(fetched.id).toBe(id);
        expect(fetched.enforcement).toBe('EVALUATE');
    });

    it('searchInstancePolicies: finds a created policy', async () => {
        const id = `test-search-instance-policy-${randomId()}`;
        await Policies.createInstancePolicy({ body: policySource(id) });

        const results = await waitForPolicyInSearch(
            () => Policies.searchInstancePolicies({ page: 1, size: 100 }),
            id,
        );
        expect(results.some((p: any) => p.id === id)).toBeTruthy();
    });

    it('updateInstancePolicy: updates displayName and enforcement', async () => {
        const id = `test-update-instance-policy-${randomId()}`;
        await Policies.createInstancePolicy({ body: policySource(id) });

        const updated = await Policies.updateInstancePolicy({
            id,
            body: policySource(id, {
                displayName: 'Updated display name',
                enforcement: 'ACTIVE',
            }),
        });

        expect(updated.displayName).toBe('Updated display name');
        expect(updated.enforcement).toBe('ACTIVE');
    });

    it('evaluateInstancePolicy: dry-runs the policy against flows in scope', async () => {
        const id = `test-evaluate-instance-policy-${randomId()}`;
        await Policies.createInstancePolicy({ body: policySource(id) });

        const result = await Policies.evaluateInstancePolicy({ id, page: 1, size: 10 });
        expect(result).toBeDefined();
        expect(typeof result.total).toBe('number');
    });

    it('validateInstancePolicy: accepts a valid source and reports an invalid one', async () => {
        const id = `test-validate-instance-policy-${randomId()}`;

        const valid = await Policies.validateInstancePolicy({ body: policySource(id) });
        expect(valid.index).toBe(0);
        expect(valid.errors).toBeUndefined();

        const invalid = await Policies.validateInstancePolicy({ body: policySource(id, { enforcement: INVALID_ENFORCEMENT }) });
        expect(invalid.index).toBe(0);
        expect(invalid.errors).toHaveLength(1);
        expect(invalid.errors?.[0].detail).toContain(INVALID_ENFORCEMENT);
    });

    it('exportInstancePolicies + exportInstancePoliciesByIds: exports policies as YAML', async () => {
        const id = `test-export-instance-policy-${randomId()}`;
        const other = `test-export-instance-policy-${randomId()}`;
        await Policies.createInstancePolicy({ body: policySource(id) });
        await Policies.createInstancePolicy({ body: policySource(other) });

        // Other tests create instance policies concurrently, so the full export holds more than these two.
        expect(await exportedIds(await Policies.exportInstancePolicies())).toEqual(expect.arrayContaining([id, other]));
        expect(await exportedIds(await Policies.exportInstancePoliciesByIds({ body: [id] }))).toEqual([id]);
    });

    it('deleteInstancePolicy: removes a policy', async () => {
        const id = `test-delete-one-instance-policy-${randomId()}`;
        await Policies.createInstancePolicy({ body: policySource(id) });

        await Policies.deleteInstancePolicy({ id });

        await expectStatus(Policies.instancePolicy({ id }), 404);
    });

    it('deleteInstancePoliciesByIds: removes a policy', async () => {
        const id = `test-delete-instance-policy-${randomId()}`;
        await Policies.createInstancePolicy({ body: policySource(id) });

        await Policies.deleteInstancePoliciesByIds({ body: [id] });

        await expect(() => Policies.instancePolicy({ id })).rejects.toThrow();
    });
});

describe('PoliciesApi (namespace scope)', () => {
    it('createNamespacePolicy + namespacePolicy: creates and retrieves a policy', async () => {
        const ns = await createTestNamespace();
        const id = `test-namespace-policy-${randomId()}`;

        const created = await Policies.createNamespacePolicy({
            namespace: ns.id,
            body: policySource(id),
        });
        expect(created.id).toBe(id);

        const fetched = await Policies.namespacePolicy({ namespace: ns.id, id });
        expect(fetched.id).toBe(id);
    });

    it('searchNamespacePolicies: resolves the scope chain for a namespace', async () => {
        const ns = await createTestNamespace();
        const id = `test-search-namespace-policy-${randomId()}`;
        await Policies.createNamespacePolicy({ namespace: ns.id, body: policySource(id) });

        const results = await waitForPolicyInSearch(
            () => Policies.searchNamespacePolicies({ namespace: ns.id, page: 1, size: 100 }),
            id,
        );
        expect(results.some((p: any) => p.id === id)).toBeTruthy();
    });

    it('updateNamespacePolicy: updates the policy description', async () => {
        const ns = await createTestNamespace();
        const id = `test-update-namespace-policy-${randomId()}`;
        await Policies.createNamespacePolicy({ namespace: ns.id, body: policySource(id) });

        const updated = await Policies.updateNamespacePolicy({
            namespace: ns.id,
            id,
            body: policySource(id, { description: 'now requires a timeout' }),
        });
        expect(updated.description).toBe('now requires a timeout');
    });

    it('evaluateNamespacePolicy: dry-runs the policy against flows in the namespace', async () => {
        const ns = await createTestNamespace();
        const id = `test-evaluate-namespace-policy-${randomId()}`;
        await Policies.createNamespacePolicy({ namespace: ns.id, body: policySource(id) });

        const result = await Policies.evaluateNamespacePolicy({ namespace: ns.id, id, page: 1, size: 10 });
        expect(result).toBeDefined();
    });

    it('deleteNamespacePolicy: removes a policy', async () => {
        const ns = await createTestNamespace();
        const id = `test-delete-namespace-policy-${randomId()}`;
        await Policies.createNamespacePolicy({ namespace: ns.id, body: policySource(id) });

        await Policies.deleteNamespacePolicy({ namespace: ns.id, id });

        await expect(() => Policies.namespacePolicy({ namespace: ns.id, id })).rejects.toThrow();
    });

    it('validateNamespacePolicy: accepts a valid source and reports an invalid one', async () => {
        const ns = await createTestNamespace();
        const id = `test-validate-namespace-policy-${randomId()}`;

        const valid = await Policies.validateNamespacePolicy({ namespace: ns.id, body: policySource(id) });
        expect(valid.index).toBe(0);
        expect(valid.errors).toBeUndefined();

        const invalid = await Policies.validateNamespacePolicy({
            namespace: ns.id,
            body: policySource(id, { enforcement: INVALID_ENFORCEMENT }),
        });
        expect(invalid.index).toBe(0);
        expect(invalid.errors).toHaveLength(1);
        expect(invalid.errors?.[0].detail).toContain(INVALID_ENFORCEMENT);
    });

    it('exportNamespacePolicies + exportNamespacePoliciesByIds: exports a namespace\'s policies as YAML', async () => {
        const ns = await createTestNamespace();
        const [first, second] = [`test-export-ns-policy-a-${randomId()}`, `test-export-ns-policy-b-${randomId()}`];
        await Policies.createNamespacePolicy({ namespace: ns.id, body: policySource(first) });
        await Policies.createNamespacePolicy({ namespace: ns.id, body: policySource(second) });

        expect((await exportedIds(await Policies.exportNamespacePolicies({ namespace: ns.id }))).sort()).toEqual([first, second].sort());
        expect(await exportedIds(await Policies.exportNamespacePoliciesByIds({ namespace: ns.id, body: [second] }))).toEqual([second]);
    });

    it('deleteNamespacePoliciesByIds: removes only the given namespace-scope policies', async () => {
        const ns = await createTestNamespace();
        const [removed, kept] = [`test-delete-ns-policy-${randomId()}`, `test-keep-ns-policy-${randomId()}`];
        await Policies.createNamespacePolicy({ namespace: ns.id, body: policySource(removed) });
        await Policies.createNamespacePolicy({ namespace: ns.id, body: policySource(kept) });

        await Policies.deleteNamespacePoliciesByIds({ namespace: ns.id, body: [removed] });

        await expectStatus(Policies.namespacePolicy({ namespace: ns.id, id: removed }), 404);
        expect((await Policies.namespacePolicy({ namespace: ns.id, id: kept })).id).toBe(kept);
    });

    it('previewPolicies: reports a violation for a flow missing a required property', async () => {
        const ns = await createTestNamespace();
        const policyId = `test-preview-policy-${randomId()}`;
        await Policies.createNamespacePolicy({
            namespace: ns.id,
            body: policySource(policyId, { enforcement: 'ACTIVE' }),
        });

        const { flowBody } = getSimpleFlowAndId();
        const preview = await Flows.previewPolicies({ namespace: ns.id, source: flowBody });

        expect(preview).toBeDefined();
        expect(Array.isArray(preview.violations)).toBe(true);
        expect(preview.violations?.some(v => v.target === 'timeout')).toBeTruthy();
    });
});

describe('PoliciesApi (tenant scope)', () => {
    it('createTenantPolicy + tenantPolicy: creates and retrieves a policy', async () => {
        const id = `test-tenant-policy-${randomId()}`;
        const created = await Policies.createTenantPolicy({ body: policySource(id) });
        expect(created.id).toBe(id);

        const fetched = await Policies.tenantPolicy({ id });
        expect(fetched.id).toBe(id);
    });

    it('searchPolicies: finds a tenant-scope policy across scopes', async () => {
        const id = `test-search-policies-${randomId()}`;
        await Policies.createTenantPolicy({ body: policySource(id) });

        const results = await waitForPolicyInSearch(
            () => Policies.searchPolicies({ page: 1, size: 100 }),
            id,
        );
        expect(results.some((p: any) => p.id === id)).toBeTruthy();
    });

    it('exportTenantPolicies: exports every tenant-scope policy as YAML', async () => {
        const id = `test-export-policy-${randomId()}`;
        await Policies.createTenantPolicy({ body: policySource(id) });

        // The export is declared `format: binary`, so the SDK hands back a Blob.
        const exported = await asText(await Policies.exportTenantPolicies());
        expect(exported).toContain(id);
    });

    it('exportTenantPoliciesByIds: exports only the given tenant-scope policies as YAML', async () => {
        const [first, second] = [`test-export-by-ids-a-${randomId()}`, `test-export-by-ids-b-${randomId()}`];
        await Policies.createTenantPolicy({ body: policySource(first) });
        await Policies.createTenantPolicy({ body: policySource(second) });

        expect(await exportedIds(await Policies.exportTenantPoliciesByIds({ body: [first] }))).toEqual([first]);
    });

    it('validateTenantPolicy: accepts a valid source and reports an invalid one', async () => {
        const id = `test-validate-tenant-policy-${randomId()}`;

        const valid = await Policies.validateTenantPolicy({ body: policySource(id) });
        expect(valid.index).toBe(0);
        expect(valid.errors).toBeUndefined();

        const invalid = await Policies.validateTenantPolicy({ body: policySource(id, { enforcement: INVALID_ENFORCEMENT }) });
        expect(invalid.index).toBe(0);
        expect(invalid.errors).toHaveLength(1);
        expect(invalid.errors?.[0].detail).toContain(INVALID_ENFORCEMENT);
    });

    it('updateTenantPolicy: updates displayName and enforcement', async () => {
        const id = `test-update-tenant-policy-${randomId()}`;
        await Policies.createTenantPolicy({ body: policySource(id) });

        const updated = await Policies.updateTenantPolicy({
            id,
            body: policySource(id, { displayName: 'Updated tenant policy', enforcement: 'ACTIVE' }),
        });
        expect(updated.id).toBe(id);
        expect(updated.displayName).toBe('Updated tenant policy');
        expect(updated.enforcement).toBe('ACTIVE');

        const fetched = await Policies.tenantPolicy({ id });
        expect(fetched.displayName).toBe('Updated tenant policy');
        expect(fetched.enforcement).toBe('ACTIVE');
    });

    it('evaluateTenantPolicy: reports the flow of the tenant that misses a required property', async () => {
        // A fresh tenant holding a single flow, so the evaluation covers exactly that flow.
        const tenant = `test_policy_tenant_${randomId()}`;
        await TenantsAdmin.create({ id: tenant, name: tenant, deleted: false, type: 'DEFAULT' } as any);
        const { flowBody, flowId, flowNamespace } = getSimpleFlowAndId();
        await Flows.createFlow({ tenant, body: flowBody });
        const id = `test-evaluate-tenant-policy-${randomId()}`;
        await Policies.createTenantPolicy({ tenant, body: policySource(id) });

        const result = await Policies.evaluateTenantPolicy({ tenant, id, page: 1, size: 10 });
        expect(result.total).toBe(1);
        expect(result.counts).toEqual({ scanned: 1, mutated: 0, violating: 1, conflicting: 0 });
        expect(result.results).toHaveLength(1);
        const evaluated = result.results![0];
        expect(evaluated.resource).toEqual({ kind: 'FLOW', tenant, namespace: flowNamespace, id: flowId });
        expect(evaluated.status).toBe('VIOLATING');
        expect(evaluated.violations).toHaveLength(1);
        expect(evaluated.violations![0]).toMatchObject({ policyId: id, target: 'timeout', message: 'timeout is required' });
    });

    it('deleteTenantPolicy: removes a tenant-scope policy', async () => {
        const id = `test-delete-one-tenant-policy-${randomId()}`;
        await Policies.createTenantPolicy({ body: policySource(id) });

        await Policies.deleteTenantPolicy({ id });

        await expectStatus(Policies.tenantPolicy({ id }), 404);
    });

    it('importPolicies: imports a policy from a YAML document', async () => {
        const id = `test-import-policy-${randomId()}`;
        const yaml = `id: ${id}\nscope: TENANT\nenforcement: EVALUATE\nrules:\n  - type: io.kestra.plugin.ee.rules.Require\n    on: FLOW\n    errorMessage: timeout is required\n    properties: [timeout]\n`;
        const fileUpload = new File([yaml], 'policies.yml', { type: 'application/x-yaml' });

        await Policies.importPolicies({ fileUpload });

        const fetched = await Policies.tenantPolicy({ id });
        expect(fetched.id).toBe(id);
    });

    it('deleteTenantPoliciesByIds: removes tenant-scope policies', async () => {
        const id = `test-delete-tenant-policy-${randomId()}`;
        await Policies.createTenantPolicy({ body: policySource(id) });

        await Policies.deleteTenantPoliciesByIds({ body: [id] });

        await expect(() => Policies.tenantPolicy({ id })).rejects.toThrow();
    });
});
