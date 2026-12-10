import { expect, test, type Page } from '@playwright/test';

const TEST_USER_PASSWORD = 'F1.4-B!Strong2026';
async function login(page: Page, username: string, password = 'admin') {
	await page.goto('/login', { waitUntil: 'domcontentloaded' });
	await expect(page.locator('html')).toHaveAttribute('data-app-state', 'ready');
	await page.locator('#login-username').fill(username);
	await page.locator('#login-password').fill(password);
	const submit = page.getByRole('main').getByRole('button');
	await expect(submit).toHaveCount(1);
	await submit.click();
	await expect(page.locator('.shell')).toBeVisible({ timeout: 15_000 });
	await expect(page.locator('html')).toHaveAttribute('data-app-state', 'ready');
}

async function openUsers(page: Page) {
	await page.goto('/management/users', { waitUntil: 'domcontentloaded' });
	await expect(page.locator('h1')).toBeVisible();
}

function userRow(page: Page, username: string) {
	return page.locator('tbody tr').filter({ hasText: username });
}

async function createUser(
	page: Page,
	username: string,
	role: 'ADMIN' | 'USER',
	pageGrants: string[] = [],
) {
	await page.getByRole('button', { name: /Nuevo usuario|Nuovo utente|New user/i }).click();
	const form = page.locator('form.editor');
	await expect(form).toBeVisible();
	const fields = form.locator('.form-grid label input');
	await fields.nth(0).fill(username);
	await fields.nth(1).fill(`F1.4-B ${username}`);
	await fields.nth(2).fill(TEST_USER_PASSWORD);
	await form.locator('.form-grid select').selectOption(role);
	for (const grant of pageGrants) {
		await form.getByRole('checkbox', { name: grant, exact: true }).check();
	}
	await form.locator('button[type="submit"]').click();
	await expect(form).toHaveCount(0, { timeout: 10_000 });
}

async function readUserPermissions(page: Page, username: string) {
	return page.evaluate(async (targetUsername) => {
		const usersResponse = await fetch('/api/admin/users?page=1&per_page=1000', {
			credentials: 'include',
			cache: 'no-store',
		});
		if (!usersResponse.ok) throw new Error(`Users request failed: ${usersResponse.status}`);
		const users = await usersResponse.json();
		const target = users.users.find((user: { username: string }) => user.username === targetUsername);
		if (!target) throw new Error(`User not found: ${targetUsername}`);
		const permissionsResponse = await fetch(`/api/admin/users/${target.user_id}/permissions`, {
			credentials: 'include',
			cache: 'no-store',
		});
		if (!permissionsResponse.ok) throw new Error(`Permissions request failed: ${permissionsResponse.status}`);
		return { user: target, permissions: await permissionsResponse.json() };
	}, username);
}

test.describe('F1.4-B — gestión de usuarios y ciclo de vida de grants', () => {
	test('ADMIN -> USER no convierte el catálogo sintético en grants persistidos', async ({ page }) => {
		await login(page, 'admin');
		await openUsers(page);
		const username = `f14b_admin_transition_${Date.now()}`;
		// Create a normal account first, then promote it through the same
		// management workflow. This avoids relying on whether the backend
		// permits direct ADMIN creation while still exercising ADMIN -> USER.
		await createUser(page, username, 'USER');

		const row = userRow(page, username);
		await expect(row).toBeVisible();
		await row.locator('.row-actions button').first().click();
		const form = page.locator('form.editor');
		await expect(form).toBeVisible();
		await form.locator('.form-grid select').selectOption('ADMIN');
		await form.locator('button[type="submit"]').click();
		await expect(form).toHaveCount(0, { timeout: 10_000 });

		await row.locator('.row-actions button').first().click();
		await expect(form).toBeVisible();
		await expect(form.getByText(/ADMIN dispone di accesso completo|ADMIN ha accesso completo|ADMIN tiene acceso completo|ADMIN has full access/i)).toBeVisible();
		await form.locator('.form-grid select').selectOption('USER');
		await form.locator('button[type="submit"]').click();
		await expect(form).toHaveCount(0, { timeout: 10_000 });

		const result = await readUserPermissions(page, username);
		expect(result.user.role).toBe('USER');
		expect(result.permissions).toMatchObject({
			role: 'USER',
			page_keys: [],
			is_full_access: false,
		});
	});

	test('si falla la carga de grants, el editor no permite guardar una lista vacía aparente', async ({ page }) => {
		await login(page, 'admin');
		await openUsers(page);
		const username = `f14b_load_failure_${Date.now()}`;
		await createUser(page, username, 'USER', ['Inventory']);

		await page.route('**/api/admin/users/*/permissions', async (route) => {
			if (route.request().method() === 'GET') {
				await route.fulfill({
					status: 503,
					contentType: 'application/json',
					body: JSON.stringify({ error: 'Simulated permission read failure' }),
				});
				return;
			}
			await route.continue();
		});

		await userRow(page, username).locator('.row-actions button').first().click();
		const form = page.locator('form.editor');
		await expect(form).toBeVisible();
		await expect(form.locator('button[type="submit"]')).toBeDisabled();
		await expect(form.locator('.groups')).toHaveCount(0);
		await expect(form.getByText(/Permisos no disponibles|Permissions unavailable|Autorizzazioni non disponibili/i)).toBeVisible();
	});

	test('un fallo al guardar grants informa que la cuenta ya se guardó y permite reintentar', async ({ page }) => {
		await login(page, 'admin');
		await openUsers(page);
		let failNextGrantWrite = true;
		await page.route('**/api/admin/users/*/permissions', async (route) => {
			if (route.request().method() === 'PUT' && failNextGrantWrite) {
				failNextGrantWrite = false;
				await route.fulfill({
					status: 503,
					contentType: 'application/json',
					body: JSON.stringify({ error: 'Simulated permission persistence failure' }),
				});
				return;
			}
			await route.continue();
		});

		const username = `f14b_partial_save_${Date.now()}`;
		await page.getByRole('button', { name: /Nuevo usuario|Nuovo utente|New user/i }).click();
		const form = page.locator('form.editor');
		const fields = form.locator('.form-grid label input');
		await fields.nth(0).fill(username);
		await fields.nth(1).fill('F1.4-B Partial Save');
		await fields.nth(2).fill(TEST_USER_PASSWORD);
		await form.getByRole('checkbox', { name: 'Inventory', exact: true }).check();
		await form.locator('button[type="submit"]').click();

		await expect(form).toBeVisible();
		await expect(page.locator('.error')).toContainText(/account|cuenta/i);
		const afterPartialSave = await readUserPermissions(page, username);
		expect(afterPartialSave.user.full_name).toBe('F1.4-B Partial Save');
		expect(afterPartialSave.permissions.page_keys).toEqual([]);

		await form.locator('button[type="submit"]').click();
		await expect(form).toHaveCount(0, { timeout: 10_000 });
		const afterRetry = await readUserPermissions(page, username);
		expect(afterRetry.permissions).toMatchObject({
			role: 'USER',
			page_keys: ['inventory'],
			is_full_access: false,
		});
	});

	test('revocar el grant users del propio usuario revalida y bloquea la ruta activa', async ({ page }) => {
		await login(page, 'admin');
		await openUsers(page);
		const username = `f14b_self_revocation_${Date.now()}`;
		await createUser(page, username, 'USER', ['Users', 'Inventory']);

		await page.getByRole('button', { name: /Cerrar sesión|Sign out|Esci|Disconnetti/i }).click();
		await expect(page).toHaveURL(/\/login/);
		await login(page, username, TEST_USER_PASSWORD);
		await openUsers(page);

		const row = userRow(page, username);
		await expect(row).toBeVisible();
		await row.locator('.row-actions button').nth(1).click();
		const editor = page.locator('.editor');
		const usersGrant = editor.locator('.group .check').filter({ hasText: 'Users' }).locator('input');
		await expect(usersGrant).toBeChecked();
		await usersGrant.uncheck();

		const revalidated = page.waitForResponse((response) =>
			response.url().includes('/api/auth/me') && response.request().method() === 'GET'
		);
		await editor.locator('.actions button.primary').click();
		expect((await revalidated).status()).toBe(200);
		await expect(page.locator('.main-nav a[href="/management/users"]')).toHaveCount(0);
		await expect(page.locator('.content').getByText(/Acceso denegado|Access denied|Accesso negato/i)).toBeVisible();
	});
});
