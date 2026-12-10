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
    const result = await this.remote.list(params, signal);
    return mapper.toPage(result);
  }

  async detail(id: number, signal?: AbortSignal): Promise<PurchaseOrder> {
    const result = await this.remote.detail(id, signal);
    return mapper.header(result.purchase_order, result.lines);
  }

  async create(input: CreatePurchaseOrder, signal?: AbortSignal): Promise<PurchaseOrder> {
    const result = await this.remote.create(mapper.create(input), signal);
    return mapper.header(result.purchase_order, result.lines);
  }

  update(id: number, input: UpdatePurchaseOrder, signal?: AbortSignal): Promise<void> {
    return this.remote.update(id, mapper.update(input), signal);
  }

  addLine(id: number, input: AddPurchaseOrderLine, signal?: AbortSignal): Promise<void> {
    return this.remote.addLine(id, mapper.addLine(input), signal);
  }

  updateLine(id: number, lineId: number, input: { quantityOrdered: number }, signal?: AbortSignal): Promise<void> {
    return this.remote.updateLine(id, lineId, input.quantityOrdered, signal);
  }

  deleteLine(id: number, lineId: number, signal?: AbortSignal): Promise<void> {
    return this.remote.deleteLine(id, lineId, signal);
  }

  async listReceipts(id: number, signal?: AbortSignal): Promise<PurchaseOrderReceipt[]> {
    const result = await this.remote.listReceipts(id, signal);
    return result.receipts.map(mapper.receipt);
  }

  close(id: number, signal?: AbortSignal): Promise<void> { return this.remote.close(id, signal); }
  reopen(id: number, signal?: AbortSignal): Promise<void> { return this.remote.reopen(id, signal); }
}
