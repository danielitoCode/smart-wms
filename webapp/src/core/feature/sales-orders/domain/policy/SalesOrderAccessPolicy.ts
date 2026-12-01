import type { SalesOrder } from '../entity/SalesOrder';

export type SalesOrderAccessUser = {
  role: string;
  allowedPages: readonly string[];
  allowedOverrides: readonly string[];
};

export type SalesOrderAccessTarget = Pick<SalesOrder, 'status' | 'orderType'>;

export function hasSalesOrdersAccess(user: SalesOrderAccessUser | null | undefined): boolean {
  return user?.role === 'ADMIN' || user?.allowedPages.includes('sales-orders') === true;
}

export function hasSalesOrderFullEdit(user: SalesOrderAccessUser | null | undefined): boolean {
  return user?.role === 'ADMIN' || (
    hasSalesOrdersAccess(user) && user?.allowedOverrides.includes('so-full-edit') === true
  );
}

export function canEditSalesOrderHeader(
  user: SalesOrderAccessUser | null | undefined,
  order: SalesOrderAccessTarget
): boolean {
  if (!hasSalesOrdersAccess(user)) return false;
  return order.status === 'OPEN' || hasSalesOrderFullEdit(user);
}

export function canEditSalesOrderAddress(
  user: SalesOrderAccessUser | null | undefined,
  order: SalesOrderAccessTarget
): boolean {
  if (!hasSalesOrdersAccess(user)) return false;
  return user?.role === 'ADMIN' || order.status === 'OPEN';
}

export function canEditSalesOrderLines(
  user: SalesOrderAccessUser | null | undefined,
  order: SalesOrderAccessTarget
): boolean {
  return canEditSalesOrderHeader(user, order) &&
    !['SHIPPED', 'CANCELLED', 'REFUNDED'].includes(order.status);
}

export function canRemoveSalesOrderLine(
  user: SalesOrderAccessUser | null | undefined,
  order: SalesOrderAccessTarget,
  line: Pick<SalesOrder['lines'][number], 'quantityPicked' | 'quantityPacked' | 'quantityShipped'>
): boolean {
  return canEditSalesOrderLines(user, order) &&
    line.quantityPicked === 0 &&
    line.quantityPacked === 0 &&
    line.quantityShipped === 0;
}

export function canPartialFulfillSalesOrder(
  user: SalesOrderAccessUser | null | undefined,
  order: SalesOrderAccessTarget
): boolean {
  return hasSalesOrdersAccess(user) &&
    ['OPEN', 'PICKED'].includes(order.status) &&
    !['return', 'backorder', 'refund'].includes(order.orderType ?? '') &&
    (order.status === 'OPEN' || hasSalesOrderFullEdit(user));
}

export function canAdminFulfillSalesOrder(
  user: SalesOrderAccessUser | null | undefined,
  order: SalesOrderAccessTarget
): boolean {
  return hasSalesOrderFullEdit(user) &&
    order.orderType !== 'return' &&
    order.orderType !== 'refund';
}
