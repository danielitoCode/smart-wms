import { expect, test, type Page } from '@playwright/test';

const authTimeout = 15_000;

async function loginAsAdmin(page: Page) {
	await page.goto('/login', { waitUntil: 'domcontentloaded' });
	await expect(page.locator('html')).toHaveAttribute('data-app-state', 'ready', { timeout: authTimeout });
	await page.locator('#login-username').fill('admin');
	await page.locator('#login-password').fill('admin');
	const submit = page.getByRole('main').getByRole('button');
	await expect(submit).toHaveCount(1);
	await submit.click();
	await expect(page.locator('.shell')).toBeVisible({ timeout: authTimeout });
	await expect(page.locator('html')).toHaveAttribute('data-app-state', 'ready');
}

test.describe('F1.11 — interacción accesible por teclado en navegador', () => {
	test('selector de idioma permite abrir, recorrer, seleccionar y cerrar con Escape', async ({ page }) => {
		await loginAsAdmin(page);

		const trigger = page.locator('.locale .trigger');
		const menu = page.locator('#locale-menu');
		await expect(trigger).toBeVisible();
		await trigger.focus();
		await page.keyboard.press('Enter');

		await expect(menu).toBeVisible();
		await expect(trigger).toHaveAttribute('aria-expanded', 'true');

		// The options are native buttons: Tab navigation must reach them in DOM order.
		await page.keyboard.press('Tab');
		const spanish = page.getByRole('button', { name: 'Español' });
		await expect(spanish).toBeFocused();
		await page.keyboard.press('Enter');

		await expect(trigger).toBeFocused();
		await expect(trigger).toHaveAttribute('aria-expanded', 'false');
		await expect(trigger).toContainText('ES');

		await trigger.focus();
		await page.keyboard.press('Enter');
		await expect(menu).toBeVisible();
		await page.keyboard.press('Escape');

		await expect(menu).toBeHidden();
		await expect(trigger).toBeFocused();
		await expect(trigger).toHaveAttribute('aria-expanded', 'false');

		// Restore the default locale within this browser context for deterministic follow-up.
		await trigger.focus();
		await page.keyboard.press('Enter');
		await page.getByRole('button', { name: 'Italiano' }).focus();
		await page.keyboard.press('Enter');
		await expect(trigger).toContainText('IT');
	});

	test('drawer móvil contiene el foco, cierra con Escape y lo devuelve al disparador', async ({
		page
	}) => {
		await page.setViewportSize({ width: 390, height: 844 });
		await loginAsAdmin(page);

		const menuButton = page.getByRole('button', { name: /^(Menu|Menú)$/i });
		const sidebar = page.locator('#app-sidebar');
		await expect(menuButton).toBeVisible();
		await menuButton.focus();
		await page.keyboard.press('Enter');

		await expect(sidebar).toHaveAttribute('role', 'dialog');
		await expect(sidebar).toHaveAttribute('aria-modal', 'true');
		await expect(menuButton).toHaveAttribute('aria-expanded', 'true');

		const firstNavLink = sidebar.locator('.nav-link').first();
		const lastNavLink = sidebar.locator('.nav-link').last();
		await expect(firstNavLink).toBeFocused();

		const collapseButton = sidebar.locator('.nav-collapse-btn');

		// The collapse control precedes the navigation links in DOM/tab order.
		await page.keyboard.press('Shift+Tab');
		await expect(collapseButton).toBeFocused();

		// Reverse tab from the first focusable item wraps to the last navigation link.
		await page.keyboard.press('Shift+Tab');
		await expect(lastNavLink).toBeFocused();

		// Forward tab from the last link wraps to the first focusable item.
		await page.keyboard.press('Tab');
		await expect(collapseButton).toBeFocused();

		await page.keyboard.press('Escape');
		await expect(sidebar).not.toHaveAttribute('role', 'dialog');
		await expect(menuButton).toHaveAttribute('aria-expanded', 'false');
		await expect(menuButton).toBeFocused();
		await expect(sidebar).toHaveAttribute('inert', '');
	});
});
