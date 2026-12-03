import { createWebhooksDependencies } from '../../di/webhooks.dependencies';
import type {
  WebhookSubscription, WebhookCreateInput, WebhookUpdateInput, WebhookSecret, WebhookDelivery,
  WebhookStats, WebhookError, ReplayBatchFilter, ReplayBatchResult, WebhookConnector
} from '../../domain/entity/Webhook';
import { toUserMessage, ApiError } from '../../../../infrastructure/errors/ApiError';

export function createWebhooksState(deps = createWebhooksDependencies()) {
  let rows = $state<WebhookSubscription[]>([]);
  let connectors = $state<WebhookConnector[]>([]);
  let selected = $state<WebhookSubscription | null>(null);
  let dlq = $state<WebhookDelivery[]>([]);
  let dlqTotal = $state(0);
  let stats = $state<WebhookStats | null>(null);
  let errors = $state<WebhookError[]>([]);
  let errorKinds = $state<string[]>([]);
  let errorsTotal = $state(0);
  let loading = $state(false);
  let saving = $state(false);
  let error = $state<string | null>(null);
  let secret = $state<WebhookSecret | null>(null);
  let urlReuse = $state<{ tombstoneId: number; detail: string } | null>(null);
  let lastReplay = $state<ReplayBatchResult | null>(null);
  let listRequest = 0;
  let detailRequest = 0;
  let dlqRequest = 0;
  let statsRequest = 0;
  let errorsRequest = 0;

  function invalidateSelectedPanels() {
    dlqRequest += 1;
    statsRequest += 1;
    errorsRequest += 1;
    dlq = [];
    dlqTotal = 0;
    stats = null;
    errors = [];
    errorKinds = [];
    errorsTotal = 0;
  }

  function captureUrlReuse(e: unknown) {
    if (e instanceof ApiError && e.status === 409 && e.details && typeof e.details === 'object') {
      const body = e.details as Record<string, unknown>;
      if (body.error === 'url_reuse_tombstone') {
        urlReuse = {
          tombstoneId: Number(body.tombstone_id) || 0,
          detail: String(body.detail ?? 'La URL pertenece a una suscripción eliminada.')
        };
      }
    }
  }

  async function load() {
    const requestId = ++listRequest;
    loading = true;
    error = null;
    try {
      const [subscriptions, registry] = await Promise.all([
        deps.list.execute(),
        deps.listConnectors.execute().catch(() => [])
      ]);
      if (requestId === listRequest) {
        rows = subscriptions;
        connectors = registry;
      }
    } catch (cause) {
      if (requestId === listRequest) error = toUserMessage(cause, 'No se pudieron cargar los webhooks');
    } finally {
      if (requestId === listRequest) loading = false;
    }
  }

  async function run<T>(fn: () => Promise<T>, fallback: string): Promise<T | null> {
    if (saving) return null;
    saving = true;
    error = null;
    try {
      return await fn();
    } catch (cause) {
      error = toUserMessage(cause, fallback);
      captureUrlReuse(cause);
      return null;
    } finally {
      saving = false;
    }
  }

  async function create(input: WebhookCreateInput) {
    if (saving) return false;
    urlReuse = null;
    secret = null;
    saving = true;
    error = null;
    try {
      const result = await deps.create.execute(input);
      secret = result.secret;
      selected = result.webhook;
      invalidateSelectedPanels();
      await load();
      return true;
    } catch (cause) {
      error = toUserMessage(cause, 'No se pudo crear el webhook');
      captureUrlReuse(cause);
      return false;
    } finally {
      saving = false;
    }
  }

  async function createAcknowledged(input: WebhookCreateInput) {
    return create({ ...input, acknowledgeUrlReuse: true });
  }

  async function update(input: WebhookUpdateInput) {
    urlReuse = null;
    const result = await run(() => deps.update.execute(input), 'No se pudo actualizar el webhook');
    if (!result) return false;
    selected = result;
    invalidateSelectedPanels();
    await load();
    return true;
  }

  async function updateAcknowledged(input: WebhookUpdateInput) {
    return update({ ...input, acknowledgeUrlReuse: true });
  }

  async function setStatus(row: WebhookSubscription, status: 'active' | 'paused') {
    return update({ subscriptionId: row.subscriptionId, status });
  }

  async function remove(id: string, purge = false) {
    const result = await run(() => deps.remove.execute(id, purge), 'No se pudo eliminar el webhook');
    if (!result) return null;
    if (selected?.subscriptionId === id) {
      detailRequest += 1;
      selected = null;
      invalidateSelectedPanels();
    }
    await load();
    return result;
  }

  async function rotate(id: string) {
    secret = null;
    const selectedId = selected?.subscriptionId ?? null;
    const result = await run(() => deps.rotateSecret.execute(id), 'No se pudo rotar el secreto');
    if (!result) return false;
    if (selected?.subscriptionId !== selectedId || (selectedId != null && selectedId !== id)) return false;
    secret = result;
    await load();
    return true;
  }

  async function detail(id: string) {
    const requestId = ++detailRequest;
    selected = null;
    invalidateSelectedPanels();
    error = null;
    try {
      const result = await deps.detail.execute(id);
      if (requestId !== detailRequest) return false;
      selected = result;
      return true;
    } catch (cause) {
      if (requestId === detailRequest) error = toUserMessage(cause, 'No se pudo cargar el detalle');
      return false;
    }
  }

  async function loadDlq(id: string, limit = 50, offset = 0) {
    const requestId = ++dlqRequest;
    const selectedId = selected?.subscriptionId ?? null;
    try {
      const result = await deps.getDlq.execute(id, limit, offset);
      if (requestId !== dlqRequest || selected?.subscriptionId !== selectedId) return false;
      dlq = result.deliveries;
      dlqTotal = result.total;
      return true;
    } catch (cause) {
      if (requestId === dlqRequest && selected?.subscriptionId === selectedId) {
        error = toUserMessage(cause, 'No se pudo cargar la DLQ');
      }
      return false;
    }
  }

  async function loadStats(id: string, window: WebhookStats['window'] = '24h') {
    const requestId = ++statsRequest;
    const selectedId = selected?.subscriptionId ?? null;
    try {
      const result = await deps.getStats.execute(id, window);
      if (requestId !== statsRequest || selected?.subscriptionId !== selectedId) return false;
      stats = result;
      return true;
    } catch (cause) {
      if (requestId === statsRequest && selected?.subscriptionId === selectedId) {
        error = toUserMessage(cause, 'No se pudieron cargar las estadísticas');
      }
      return false;
    }
  }

  async function loadErrors(query: Parameters<typeof deps.getErrors.execute>[0]) {
    const requestId = ++errorsRequest;
    const selectedId = selected?.subscriptionId ?? null;
    try {
      const result = await deps.getErrors.execute(query);
      if (requestId !== errorsRequest || selected?.subscriptionId !== selectedId) return false;
      errors = result.deliveries;
      errorKinds = result.errorKinds;
      errorsTotal = result.total;
      return true;
    } catch (cause) {
      if (requestId === errorsRequest && selected?.subscriptionId === selectedId) {
        error = toUserMessage(cause, 'No se pudieron cargar los errores');
      }
      return false;
    }
  }

  async function refreshAfterReplay(id: string) {
    await detail(id);
    await Promise.all([
      loadDlq(id),
      loadStats(id, stats?.window ?? '24h'),
      load()
    ]);
  }

  async function replayOne(id: string, deliveryId: number) {
    const result = await run(
      () => deps.replayEvent.execute(id, deliveryId),
      'No se pudo repetir la entrega'
    );
    if (!result) return false;
    if (selected?.subscriptionId !== id) return true;
    await refreshAfterReplay(id);
    return true;
  }

  async function replayMany(id: string, filter: ReplayBatchFilter, acknowledge = false) {
    const result = await run(
      () => deps.replayBatch.execute(id, filter, acknowledge),
      'No se pudo ejecutar el replay por lotes'
    );
    if (!result) return null;
    lastReplay = result;
    if (selected?.subscriptionId !== id) return result;
    await refreshAfterReplay(id);
    return result;
  }

  function clearSelected() {
    detailRequest += 1;
    selected = null;
    invalidateSelectedPanels();
  }

  return {
    get rows() { return rows; },
    get connectors() { return connectors; },
    get selected() { return selected; },
    get dlq() { return dlq; },
    get dlqTotal() { return dlqTotal; },
    get stats() { return stats; },
    get errors() { return errors; },
    get errorKinds() { return errorKinds; },
    get errorsTotal() { return errorsTotal; },
    get loading() { return loading; },
    get saving() { return saving; },
    get error() { return error; },
    get secret() { return secret; },
    get urlReuse() { return urlReuse; },
    get lastReplay() { return lastReplay; },
    clearSecret() { secret = null; },
    clearError() { error = null; },
    clearReplay() { lastReplay = null; },
    clearSelected,
    load,
    create,
    createAcknowledged,
    update,
    updateAcknowledged,
    setStatus,
    remove,
    rotate,
    detail,
    loadDlq,
    loadStats,
    loadErrors,
    replayOne,
    replayMany
  };
}
