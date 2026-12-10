import type {
  AddPurchaseOrderLine, CreatePurchaseOrder, ListPurchaseOrdersParams,
  UpdatePurchaseOrder, UpdatePurchaseOrderLine
} from '../entity/PurchaseOrder';
import type { PurchaseOrdersRepository } from '../repository/PurchaseOrdersRepository';

function assertId(value: number, field: string): void {
  if (!Number.isInteger(value) || value < 1) throw new Error(`${field} must be an integer >= 1`);
}
function assertQuantity(value: number): void {
  if (!Number.isInteger(value) || value < 1 || value > 1_000_000) {
    throw new Error('quantityOrdered must be an integer between 1 and 1000000');
  }
}
function assertUnitCost(value: number | null | undefined): void {
  if (value != null && (!Number.isFinite(value) || value < 0)) {
    throw new Error('unitCost must be a finite number >= 0');
  }
}

export class ListPurchaseOrdersUseCase {
  constructor(private readonly repository: PurchaseOrdersRepository) {}
  execute(input: ListPurchaseOrdersParams = {}, signal?: AbortSignal) {
    if (input.page != null) assertId(input.page, 'page');
    if (input.perPage != null && (!Number.isInteger(input.perPage) || input.perPage < 1 || input.perPage > 1000)) {
      throw new Error('perPage must be an integer between 1 and 1000');
    }
    if (input.warehouseId != null) assertId(input.warehouseId, 'warehouseId');
    if (input.dateFrom && input.dateTo && input.dateFrom > input.dateTo) {
      throw new Error('dateFrom cannot be after dateTo');
    }
    return this.repository.list({ ...input, search: input.search?.trim() || undefined }, signal);
  }
}

export class GetPurchaseOrderUseCase {
  constructor(private readonly repository: PurchaseOrdersRepository) {}
  execute(id: number, signal?: AbortSignal) { assertId(id, 'purchaseOrderId'); return this.repository.detail(id, signal); }
}

export class CreatePurchaseOrderUseCase {
  constructor(private readonly repository: PurchaseOrdersRepository) {}
  execute(input: CreatePurchaseOrder, signal?: AbortSignal) {
    if (!input.poNumber.trim()) throw new Error('poNumber is required');
    assertId(input.warehouseId, 'warehouseId');
    if (!Array.isArray(input.lines) || input.lines.length === 0) throw new Error('At least one purchase order line is required');
    const itemIds = new Set<number>();
    for (const line of input.lines) {
      assertId(line.itemId, 'itemId');
      assertQuantity(line.quantityOrdered);
      assertUnitCost(line.unitCost);
      if (itemIds.has(line.itemId)) throw new Error(`duplicate itemId: ${line.itemId}`);
      itemIds.add(line.itemId);
    }
    return this.repository.create({ ...input, poNumber: input.poNumber.trim() }, signal);
  }
}

export class UpdatePurchaseOrderUseCase {
  constructor(private readonly repository: PurchaseOrdersRepository) {}
  execute(id: number, input: UpdatePurchaseOrder, signal?: AbortSignal) {
    assertId(id, 'purchaseOrderId');
    if (!Object.keys(input).length) throw new Error('At least one purchase order field is required');
    if (input.poNumber !== undefined && !input.poNumber.trim()) throw new Error('poNumber is required');
    return this.repository.update(id, input, signal);
  }
}

export class AddPurchaseOrderLineUseCase {
  constructor(private readonly repository: PurchaseOrdersRepository) {}
  execute(id: number, input: AddPurchaseOrderLine, signal?: AbortSignal) {
    assertId(id, 'purchaseOrderId'); assertId(input.itemId, 'itemId');
    assertQuantity(input.quantityOrdered); assertUnitCost(input.unitCost);
    return this.repository.addLine(id, input, signal);
  }
}

export class UpdatePurchaseOrderLineUseCase {
  constructor(private readonly repository: PurchaseOrdersRepository) {}
  execute(id: number, lineId: number, input: UpdatePurchaseOrderLine, signal?: AbortSignal) {
    assertId(id, 'purchaseOrderId'); assertId(lineId, 'poLineId'); assertQuantity(input.quantityOrdered);
    return this.repository.updateLine(id, lineId, input, signal);
  }
}

export class DeletePurchaseOrderLineUseCase {
  constructor(private readonly repository: PurchaseOrdersRepository) {}
  execute(id: number, lineId: number, signal?: AbortSignal) {
    assertId(id, 'purchaseOrderId'); assertId(lineId, 'poLineId');
    return this.repository.deleteLine(id, lineId, signal);
  }
}

export class ListPurchaseOrderReceiptsUseCase {
  constructor(private readonly repository: PurchaseOrdersRepository) {}
  execute(id: number, signal?: AbortSignal) { assertId(id, 'purchaseOrderId'); return this.repository.listReceipts(id, signal); }
}

export class ClosePurchaseOrderUseCase {
  constructor(private readonly repository: PurchaseOrdersRepository) {}
  execute(id: number, signal?: AbortSignal) { assertId(id, 'purchaseOrderId'); return this.repository.close(id, signal); }
}

export class ReopenPurchaseOrderUseCase {
  constructor(private readonly repository: PurchaseOrdersRepository) {}
  execute(id: number, signal?: AbortSignal) { assertId(id, 'purchaseOrderId'); return this.repository.reopen(id, signal); }
}
