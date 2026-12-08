import { describe, it, expect } from 'vitest';
import { randomId } from './_utils.js';
import * as ScimGroups from '@kestra-io/kestra-sdk/scim-groups';
import * as SecurityIntegrations from '@kestra-io/kestra-sdk/security-integrations';

const GROUP_SCHEMA = 'urn:ietf:params:scim:schemas:core:2.0:Group';
const LIST_RESPONSE_SCHEMA = 'urn:ietf:params:scim:api:messages:2.0:ListResponse';
const PATCH_OP_SCHEMA = 'urn:ietf:params:scim:api:messages:2.0:PatchOp';
const SEARCH_REQUEST_SCHEMA = 'urn:ietf:params:scim:api:messages:2.0:SearchRequest';

// The generated types model the SCIM documents loosely (every response is a bare
// `ScimResource`, the PATCH body is not the RFC 7644 `Operations` shape), so the
// tests describe the wire format they assert on.
interface ScimGroupDoc {
    schemas: string[];
    id: string;
    displayName: string;
    externalId?: string;
    meta?: { resourceType?: string };
}

interface ScimListResponse<T> {
    schemas: string[];
    totalResults: number;
    Resources?: T[];
}

async function createScimIntegration(): Promise<string> {
    const result = await SecurityIntegrations.createSecurityIntegration({
        name: `scim-grp-int-${randomId()}`,
        type: 'SCIM',
        description: 'Test SCIM integration for groups',
    });
    return (result as any).id;
}

async function createGroup(integration: string, displayName: string, externalId: string): Promise<ScimGroupDoc> {
    return (await ScimGroups.createSCIMResourceByIdGroups({
        integration,
        schemas: [GROUP_SCHEMA],
        displayName,
        externalId,
    } as any)) as unknown as ScimGroupDoc;
}

describe('ScimGroupsApi', () => {
    it('createSCIMResourceByIdGroups: provisions a group from its SCIM document', async () => {
        const integration = await createScimIntegration();
        const displayName = `scim-group-${randomId()}`;

        const created = await createGroup(integration, displayName, 'ext-create');

        expect(created.id).toMatch(/^\w+$/);
        expect(created.displayName).toBe(displayName);
        expect(created.externalId).toBe('ext-create');
        expect(created.schemas).toEqual([GROUP_SCHEMA]);
        expect(created.meta?.resourceType).toBe('Group');
    });

    it('sCIMResourceByIdGroups: returns the group that was provisioned', async () => {
        const integration = await createScimIntegration();
        const displayName = `scim-group-${randomId()}`;
        const created = await createGroup(integration, displayName, 'ext-get');

        const fetched = (await ScimGroups.sCIMResourceByIdGroups({ integration, id: created.id })) as unknown as ScimGroupDoc;

        expect(fetched.id).toBe(created.id);
        expect(fetched.displayName).toBe(displayName);
        expect(fetched.externalId).toBe('ext-get');
        expect(fetched.meta?.resourceType).toBe('Group');
    });

    it('queryGroups: filters the groups by display name', async () => {
        const integration = await createScimIntegration();
        const displayName = `scim-group-${randomId()}`;
        const created = await createGroup(integration, displayName, 'ext-query');

        const result = (await ScimGroups.queryGroups({
            integration,
            filter: `displayName eq "${displayName}"`,
        })) as unknown as ScimListResponse<ScimGroupDoc>;

        expect(result.schemas).toEqual([LIST_RESPONSE_SCHEMA]);
        expect(result.totalResults).toBe(1);
        expect(result.Resources?.map(g => [g.id, g.displayName])).toEqual([[created.id, displayName]]);
    });

    it('queryGroups: returns no group for a display name nobody has', async () => {
        const integration = await createScimIntegration();

        const result = (await ScimGroups.queryGroups({
            integration,
            filter: `displayName eq "missing-${randomId()}"`,
        })) as unknown as ScimListResponse<ScimGroupDoc>;

        expect(result.schemas).toEqual([LIST_RESPONSE_SCHEMA]);
        expect(result.totalResults).toBe(0);
    });

    it('findGroups: searches the groups by display name with a search request', async () => {
        const integration = await createScimIntegration();
        const displayName = `scim-group-${randomId()}`;
        const created = await createGroup(integration, displayName, 'ext-find');

        const result = (await ScimGroups.findGroups({
            integration,
            schemas: [SEARCH_REQUEST_SCHEMA],
            filter: `displayName eq "${displayName}"`,
        } as any)) as unknown as ScimListResponse<ScimGroupDoc>;

        expect(result.schemas).toEqual([LIST_RESPONSE_SCHEMA]);
        expect(result.totalResults).toBe(1);
        expect(result.Resources?.map(g => [g.id, g.displayName])).toEqual([[created.id, displayName]]);
    });

    it('updateGroups: replaces the display name of a group', async () => {
        const integration = await createScimIntegration();
        const created = await createGroup(integration, `scim-group-${randomId()}`, 'ext-put');
        const renamed = `scim-group-renamed-${randomId()}`;

        const updated = (await ScimGroups.updateGroups({
            integration,
            id: created.id,
            schemas: [GROUP_SCHEMA],
            displayName: renamed,
            externalId: 'ext-put',
        } as any)) as unknown as ScimGroupDoc;

        expect(updated.id).toBe(created.id);
        expect(updated.displayName).toBe(renamed);
        expect(updated.externalId).toBe('ext-put');

        const fetched = (await ScimGroups.sCIMResourceByIdGroups({ integration, id: created.id })) as unknown as ScimGroupDoc;
        expect(fetched.displayName).toBe(renamed);
    });

    it('patchGroups: replaces the display name with a PatchOp', async () => {
        const integration = await createScimIntegration();
        const created = await createGroup(integration, `scim-group-${randomId()}`, 'ext-patch');
        const patchedName = `scim-group-patched-${randomId()}`;

        const patched = (await ScimGroups.patchGroups({
            integration,
            id: created.id,
            schemas: [PATCH_OP_SCHEMA],
            Operations: [{ op: 'replace', path: 'displayName', value: patchedName }],
        } as any)) as unknown as ScimGroupDoc;

        expect(patched.id).toBe(created.id);
        expect(patched.displayName).toBe(patchedName);

        const fetched = (await ScimGroups.sCIMResourceByIdGroups({ integration, id: created.id })) as unknown as ScimGroupDoc;
        expect(fetched.displayName).toBe(patchedName);
    });

    it('deleteGroups: removes the group so it can no longer be fetched', async () => {
        const integration = await createScimIntegration();
        const displayName = `scim-group-${randomId()}`;
        const created = await createGroup(integration, displayName, 'ext-delete');

        await ScimGroups.deleteGroups({ integration, id: created.id });

        await expect(ScimGroups.sCIMResourceByIdGroups({ integration, id: created.id })).rejects.toThrow();
        const result = (await ScimGroups.queryGroups({
            integration,
            filter: `displayName eq "${displayName}"`,
        })) as unknown as ScimListResponse<ScimGroupDoc>;
        expect(result.totalResults).toBe(0);
    });
});
