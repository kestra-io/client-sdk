import { describe, it, expect } from 'vitest';
import { randomId } from './_utils.js';
import * as ScimUsers from '@kestra-io/kestra-sdk/scim-users';
import * as SecurityIntegrations from '@kestra-io/kestra-sdk/security-integrations';

const USER_SCHEMA = 'urn:ietf:params:scim:schemas:core:2.0:User';
const LIST_RESPONSE_SCHEMA = 'urn:ietf:params:scim:api:messages:2.0:ListResponse';
const PATCH_OP_SCHEMA = 'urn:ietf:params:scim:api:messages:2.0:PatchOp';
const SEARCH_REQUEST_SCHEMA = 'urn:ietf:params:scim:api:messages:2.0:SearchRequest';

// The generated types model the SCIM documents loosely (every response is a bare
// `ScimResource`, the PATCH body is not the RFC 7644 `Operations` shape), so the
// tests describe the wire format they assert on.
interface ScimUserDoc {
    schemas: string[];
    id: string;
    userName: string;
    active: boolean;
    externalId?: string;
    name?: { givenName?: string; familyName?: string };
    emails?: { value: string; type?: string; primary?: boolean }[];
    meta?: { resourceType?: string };
}

interface ScimListResponse<T> {
    schemas: string[];
    totalResults: number;
    Resources?: T[];
}

async function createScimIntegration(): Promise<string> {
    const result = await SecurityIntegrations.createSecurityIntegration({
        name: `scim-usr-int-${randomId()}`,
        type: 'SCIM',
        description: 'Test SCIM integration for users',
    });
    return (result as any).id;
}

function userDocument(email: string, familyName: string, active = true) {
    return {
        schemas: [USER_SCHEMA],
        userName: email,
        externalId: `ext-${email}`,
        active,
        name: { givenName: 'Scim', familyName },
        emails: [{ type: 'work', value: email, primary: true }],
    };
}

async function createUser(integration: string, email: string): Promise<ScimUserDoc> {
    return (await ScimUsers.createSCIMResourceByIdUsers({
        integration,
        ...userDocument(email, 'Created'),
    } as any)) as unknown as ScimUserDoc;
}

function scimEmail() {
    return `scim-user-${randomId()}@kestra.io`;
}

describe('ScimUsersApi', () => {
    it('createSCIMResourceByIdUsers: provisions a user from its SCIM document', async () => {
        const integration = await createScimIntegration();
        const email = scimEmail();

        const created = await createUser(integration, email);

        expect(created.id).toMatch(/^\w+$/);
        expect(created.schemas).toEqual([USER_SCHEMA]);
        expect(created.userName).toBe(email);
        expect(created.externalId).toBe(`ext-${email}`);
        expect(created.active).toBe(true);
        expect([created.name?.givenName, created.name?.familyName]).toEqual(['Scim', 'Created']);
        expect(created.emails?.map(e => [e.value, e.type, e.primary])).toEqual([[email, 'work', true]]);
        expect(created.meta?.resourceType).toBe('User');
    });

    it('sCIMResourceByIdUsers: returns the user that was provisioned', async () => {
        const integration = await createScimIntegration();
        const email = scimEmail();
        const created = await createUser(integration, email);

        const fetched = (await ScimUsers.sCIMResourceByIdUsers({ integration, id: created.id })) as unknown as ScimUserDoc;

        expect(fetched.id).toBe(created.id);
        expect(fetched.userName).toBe(email);
        expect(fetched.active).toBe(true);
        expect([fetched.name?.givenName, fetched.name?.familyName]).toEqual(['Scim', 'Created']);
        expect(fetched.emails?.map(e => [e.value, e.type, e.primary])).toEqual([[email, 'work', true]]);
    });

    it('queryUsers: filters the users by user name', async () => {
        const integration = await createScimIntegration();
        const email = scimEmail();
        const created = await createUser(integration, email);

        const result = (await ScimUsers.queryUsers({
            integration,
            filter: `userName eq "${email}"`,
        })) as unknown as ScimListResponse<ScimUserDoc>;

        expect(result.schemas).toEqual([LIST_RESPONSE_SCHEMA]);
        expect(result.totalResults).toBe(1);
        expect(result.Resources?.map(u => [u.id, u.userName])).toEqual([[created.id, email]]);
    });

    it('queryUsers: returns no user for a user name nobody has', async () => {
        const integration = await createScimIntegration();

        const result = (await ScimUsers.queryUsers({
            integration,
            filter: `userName eq "${scimEmail()}"`,
        })) as unknown as ScimListResponse<ScimUserDoc>;

        expect(result.schemas).toEqual([LIST_RESPONSE_SCHEMA]);
        expect(result.totalResults).toBe(0);
    });

    it('findUsers: searches the users by user name with a search request', async () => {
        const integration = await createScimIntegration();
        const email = scimEmail();
        const created = await createUser(integration, email);

        const result = (await ScimUsers.findUsers({
            integration,
            schemas: [SEARCH_REQUEST_SCHEMA],
            filter: `userName eq "${email}"`,
        } as any)) as unknown as ScimListResponse<ScimUserDoc>;

        expect(result.schemas).toEqual([LIST_RESPONSE_SCHEMA]);
        expect(result.totalResults).toBe(1);
        expect(result.Resources?.map(u => [u.id, u.userName])).toEqual([[created.id, email]]);
    });

    it('updateUsers: replaces the name of a user', async () => {
        const integration = await createScimIntegration();
        const email = scimEmail();
        const created = await createUser(integration, email);

        const updated = (await ScimUsers.updateUsers({
            integration,
            id: created.id,
            ...userDocument(email, 'Updated'),
        } as any)) as unknown as ScimUserDoc;

        expect(updated.id).toBe(created.id);
        expect(updated.userName).toBe(email);
        expect([updated.name?.givenName, updated.name?.familyName]).toEqual(['Scim', 'Updated']);

        const fetched = (await ScimUsers.sCIMResourceByIdUsers({ integration, id: created.id })) as unknown as ScimUserDoc;
        expect([fetched.name?.givenName, fetched.name?.familyName]).toEqual(['Scim', 'Updated']);
    });

    it('patchUsers: deactivates a user with a PatchOp', async () => {
        const integration = await createScimIntegration();
        const created = await createUser(integration, scimEmail());

        const patched = (await ScimUsers.patchUsers({
            integration,
            id: created.id,
            schemas: [PATCH_OP_SCHEMA],
            Operations: [{ op: 'replace', path: 'active', value: false }],
        } as any)) as unknown as ScimUserDoc;

        expect(patched.id).toBe(created.id);
        expect(patched.active).toBe(false);

        const fetched = (await ScimUsers.sCIMResourceByIdUsers({ integration, id: created.id })) as unknown as ScimUserDoc;
        expect(fetched.active).toBe(false);
    });

    it('deleteUsers: removes the user so it can no longer be fetched', async () => {
        const integration = await createScimIntegration();
        const email = scimEmail();
        const created = await createUser(integration, email);

        await ScimUsers.deleteUsers({ integration, id: created.id });

        await expect(ScimUsers.sCIMResourceByIdUsers({ integration, id: created.id })).rejects.toThrow();
        const result = (await ScimUsers.queryUsers({
            integration,
            filter: `userName eq "${email}"`,
        })) as unknown as ScimListResponse<ScimUserDoc>;
        expect(result.totalResults).toBe(0);
    });
});
