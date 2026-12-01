import { describe, expect, it } from 'vitest';
import {
  canAdminFulfillSalesOrder,
  canEditSalesOrderAddress,
  canEditSalesOrderHeader,
  canEditSalesOrderLines,
  canPartialFulfillSalesOrder,
  canRemoveSalesOrderLine,
  hasSalesOrderFullEdit
} from '../../../../../../core/feature/sales-orders/domain/policy/SalesOrderAccessPolicy';

const openOrder = { status: 'OPEN', orderType: 'standard' } as const;
const pickedOrder = { status: 'PICKED', orderType: 'standard' } as const;
const shippedOrder = { status: 'SHIPPED', orderType: 'standard' } as const;
const userWithoutOverride = { role: 'USER', allowedPages: ['sales-orders'], allowedOverrides: [] };
const userWithOverride = { role: 'USER', allowedPages: ['sales-orders'], allowedOverrides: ['so-full-edit'] };
const overrideWithoutPage = { role: 'USER', allowedPages: [], allowedOverrides: ['so-full-edit'] };
const admin = { role: 'ADMIN', allowedPages: [], allowedOverrides: [] };

describe('SalesOrderAccessPolicy', () => {
  it('allows ADMIN to perform full edit without persisted grants', () => {
    expect(hasSalesOrderFullEdit(admin)).toBe(true);
    expect(canEditSalesOrderHeader(admin, shippedOrder)).toBe(true);
    expect(canEditSalesOrderLines(admin, shippedOrder)).toBe(false);
    expect(canAdminFulfillSalesOrder(admin, pickedOrder)).toBe(true);
  });

  it('allows a sales-orders user to edit OPEN orders without the override', () => {
    expect(canEditSalesOrderHeader(userWithoutOverride, openOrder)).toBe(true);
    expect(canEditSalesOrderLines(userWithoutOverride, openOrder)).toBe(true);
    expect(canEditSalesOrderAddress(userWithoutOverride, openOrder)).toBe(true);
    expect(canPartialFulfillSalesOrder(userWithoutOverride, openOrder)).toBe(true);
    expect(canEditSalesOrderHeader(userWithoutOverride, pickedOrder)).toBe(false);
    expect(canEditSalesOrderAddress(userWithoutOverride, pickedOrder)).toBe(false);
    expect(canAdminFulfillSalesOrder(userWithoutOverride, pickedOrder)).toBe(false);
  });

  it('requires both sales-orders and so-full-edit for post-OPEN header/line changes', () => {
    expect(canEditSalesOrderHeader(userWithOverride, pickedOrder)).toBe(true);
    expect(canEditSalesOrderLines(userWithOverride, pickedOrder)).toBe(true);
    expect(canAdminFulfillSalesOrder(userWithOverride, pickedOrder)).toBe(true);
    expect(canPartialFulfillSalesOrder(userWithOverride, pickedOrder)).toBe(true);
    expect(canEditSalesOrderHeader(overrideWithoutPage, pickedOrder)).toBe(false);
    expect(canAdminFulfillSalesOrder(overrideWithoutPage, pickedOrder)).toBe(false);
  });

  it('keeps address editing restricted to ADMIN or OPEN even with the override', () => {
    expect(canEditSalesOrderAddress(userWithOverride, pickedOrder)).toBe(false);
    expect(canEditSalesOrderAddress(admin, pickedOrder)).toBe(true);
  });

  it('does not allow line edits on terminal states even with full edit', () => {
    expect(canEditSalesOrderHeader(userWithOverride, shippedOrder)).toBe(true);
    expect(canEditSalesOrderLines(userWithOverride, shippedOrder)).toBe(false);
    expect(canRemoveSalesOrderLine(userWithOverride, shippedOrder, {
      quantityPicked: 0, quantityPacked: 0, quantityShipped: 0
    })).toBe(false);
  });

  it('blocks admin fulfillment for return and refund orders', () => {
    expect(canAdminFulfillSalesOrder(userWithOverride, { status: 'PICKED', orderType: 'return' })).toBe(false);
    expect(canAdminFulfillSalesOrder(userWithOverride, { status: 'PICKED', orderType: 'refund' })).toBe(false);
  });
});
