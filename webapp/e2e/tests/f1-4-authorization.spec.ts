import { execFileSync } from 'node:child_process';
import { resolve } from 'node:path';
import { fileURLToPath } from 'node:url';
import { readFileSync } from 'node:fs';
import { expect, test, type Page } from '@playwright/test';

type R2E2EConfig = { apiBaseUrl: string; };
const config = JSON.parse(
	readFileSync(new URL('../../../scripts/r2-e2e/config.json', import.meta.url), 'utf8')
) as R2E2EConfig;
const apiBase = process.env.R2_E2E_API_URL ?? config.apiBaseUrl;
const repoRoot = resolve(fileURLToPath(new URL('../../..', import.meta.url)));

async function login(page: Page, username: string) {
	await page.goto('/login', { waitUntil: 'domcontentloaded' });
	await expect(page.locator('html')).toHaveAttribute('data-app-state', 'ready');
	await page.locator('#login-username').fill(username);
	await page.locator('#login-password').fill('admin');
	const submit = page.getByRole('main').getByRole('button');
	await expect(submit).toHaveCount(1);
	await submit.click();
	await expect(page.locator('.shell')).toBeVisible({ timeout: 15_000 });
	await expect(page.locator('html')).toHaveAttribute('data-app-state', 'ready');
}


async function setWarehouseGrant(enabled: boolean) {
	const composeFile = resolve(repoRoot, 'docker-compose.r2-e2e.yml');
	const statement = enabled
		? "INSERT INTO user_page_permissions (user_id, page_key) SELECT user_id, 'warehouses' FROM users WHERE username = 'r2_approvals_limited' ON CONFLICT DO NOTHING;"
		: "DELETE FROM user_page_permissions WHERE user_id = (SELECT user_id FROM users WHERE username = 'r2_approvals_limited') AND page_key = 'warehouses';";
	execFileSync('docker', [
		'compose', '-f', composeFile, '-p', 'smart-wms-r2-e2e',
		'exec', '-T', 'db', 'psql', '-v', 'ON_ERROR_STOP=1',
		'-U', 'sentry', '-d', 'sentry_test', '-c', statement
	], { cwd: repoRoot, stdio: 'pipe', timeout: 15_000 });
}

async function setAdjustmentsGrant(enabled: boolean) {
	const composeFile = resolve(repoRoot, 'docker-compose.r2-e2e.yml');
	const statement = enabled
		? "INSERT INTO user_page_permissions (user_id, page_key) SELECT user_id, 'adjustments' FROM users WHERE username = 'r2_approver' ON CONFLICT DO NOTHING;"
		: "DELETE FROM user_page_permissions WHERE user_id = (SELECT user_id FROM users WHERE username = 'r2_approver') AND page_key = 'adjustments';";
	execFileSync('docker', [
		'compose', '-f', composeFile, '-p', 'smart-wms-r2-e2e',
		'exec', '-T', 'db', 'psql', '-v', 'ON_ERROR_STOP=1',
		'-U', 'sentry', '-d', 'sentry_test', '-c', statement
	], { cwd: repoRoot, stdio: 'pipe', timeout: 15_000 });
}

test.describe('F1.4 — autorización de aprobaciones de conteo', () => {
	test('USER con count-approvals pero sin adjustments no carga ni aprueba ajustes', async ({ page }) => {
		await login(page, 'r2_approvals_limited');

		let pendingReads = 0;
		page.on('request', (request) => {
			if (request.url().includes('/api/admin/adjustments/pending')) pendingReads += 1;
		});

		await page.goto('/management/count-approvals', { waitUntil: 'domcontentloaded' });
		await expect(page.locator('.page-header h1')).toBeVisible();
		await expect(page.getByRole('alert')).toBeVisible();
		await expect(page.locator('.decision-actions button')).toHaveCount(0);
		expect(pendingReads).toBe(0);

		// UI denial is not the security boundary: Flask must independently deny
		// the protected read and the approval mutation for this same cookie.
		const serverDenials = await page.evaluate(async () => {
			const pending = await fetch('/api/admin/adjustments/pending?page=1&per_page=200', {
				credentials: 'include',
				cache: 'no-store'
			});
			const csrfCookie = document.cookie.match(/(?:^|;\s*)sentry_csrf=([^;]+)/);
			const csrfToken = csrfCookie ? decodeURIComponent(csrfCookie[1]) : null;
			const review = await fetch('/api/admin/adjustments/review', {
				method: 'POST',
				credentials: 'include',
				headers: {
					'Content-Type': 'application/json',
					...(csrfToken ? { 'X-CSRF-Token': csrfToken } : {})
				},
				body: JSON.stringify({
					decisions: [{ adjustment_id: 999999, action: 'approve' }]
				})
			});
			return { pending: pending.status, review: review.status, csrfPresent: Boolean(csrfToken) };
		});
		expect(serverDenials).toEqual({ pending: 403, review: 403, csrfPresent: true });
	});

	test('la revocación de adjustments se aplica al revalidar /me y bloquea la pantalla', async ({ page }) => {
		// The isolated DB survives repeated Playwright runs. Restore the
		// fixture precondition so a previous revocation cannot poison this run.
		await setAdjustmentsGrant(true);
		await login(page, 'r2_approver');
		await page.goto('/management/count-approvals', { waitUntil: 'domcontentloaded' });
		await expect(page.locator('.page-header h1')).toBeVisible();
		await expect(page.getByRole('alert')).toHaveCount(0);

		await setAdjustmentsGrant(false);

		// A pathname transition invokes the shell's permission revalidation.
		const refreshedMe = page.waitForResponse((response) =>
			response.url().includes('/api/auth/me') && response.request().method() === 'GET'
		);
		await page.getByRole('link', { name: /Inventario|Inventory/i }).click();
		expect((await refreshedMe).status()).toBe(200);

		let pendingReadsAfterRevocation = 0;
		page.on('request', (request) => {
			if (request.url().includes('/api/admin/adjustments/pending')) pendingReadsAfterRevocation += 1;
		});
		await page.getByRole('link', { name: /Aprobaciones|Approvazioni|Approvals/i }).click();
		await expect(page.locator('.page-header h1')).toBeVisible();
		await expect(page.getByRole('alert')).toBeVisible();
		expect(pendingReadsAfterRevocation).toBe(0);
		await expect(page.locator('.decision-actions button')).toHaveCount(0);
	});
	test('USER con grant warehouses no puede abrir el detalle legacy ADMIN-only', async ({ page }) => {
		await setWarehouseGrant(true);
		try {
			await login(page, 'r2_approvals_limited');
			const adminWarehouseRequests: string[] = [];
			page.on('request', (request) => {
				if (request.url().includes('/api/admin/warehouses/7') || request.url().includes('/api/admin/warehouses?')) {
					adminWarehouseRequests.push(request.url());
				}
			});
			await page.goto('/warehouses/7', { waitUntil: 'domcontentloaded' });
			await expect(page.getByText(/Acceso denegado|Accesso negato|Access denied/i)).toBeVisible();
			expect(adminWarehouseRequests).toEqual([]);
		} finally {
			await setWarehouseGrant(false);
		}
	});

});
