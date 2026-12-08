import { describe, it, expect } from 'vitest';
import { randomId } from './_utils.js';
import * as Auths from '@kestra-io/kestra-sdk/auths';
import type { CreateApiTokenRequest } from '@kestra-io/kestra-sdk';

describe('AuthsApi', () => {
    it('currentUser: returns the authenticated user', async () => {
        const result = await Auths.currentUser();
        expect(result).toBeDefined();
        expect((result as any).profile?.email ?? (result as any).email ?? (result as any).username).toBeDefined();
    });

    it('listApiTokensForCurrentUser: lists API tokens for the current user', async () => {
        const result = await Auths.listApiTokensForCurrentUser();
        expect(result).toBeDefined();
        expect(Array.isArray((result as any).results ?? result)).toBe(true);
    });

    it('createApiTokenForCurrentUser: creates an API token', async () => {
        const req: CreateApiTokenRequest = {
            name: `test-token-${randomId()}`,
            description: 'test token',
        };
        const result = await Auths.createApiTokenForCurrentUser(req);
        expect(result).toBeDefined();
        expect((result as any).fullToken ?? (result as any).id).toBeDefined();
    });

    it('deleteApiTokenForCurrentUser: deletes an API token', async () => {
        const req: CreateApiTokenRequest = {
            name: `to-delete-${randomId()}`,
        };
        const created = await Auths.createApiTokenForCurrentUser(req);
        const tokenId = (created as any).id;

        await Auths.deleteApiTokenForCurrentUser({ tokenId });
    });

    it('validatePassword: accepts a password that meets the policy', async () => {
        // A valid password answers 200 with an empty body, which the client hands back unparsed.
        const result = await Auths.validatePassword({ body: 'Valid!Passw0rd' });
        expect(await new Response(result as unknown as ReadableStream).text()).toBe('');
    });

    it('validatePassword: rejects a password that misses the policy', async () => {
        await expect(Auths.validatePassword({ body: 'short' })).rejects.toThrow();
    });

    it('index: returns auth index info', async () => {
        const result = await Auths.index();
        expect(result).toBeDefined();
    });
});
