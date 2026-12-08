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
    const source = logFlowYaml(flowId, namespace);
    const flow = await Flows.createFlow({ body: source });
    expect(flow.revision).toBe(1);
    return { namespace, flowId, source };
}

/**
 * The target as read back: create answers timestamps in nanoseconds, while a stored
 * target comes back truncated to microseconds.
 */
function asStored<T extends { createdAt?: string; updatedAt?: string }>(target: T): T {
    const micros = (t?: string) => t?.replace(/(\.\d{6})\d+Z$/, '$1Z');
    return { ...target, createdAt: micros(target.createdAt), updatedAt: micros(target.updatedAt) };
}

const UNREACHABLE_HOST = 'unreachable.invalid';

/** A SERVER-mode target pointing at a host that does not resolve. */
function unreachableTarget(): ApiCreatePromotionTargetRequest {
    return {
        name: `sdk-promo-${randomId()}`,
        description: 'created by PromoteApi.spec.ts',
        url: `https://${UNREACHABLE_HOST}`,
        targetTenant: 'production',
        connectionMode: 'SERVER',
        apiToken: 'sdk-test-token',
    };
}

describe('PromoteApi (promotion targets)', () => {
    it('testPromotionTarget: reports an unreachable target as a failed connection', async () => {
        const result = await Promote.testPromotionTarget(unreachableTarget());
        expect(result.success).toBe(false);
        expect(result.message).toContain(UNREACHABLE_HOST);
    });

    it('createPromotionTarget + promotionTarget + listPromotionTargets + updatePromotionTarget + deletePromotionTarget: manages a target', async () => {
        const request = unreachableTarget();
        const created = await Promote.createPromotionTarget(request);
        const id = created.id ?? '';
        // The API token is stored encrypted and never returned.
        expect(created).toMatchObject({
            name: request.name,
            description: request.description,
            url: request.url,
            targetTenant: 'production',
            connectionMode: 'SERVER',
            disabled: false,
            gate: false,
        });
        expect(created).not.toHaveProperty('apiToken');

        expect(await Promote.promotionTarget({ id })).toEqual(asStored(created));

        const listed = await Promote.listPromotionTargets({ page: 1, size: 1000 });
        expect(listed.results.find(t => t.id === id)).toEqual(asStored(created));

        const updated = await Promote.updatePromotionTarget({
            id,
            name: request.name,
            url: `https://staging.${UNREACHABLE_HOST}`,
            targetTenant: 'staging',
            connectionMode: 'SERVER',
            disabled: true,
            gate: true,
        });
        expect(updated).toMatchObject({
            id,
            name: request.name,
            url: `https://staging.${UNREACHABLE_HOST}`,
            targetTenant: 'staging',
            connectionMode: 'SERVER',
            disabled: true,
            gate: true,
        });
        expect(await Promote.promotionTarget({ id })).toEqual(asStored(updated));

        await Promote.deletePromotionTarget({ id });
        await expectStatus(Promote.promotionTarget({ id }), 404);
    });

    it('testSavedPromotionTarget: reports an unreachable saved target as a failed connection', async () => {
        const created = await Promote.createPromotionTarget(unreachableTarget());

        const result = await Promote.testSavedPromotionTarget({ id: created.id ?? '' });
        expect(result.success).toBe(false);
        expect(result.message).toContain(UNREACHABLE_HOST);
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
        const { namespace, flowId, source } = await createFlow();

        const promoted = await Promote.promote({
            namespace,
            id: flowId,
            sourceRevision: 1,
            targets: [{ id: targetId }],
            confirmed: true,
        });
        expect(promoted.results).toHaveLength(1);
        const result = promoted.results![0];
        expect(result.error).toBeUndefined();
        expect(result).toMatchObject({
            targetId,
            success: true,
            needsConfirmation: false,
            state: 'SUCCESS',
            resultingTargetRevision: 1,
        });
        expect(result.promotionId).toBeTypeOf('string');

        const history = await Promote.listPromotions({ namespace, id: flowId, page: 1, size: 10 });
        expect(history.total).toBe(1);
        expect(history.results).toHaveLength(1);
        const promotion = history.results[0];
        expect(promotion).toMatchObject({
            targetId,
            sourceRevision: 1,
            resultingTargetRevision: 1,
            mode: 'SERVER',
            gateOutcome: 'NONE',
            state: 'SUCCESS',
        });

        const diff = await Promote.promoteDiff({ namespace, id: flowId, auditId: promotion.auditId ?? '' });
        expect(diff).toMatchObject({
            namespace,
            flowId,
            targetId,
            mode: 'SERVER',
            sourceRevision: 1,
            sourceSource: source,
            targetSource: source,
        });
        // The flow did not exist on the target before this promote, so there is no prior target revision.
        expect(diff.targetRevision).toBeUndefined();
    });

    it('promoteByIds + targetFlowHashes + targetFlowSource: promotes by id, then reads the copy on the target', async () => {
        const { namespace, flowId, source } = await createFlow();

        const promoted = await Promote.promoteByIds({
            flows: [{ namespace, id: flowId }],
            targetIds: [targetId],
            confirmed: true,
        });
        expect(promoted.results).toHaveLength(1);
        const flowResult = promoted.results![0];
        expect(flowResult).toMatchObject({ namespace, flowId, sourceRevision: 1 });
        expect(flowResult.error).toBeUndefined();
        expect(flowResult.results).toHaveLength(1);
        expect(flowResult.results![0]).toMatchObject({ targetId, success: true, state: 'SUCCESS', resultingTargetRevision: 1 });

        // A flow that was never promoted gets no hash.
        const missingFlowId = randomId();
        const hashes = await Promote.targetFlowHashes({
            id: targetId,
            flows: [{ namespace, flowId }, { namespace, flowId: missingFlowId }],
        });
        expect(hashes.results).toHaveLength(2);
        const [promotedHash, missingHash] = hashes.results!;
        expect(promotedHash).toMatchObject({ namespace, flowId, revision: 1 });
        expect(promotedHash.hash).toMatch(/^[0-9a-f]+$/);
        expect(missingHash).toMatchObject({ namespace, flowId: missingFlowId });
        expect(missingHash.hash).toBeUndefined();

        const copy = await Promote.targetFlowSource({ id: targetId, namespace, flowId });
        expect(copy).toEqual({ namespace, flowId, source, revision: 1 });
    });

    it('reportPromote: records a CLIENT-mode promote in the flow history', async () => {
        const { namespace, flowId } = await createFlow();
        const clientTarget = await Promote.createPromotionTarget({
            name: `sdk-client-${randomId()}`,
            url: `https://client.${UNREACHABLE_HOST}`,
            targetTenant: 'production',
            connectionMode: 'CLIENT',
        });
        const promotionId = randomId();

        await Promote.reportPromote({
            namespace,
            id: flowId,
            promotionId,
            targetId: clientTarget.id ?? '',
            sourceRevision: 1,
            targetRevision: 3,
            resultingTargetRevision: 4,
            gateOutcome: 'NONE',
            state: 'SUCCESS',
        });

        const history = await Promote.listPromotions({ namespace, id: flowId, page: 1, size: 10 });
        expect(history.total).toBe(1);
        expect(history.results[0]).toMatchObject({
            targetId: clientTarget.id,
            mode: 'CLIENT',
            sourceRevision: 1,
            targetRevision: 3,
            resultingTargetRevision: 4,
            gateOutcome: 'NONE',
            state: 'SUCCESS',
        });
    });
});
