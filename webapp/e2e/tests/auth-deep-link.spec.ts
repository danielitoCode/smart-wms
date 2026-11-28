import { expect, test } from '@playwright/test';

test('unauthenticated protected deep link returns to login with query and fragment intact', async ({ page }) => {
	const requestedDestination = '/receiving?status=open&source=bookmark#po-detail';

	await page.goto(requestedDestination, { waitUntil: 'domcontentloaded' });

	await expect(page.locator('#login-username')).toBeVisible();
	await expect.poll(() => new URL(page.url()).pathname).toBe('/login');

	const loginUrl = new URL(page.url());
	expect(loginUrl.searchParams.get('redirect')).toBe(requestedDestination);
	expect(loginUrl.searchParams.get('notice')).toBeNull();
	await expect(page.locator('.shell')).toHaveCount(0);
});
