import type {
  AddPurchaseOrderLine, CreatePurchaseOrder, ListPurchaseOrdersParams, PurchaseOrder,
  PurchaseOrderPage, PurchaseOrderReceipt, UpdatePurchaseOrder
} from '../../domain/entity/PurchaseOrder';
import type { PurchaseOrdersRepository } from '../../domain/repository/PurchaseOrdersRepository';
import type { PurchaseOrdersRemoteDataSource } from '../datasource/PurchaseOrdersRemoteDataSource';
import { PurchaseOrderMapper as mapper } from '../mapper/PurchaseOrderMapper';

export class PurchaseOrdersRepositoryImpl implements PurchaseOrdersRepository {
  constructor(private readonly remote: PurchaseOrdersRemoteDataSource) {}

  async list(params: ListPurchaseOrdersParams = {}, signal?: AbortSignal): Promise<PurchaseOrderPage> {
    const result = await (signal ? this.remote.list(params, signal) : this.remote.list(params));
    return mapper.toPage(result);
  }

  async detail(id: number, signal?: AbortSignal): Promise<PurchaseOrder> {
    const result = await (signal ? this.remote.detail(id, signal) : this.remote.detail(id));
    return mapper.header(result.purchase_order, result.lines);
  }

  async create(input: CreatePurchaseOrder, signal?: AbortSignal): Promise<PurchaseOrder> {
    const result = await (signal ? this.remote.create(mapper.create(input), signal) : this.remote.create(mapper.create(input)));
    return mapper.header(result.purchase_order, result.lines);
  }

  update(id: number, input: UpdatePurchaseOrder, signal?: AbortSignal): Promise<void> {
    return signal ? this.remote.update(id, mapper.update(input), signal) : this.remote.update(id, mapper.update(input));
  }

  addLine(id: number, input: AddPurchaseOrderLine, signal?: AbortSignal): Promise<void> {
    return signal ? this.remote.addLine(id, mapper.addLine(input), signal) : this.remote.addLine(id, mapper.addLine(input));
  }

  updateLine(id: number, lineId: number, input: { quantityOrdered: number }, signal?: AbortSignal): Promise<void> {
    return signal ? this.remote.updateLine(id, lineId, input.quantityOrdered, signal) : this.remote.updateLine(id, lineId, input.quantityOrdered);
  }

  deleteLine(id: number, lineId: number, signal?: AbortSignal): Promise<void> {
    return signal ? this.remote.deleteLine(id, lineId, signal) : this.remote.deleteLine(id, lineId);
  }

  async listReceipts(id: number, signal?: AbortSignal): Promise<PurchaseOrderReceipt[]> {
    const result = await (signal ? this.remote.listReceipts(id, signal) : this.remote.listReceipts(id));
    return result.receipts.map(mapper.receipt);
  }

  close(id: number, signal?: AbortSignal): Promise<void> { return signal ? this.remote.close(id, signal) : this.remote.close(id); }
  reopen(id: number, signal?: AbortSignal): Promise<void> { return signal ? this.remote.reopen(id, signal) : this.remote.reopen(id); }
}
