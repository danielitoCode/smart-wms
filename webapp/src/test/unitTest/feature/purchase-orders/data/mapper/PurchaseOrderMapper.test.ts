import { describe, expect, it } from 'vitest';
import { PurchaseOrderMapper } from '../../../../../../core/feature/purchase-orders/data/mapper/PurchaseOrderMapper';

describe('PurchaseOrderMapper', () => {
  it('maps the purchase-order list envelope with shared pagination metadata', () => {
    const page = PurchaseOrderMapper.toPage({
      purchase_orders: [{
        po_id: 12, po_number: 'PO-12', vendor_name: 'Acme', status: 'OPEN',
        expected_date: null, warehouse_id: 4, notes: null, created_at: null
      }],
      total: 41, page: 2, per_page: 20, pages: 3
    });

    expect(page).toMatchObject({
      items: [{ poId: 12, poNumber: 'PO-12', warehouseId: 4 }],
      total: 41, page: 2, perPage: 20, pages: 3
    });
  });

  it('maps ordered, received and remaining quantities without losing the line status', () => {
    const line = PurchaseOrderMapper.line({
      po_line_id: 8, line_number: 2, item_id: 10, sku: 'SKU-10', item_name: 'Widget',
      quantity_ordered: 12, quantity_received: 5, unit_cost: 3.5, status: 'PARTIAL'
    });
    expect(line).toMatchObject({
      poLineId: 8, itemId: 10, quantityOrdered: 12, quantityReceived: 5,
      quantityRemaining: 7, unitCost: 3.5, status: 'PARTIAL'
    });
  });

  it('normalizes over-received lines to zero remaining', () => {
    const line = PurchaseOrderMapper.line({
      po_line_id: 9, line_number: 1, item_id: 11,
      quantity_ordered: 4, quantity_received: 6, unit_cost: null, status: 'RECEIVED'
    });
    expect(line.quantityRemaining).toBe(0);
  });

  it('maps create payload to the exact snake_case backend contract', () => {
    expect(PurchaseOrderMapper.create({
      poNumber: 'PO-4', warehouseId: 3,
      lines: [{ itemId: 7, quantityOrdered: 9, unitCost: 2.75 }],
      vendorName: 'ACME', expectedDate: '2026-12-01', notes: 'Urgent'
    })).toEqual({
      po_number: 'PO-4', warehouse_id: 3,
      lines: [{ item_id: 7, quantity_ordered: 9, unit_cost: 2.75 }],
      po_barcode: null, vendor_name: 'ACME', expected_date: '2026-12-01', notes: 'Urgent'
    });
  });
});
