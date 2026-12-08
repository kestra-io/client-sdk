// PromoteApi.spec.ts — promotion targets and flow promotion.
//
// A SERVER-mode target is a remote Kestra the server calls with an API token. The
// test instance has no second Kestra, so the "remote" is the instance itself, seen
// from inside its container (`http://localhost:8080`), with a fresh tenant as the
// target tenant: promoting then copies a flow from the test tenant into that tenant.
import { describe, it, expect, beforeAll } from 'vitest';
import { randomId, expectStatus } from './_utils.js';
import * as Promote from '@kestra-io/kestra-sdk/promote';
import * as Flows from '@kestra-io/kestra-sdk/flows';
import * as Auths from '@kestra-io/kestra-sdk/auths';
import * as TenantsAdmin from '@kestra-io/kestra-sdk/tenants-admin';
import type { ApiCreatePromotionTargetRequest } from '@kestra-io/kestra-sdk';

// The server's own address from inside the Kestra container (docker-compose-ci.yml maps it to 9903).
const SELF_URL = 'http://localhost:8080';

function logFlowYaml(id: string, ns: string): string {
    return `id: ${id}
namespace: ${ns}

tasks:
  - id: hello
    type: io.kestra.plugin.core.log.Log
    message: Hello World!
`;
}

async function createFlow() {
    const namespace = `promote.test.${randomId()}`;
    const flowId = randomId();
    const flow = await Flows.createFlow({ body: logFlowYaml(flowId, namespace) });
    return { namespace, flowId, revision: flow.revision ?? 1 };
}

/** A SERVER-mode target pointing at a host that does not resolve. */
function unreachableTarget(): ApiCreatePromotionTargetRequest {
    return {
        name: `sdk-promo-${randomId()}`,
        url: 'https://unreachable.invalid',
        targetTenant: 'production',
        connectionMode: 'SERVER',
        apiToken: 'sdk-test-token',
    };
}

describe('PromoteApi (promotion targets)', () => {
    it('testPromotionTarget: reports an unreachable target as a failed connection', async () => {
        const result = await Promote.testPromotionTarget(unreachableTarget());
        expect(result.success).toBe(false);
    });

    it('createPromotionTarget + promotionTarget + listPromotionTargets + updatePromotionTarget + deletePromotionTarget: manages a target', async () => {
        const created = await Promote.createPromotionTarget(unreachableTarget());
        const id = created.id ?? '';
        expect(id).toBeTruthy();
        expect(created.url).toBe('https://unreachable.invalid');
        expect(created.connectionMode).toBe('SERVER');

        const fetched = await Promote.promotionTarget({ id });
        expect(fetched.name).toBe(created.name);

        const listed = await Promote.listPromotionTargets({ page: 1, size: 1000 });
        expect(listed.results.some(t => t.id === id)).toBe(true);

        const updated = await Promote.updatePromotionTarget({
            id,
            name: created.name ?? '',
            url: 'https://staging.unreachable.invalid',
            targetTenant: 'production',
            connectionMode: 'SERVER',
            disabled: true,
        });
        expect(updated.url).toBe('https://staging.unreachable.invalid');
        expect(updated.disabled).toBe(true);

        await Promote.deletePromotionTarget({ id });
        await expectStatus(Promote.promotionTarget({ id }), 404);
    });

    it('testSavedPromotionTarget: reports an unreachable saved target as a failed connection', async () => {
        const created = await Promote.createPromotionTarget(unreachableTarget());

        const result = await Promote.testSavedPromotionTarget({ id: created.id ?? '' });
        expect(result.success).toBe(false);
    });
});

describe('PromoteApi (promoting to the instance itself)', () => {
    let targetId = '';
    let targetTenant = '';

    beforeAll(async () => {
        targetTenant = `promote_target_${randomId()}`;
        await TenantsAdmin.create({ id: targetTenant, name: targetTenant, deleted: false, type: 'DEFAULT' } as any);

        const token = await Auths.createApiTokenForCurrentUser({ name: `promote-${randomId()}` });
        const target = await Promote.createPromotionTarget({
            name: `sdk-self-${randomId()}`,
            url: SELF_URL,
            targetTenant,
            connectionMode: 'SERVER',
            apiToken: (token as any).fullToken,
        });
        targetId = target.id ?? '';
    });

    it('testSavedPromotionTarget: connects to the instance itself', async () => {
        const result = await Promote.testSavedPromotionTarget({ id: targetId });
        expect(result.success, result.message).toBe(true);
    });

    it('promote + listPromotions + promoteDiff: promotes a flow, then reads its history and diff', async () => {
        const { namespace, flowId, revision } = await createFlow();

        const promoted = await Promote.promote({
            namespace,
            id: flowId,
            sourceRevision: revision,
            targets: [{ id: targetId }],
            confirmed: true,
        });
        const result = promoted.results?.[0];
        expect(result?.targetId).toBe(targetId);
        expect(result?.success, result?.error).toBe(true);
        expect(result?.state).toBe('SUCCESS');

        const history = await Promote.listPromotions({ namespace, id: flowId, page: 1, size: 10 });
        expect(history.total).toBe(1);
        const promotion = history.results[0];
        expect(promotion.targetId).toBe(targetId);
        expect(promotion.state).toBe('SUCCESS');

        const diff = await Promote.promoteDiff({ namespace, id: flowId, auditId: promotion.auditId ?? '' });
        expect(diff.flowId).toBe(flowId);
        expect(diff.targetId).toBe(targetId);
        expect(diff.sourceSource).toContain(`id: ${flowId}`);
    });

    it('promoteByIds + targetFlowHashes + targetFlowSource: promotes by id, then reads the copy on the target', async () => {
        const { namespace, flowId } = await createFlow();

        const promoted = await Promote.promoteByIds({
            flows: [{ namespace, id: flowId }],
            targetIds: [targetId],
            confirmed: true,
        });
        expect(promoted.results).toHaveLength(1);

        const hashes = await Promote.targetFlowHashes({ id: targetId, flows: [{ namespace, flowId }] });
        expect(hashes.results?.[0]?.flowId).toBe(flowId);
        expect(hashes.results?.[0]?.hash).toBeTruthy();

        const source = await Promote.targetFlowSource({ id: targetId, namespace, flowId });
        expect(source.flowId).toBe(flowId);
        expect(source.source).toContain(`id: ${flowId}`);
    });

    it('reportPromote: records a CLIENT-mode promote in the flow history', async () => {
        const { namespace, flowId, revision } = await createFlow();
        const clientTarget = await Promote.createPromotionTarget({
            name: `sdk-client-${randomId()}`,
            url: 'https://client.unreachable.invalid',
            targetTenant: 'production',
            connectionMode: 'CLIENT',
        });

        await Promote.reportPromote({
            namespace,
            id: flowId,
            promotionId: randomId(),
            targetId: clientTarget.id ?? '',
            sourceRevision: revision,
            resultingTargetRevision: 1,
            gateOutcome: 'NONE',
            state: 'SUCCESS',
        });

        const history = await Promote.listPromotions({ namespace, id: flowId, page: 1, size: 10 });
        expect(history.results.some(p => p.targetId === clientTarget.id && p.mode === 'CLIENT')).toBe(true);
    });
});
