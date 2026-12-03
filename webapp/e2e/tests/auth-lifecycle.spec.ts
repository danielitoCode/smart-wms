import { readFileSync } from 'node:fs';
import { expect, test, type Page } from '@playwright/test';

type R2E2EConfig = {
	webBaseUrl: string;
};

const r2E2EConfig = JSON.parse(
	readFileSync(new URL('../../../scripts/r2-e2e/config.json', import.meta.url), 'utf8')
) as R2E2EConfig;

const webBaseUrl = process.env.R2_E2E_BASE_URL ?? r2E2EConfig.webBaseUrl;
const authTimeout = 15_000;

async function openProtectedRoute(page: Page, path = '/receiving') {
	await page.goto(path, { waitUntil: 'domcontentloaded' });
	await expect(page.locator('#login-username')).toBeVisible({ timeout: authTimeout });
}

async function login(page: Page, path = '/receiving') {
	await openProtectedRoute(page, path);
	await page.locator('#login-username').fill('admin');
	await page.locator('#login-password').fill('admin');

	const submitButton = page.getByRole('main').getByRole('button');
	await expect(submitButton).toHaveCount(1);
	await expect(submitButton).toBeEnabled();
	await submitButton.click();

	await expect(page.locator('.shell')).toBeVisible({ timeout: authTimeout });
	await expect(page.locator('html')).toHaveAttribute('data-app-state', 'ready');
}

async function expectLoginWithoutProtectedShell(page: Page) {
	await expect(page.locator('#login-username')).toBeVisible({ timeout: authTimeout });
	await expect.poll(() => new URL(page.url()).pathname).toBe('/login');
	await expect(page.locator('.shell')).toHaveCount(0);
}

async function currentMeStatus(page: Page): Promise<number> {
	return page.evaluate(async () => {
		const response = await fetch('/api/auth/me', {
			credentials: 'include',
			cache: 'no-store'
		});
		return response.status;
	});
}

async function clickLogout(page: Page) {
	// The accessible label is localized; the final icon action in the top bar is logout.
	const logoutButton = page.locator('.topbar button.icon-btn').last();
	await expect(logoutButton).toBeVisible();
	await logoutButton.click();
}

test.describe('F1.3-F — ciclo E2E de autenticación', () => {
	test('login positivo conserva el deep link y restaura sesión HttpOnly tras reload', async ({
		page,
		context
	}) => {
		const destination = '/receiving?auth_e2e=reload';

		await login(page, destination);
		await expect.poll(() => new URL(page.url()).pathname).toBe('/receiving');
		expect(new URL(page.url()).searchParams.get('auth_e2e')).toBe('reload');

		const cookies = await context.cookies(webBaseUrl);
		expect(cookies.some((cookie) => cookie.httpOnly)).toBe(true);

		await page.reload({ waitUntil: 'domcontentloaded' });
		await expect(page.locator('.shell')).toBeVisible({ timeout: authTimeout });
		await expect.poll(() => new URL(page.url()).pathname).toBe('/receiving');
		expect(new URL(page.url()).searchParams.get('auth_e2e')).toBe('reload');
	});

	test('credenciales inválidas no crean una sesión ni montan el shell protegido', async ({
		page
	}) => {
		await page.goto('/login', { waitUntil: 'domcontentloaded' });
		await expect(page.locator('#login-username')).toBeVisible();
		await page.locator('#login-username').fill('admin');
		await page.locator('#login-password').fill('invalid-password');

		const loginResponse = page.waitForResponse(
			(response) =>
				response.url().includes('/api/auth/login') &&
				response.request().method() === 'POST'
		);
		await page.getByRole('main').getByRole('button').click();
		expect((await loginResponse).status()).toBe(401);

		await expectLoginWithoutProtectedShell(page);
		expect(await currentMeStatus(page)).toBe(401);
	});

	test('logout remoto confirmado deja /me sin sesión y no restaura acceso tras reload', async ({
		page
	}) => {
		await login(page);
		await clickLogout(page);
		await expectLoginWithoutProtectedShell(page);
		expect(new URL(page.url()).searchParams.get('notice')).toBeNull();
		expect(await currentMeStatus(page)).toBe(401);

		await page.reload({ waitUntil: 'domcontentloaded' });
		await expectLoginWithoutProtectedShell(page);
		expect(await currentMeStatus(page)).toBe(401);
	});

	test('logout en una pestaña invalida la sesión de la otra pestaña real', async ({
		page,
		context
	}) => {
		await login(page, '/receiving?auth_e2e=tab-one');

		// Tabs in one BrowserContext share cookies, localStorage and BroadcastChannel,
		// which is the browser model F1.3-C is designed to coordinate.
		const secondTab = await context.newPage();
		await secondTab.goto('/receiving?auth_e2e=tab-two', { waitUntil: 'domcontentloaded' });
		await expect(secondTab.locator('.shell')).toBeVisible({ timeout: authTimeout });

		await clickLogout(page);
		await expectLoginWithoutProtectedShell(page);
		await expect.poll(() => new URL(secondTab.url()).searchParams.get('notice')).toBe('session-ended');
		await expectLoginWithoutProtectedShell(secondTab);
		expect(await currentMeStatus(secondTab)).toBe(401);
	});

	test('un 401 de una API protegida invalida el shell una sola vez', async ({ page }) => {
		await login(page, '/dashboard');

		let loginNavigations = 0;
		page.on('framenavigated', (frame) => {
			if (frame === page.mainFrame() && new URL(frame.url()).pathname === '/login') {
				loginNavigations += 1;
			}
		});

		await page.route('**/api/receiving/po/**', async (route) => {
			await route.fulfill({
				status: 401,
				contentType: 'application/json',
				body: JSON.stringify({ error: 'session expired' })
			});
		});

		await page.goto('/receiving', { waitUntil: 'domcontentloaded' });
		// Stable structural selectors: the app's primary locale is Italian.
		const lookupForm = page.locator('form.lookup');
		const lookupInput = lookupForm.locator('input[type="text"]');
		await expect(lookupInput).toBeVisible();
		await lookupInput.fill('PO-AUTH-401-E2E');
		const protectedRequest = page.waitForResponse((response) =>
			response.url().includes('/api/receiving/po/') &&
			response.request().method() === 'GET'
		);
		await lookupForm.locator('button[type="submit"]').click();
		expect((await protectedRequest).status()).toBe(401);

		await expectLoginWithoutProtectedShell(page);
		await expect(page).toHaveURL(/notice=session-expired/);
		expect(new URL(page.url()).searchParams.get('redirect')).toBe('/receiving');
		expect(loginNavigations).toBe(1);
	});

	test('cookie ausente al recargar devuelve al login y conserva el destino solicitado', async ({
		page,
		context
	}) => {
		const destination = '/receiving?auth_e2e=missing-cookie';
		await login(page, destination);

		// Simulates a browser arriving without the HttpOnly session cookie.
		// Remote revocation itself is covered by the confirmed logout test above.
		await context.clearCookies();
		await page.reload({ waitUntil: 'domcontentloaded' });

		await expectLoginWithoutProtectedShell(page);
		expect(new URL(page.url()).searchParams.get('redirect')).toBe(destination);
	});
});
