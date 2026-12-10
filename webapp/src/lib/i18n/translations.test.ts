import { readdirSync, readFileSync } from 'node:fs';
import { join } from 'node:path';
import { describe, expect, it } from 'vitest';
import { getTranslationCoverage, translate } from './resolve';

function collectLiteralTranslationKeys(root: string): string[] {
	const found = new Set<string>();
	function visit(directory: string) {
		for (const entry of readdirSync(directory, { withFileTypes: true })) {
			const path = join(directory, entry.name);
			if (entry.isDirectory()) visit(path);
			else if (/\.(svelte|ts)$/.test(entry.name) && !entry.name.includes('translations')) {
				const source = readFileSync(path, 'utf8');
				const calls = /\b(?:i18n\.)?t\(\s*(['"])(.*?)\1\s*\)/gs;
				for (const match of source.matchAll(calls)) found.add(match[2]);
			}
		}
	}
	visit(root);
	return [...found];
}

const sourceKeys = collectLiteralTranslationKeys(join(process.cwd(), 'src'));

/**
 * Only genuinely canonical, user-facing terms may be exempted from translation.
 * Each exception must explain why the source label is intentionally retained.
 * Keep this list empty unless the term and its rendered usage have been reviewed.
 */
const COVERAGE_EXCEPTIONS: Record<'it' | 'en', Record<string, string>> = {
	it: {},
	en: {}
};

describe('Smart WMS interface translations (F0.5)', () => {
	it('uses Italian as the primary interface language', () => {
		expect(translate('it', 'Recepción')).toBe('Ricevimento');
		expect(translate('it', 'Lote de trabajo')).toBe('Lotto di lavoro');
	});

	it('uses Spanish source copy with explicit overrides for English source labels', () => {
		expect(translate('es', 'Recepción')).toBe('Recepción');
		expect(translate('es', 'Dashboard')).toBe('Panel');
		expect(translate('es', 'Consumer groups')).toBe('Grupos de consumidores');
		expect(translate('es', 'Imports')).toBe('Importaciones');
		expect(translate('es', 'Audit log')).toBe('Registro de auditoría');
		expect(translate('es', 'Items')).toBe('Artículos');
		const es = getTranslationCoverage('es', sourceKeys);
		expect(es.percentage).toBe(100);
		expect(es.missing).toEqual([]);
	});

	it('requires zero untranslated literal interface keys, except reviewed canonical terms', () => {
		const coverage = {
			it: getTranslationCoverage('it', sourceKeys),
			en: getTranslationCoverage('en', sourceKeys)
		};

		for (const locale of ['it', 'en'] as const) {
			const exceptions = COVERAGE_EXCEPTIONS[locale];
			const staleExceptions = Object.keys(exceptions).filter((key) => !sourceKeys.includes(key));
			const invalidExceptions = Object.entries(exceptions)
				.filter(([key, reason]) => !reason.trim() || translate(locale, key) !== key)
				.map(([key]) => key);
			const untranslated = coverage[locale].missing.filter((key) => !(key in exceptions));

			expect(
				staleExceptions,
				`[${locale}] exception keys must still be used by a literal t() call`
			).toEqual([]);
			expect(
				invalidExceptions,
				`[${locale}] exceptions need a reason and must intentionally retain the source label`
			).toEqual([]);
			expect(
				untranslated,
				`[${locale}] visible literal keys without a translation (add a justified exception only for canonical terms)`
			).toEqual([]);
		}

		expect(coverage.it.total).toBeGreaterThan(0);
		expect(coverage.en.total).toBeGreaterThan(0);
	});
	it('falls back to source copy for an unknown phrase', () => {
		expect(translate('it', 'Unmapped backend status')).toBe('Unmapped backend status');
	});
});

describe('No hardcoded business labels in screens (spot rules)', () => {
	it('LoginScreen routes visible labels through i18n.t', () => {
		const src = readFileSync(
			join(process.cwd(), 'src/core/feature/auth/ui/screens/LoginScreen.svelte'),
			'utf8'
		);
		expect(src).toMatch(/i18n\.t\(['"]Usuario['"]\)/);
		expect(src).toMatch(/i18n\.t\(['"]Contraseña['"]\)/);
		expect(src).toMatch(/i18n\.t\(['"]Entrar['"]\)/);
		expect(src).not.toMatch(/>\s*Usuario\s*</);
	});
});


describe('F1.11 global shell translations', () => {
	const keys = [
		'Ocurrió un error al mostrar esta pantalla',
		'La aplicación encontró un problema inesperado. Puedes volver a intentar cargar la vista.',
		'Reintentar vista',
		'Recargar aplicación',
		'Ruta de navegación'
	];

	it('provides native Italian and English copy for the global shell', () => {
		for (const key of keys) {
			expect(translate('it', key), `Italian translation missing: ${key}`).not.toBe(key);
			expect(translate('en', key), `English translation missing: ${key}`).not.toBe(key);
			expect(translate('es', key)).toBe(key);
		}
	});
});


describe('F1.11 navigation and dashboard translations', () => {
	const keys = [
		'Dashboard',
		'Tickets de picking',
		'Lotes de picking',
		'Plataforma',
		'Tokens API',
		'Canales',
		'Consumer groups',
		'Actividad inbound',
		'Imports',
		'Audit log',
		'Datos',
		'Items',
		'Maestros',
		'Expandir menú',
		'Contraer menú',
		'Menú',
		'Contexto de almacén no disponible',
		'Acceso denegado',
		'No tienes permiso para ver esta página.',
		'Productividad, recepción, envíos y recogida local.',
		'Hasta',
		'No se pudieron cargar los datos del dashboard',
		'Cargando dashboard',
		'Estamos recuperando los indicadores del almacén y período seleccionados.'
	];
	const englishCanonical = new Set(['Dashboard', 'Consumer groups', 'Imports', 'Audit log', 'Items']);

	it('provides Italian translations for navigation and dashboard copy', () => {
		for (const key of keys) {
			expect(translate('it', key), `Italian translation missing: ${key}`).not.toBe(key);
		}
	});

	it('provides English translations while retaining canonical English labels', () => {
		for (const key of keys) {
			if (englishCanonical.has(key)) expect(translate('en', key)).toBe(key);
			else expect(translate('en', key), `English translation missing: ${key}`).not.toBe(key);
		}
	});

	it('keeps Spanish source copy and translates English-origin navigation labels', () => {
		expect(translate('es', 'Dashboard')).toBe('Panel');
		expect(translate('es', 'Consumer groups')).toBe('Grupos de consumidores');
		expect(translate('es', 'Imports')).toBe('Importaciones');
		expect(translate('es', 'Audit log')).toBe('Registro de auditoría');
		expect(translate('es', 'Items')).toBe('Artículos');
		expect(translate('es', 'Tickets de picking')).toBe('Tickets de picking');
	});
});


describe('F1.11 inventory, cycle count and receiving translations — batch 2', () => {
  const keys = [
    "Buscar SKU",
    "Buscar producto",
    "Buscar producto por código",
    "Cargando bins…",
    "Cargando conteo",
    "Cargando historial",
    "Cargando inventario",
    "Cargando pedido para despacho",
    "Cargando pedido para empaque",
    "Cargando pedidos de venta",
    "Cargando putaway",
    "Cargando transferencias",
    "Cargando órdenes",
    "Cargando órdenes de compra",
    "Consultando código…",
    "Consultando las recepciones registradas.",
    "Consultando órdenes del almacén seleccionado.",
    "Consultar bin",
    "Consultar contenido de ubicación",
    "Consultar faltantes",
    "Contenido de ubicación",
    "Conteo cíclico",
    "Contado",
    "Esperado",
    "Crear conteos",
    "Enviar conteo",
    "Busca una orden de compra para comenzar la recepción.",
    "Buscando orden de compra",
    "Esta orden todavía no tiene recepciones que puedan revertirse.",
    "Confirmar recepción",
    "Anular recepciones",
    "IDs de recepción a anular",
    "Número de orden de compra o código de barras",
    "Orden de compra requerida",
    "Registrar recepción",
    "No se pudieron cargar las órdenes de compra",
    "No hay órdenes de compra",
    "Buscar número o proveedor",
    "Cancelar orden",
    "Cancelar y liberar reserva",
    "No se encontraron órdenes con los filtros actuales.",
  ];

  it('provides Italian and English translations for operational inventory and receiving copy', () => {
    for (const key of keys) {
      expect(translate('it', key), `Italian translation missing: ${key}`).not.toBe(key);
      expect(translate('en', key), `English translation missing: ${key}`).not.toBe(key);
      expect(translate('es', key)).toBe(key);
    }
  });
});


describe('F1.11 outbound fulfillment translations — batch 3', () => {
  const keys = [
    "Picking temporalmente bloqueado",
    "El servidor todavía no garantiza la confirmación atómica entre operadores ni la validación del bin. Puedes validar pedidos y consultar lotes existentes. La creación de olas también permanece bloqueada porque Flask no ofrece replay idempotente; tampoco se pueden confirmar recogidas, faltantes ni completar lotes hasta que el servidor incorpore las garantías transaccionales.",
    "Validar pedido para picking",
    "Comprueba que el pedido de venta u orden de traslado esté lista para picking.",
    "Código de pedido o TO (ej. SO-2026-001)",
    "Unidades",
    "Tareas",
    "Picking al día",
    "No hay productos pendientes de recoger en el lote activo.",
    "No se pudo completar la operación de empaque",
    "Estamos validando el código escaneado.",
    "Escanea un pedido",
    "Introduce o escanea el código de barras para cargar el pedido que vas a empacar.",
    "No repitas el escaneo: primero vuelve a cargar el pedido para reconciliar las cantidades guardadas en el servidor.",
    "Despacho bloqueado",
    "Flask todavía no permite validar un paquete físico ni conciliar sus cantidades. El servidor crea un paquete sintético; no se confirmará el fulfillment hasta que exista el contrato de validación de paquete.",
    "No se pudo completar la operación",
    "Introduce o escanea el código de barras para cargar el pedido que vas a despachar.",
    "No repitas el envío: el resultado es incierto y debes reconciliar el pedido antes de volver a intentarlo.",
  ];

  it('provides Italian and English translations for picking, packing and shipping copy', () => {
    for (const key of keys) {
      expect(translate('it', key), 'Italian translation missing: ' + key).not.toBe(key);
      expect(translate('en', key), 'English translation missing: ' + key).not.toBe(key);
      expect(translate('es', key)).toBe(key);
    }
  });
});


describe('F1.11 users, permissions and warehouse management translations — batch 4', () => {
  const keys = [
  "Buscar por usuario, nombre o rol…",
  "usuarios",
  "CUENTA EXISTENTE",
  "NUEVA CUENTA",
  "Usuario",
  "Nueva contraseña (opcional)",
  "Contraseña",
  "Almacenes asignados",
  "Sin almacenes, el usuario no tendrá acceso a operaciones de almacén.",
  "Cargando almacenes",
  "Estamos recuperando los almacenes disponibles para asignación.",
  "Sin almacenes disponibles",
  "No hay almacenes disponibles para asignar.",
  "almacenes seleccionados",
  "Acceso a módulos móviles",
  "Funciones disponibles en las aplicaciones operativas.",
  "Ninguno",
  "Permisos del administrador web",
  "Acceso a páginas y capacidades especiales.",
  "ADMIN tiene acceso completo; los permisos individuales no se aplican.",
  "Cargando permisos",
  "Estamos recuperando los grants del usuario.",
  "Cuenta activa",
  "Las cuentas inactivas no pueden iniciar sesión.",
  "Exigir cambio de contraseña al iniciar sesión",
  "El usuario deberá cambiar su contraseña antes de acceder a las demás funciones.",
  "Guardar usuario",
  "AUTORIZACIÓN",
  "ADMIN tiene acceso total.",
  "Revocar todos",
  "Cargando usuarios",
  "Estamos recuperando las cuentas y sus permisos.",
  "Activo",
  "Inactivo",
  "No hay usuarios que coincidan.",
  "Eliminar usuario",
  "¿Seguro que deseas eliminar",
  "Esta acción no se puede deshacer.",
  "Gestiona los almacenes y consulta su estructura.",
  "Nuevo almacén",
  "Estamos recuperando el catálogo de almacenes.",
  "No se pudieron cargar los almacenes",
  "Sin almacenes",
  "No hay almacenes registrados.",
  "Código",
  "Zonas y ubicaciones",
  "Eliminar almacén",
  "¿Eliminar",
  "Solo será posible si no tiene inventario, ubicaciones ni zonas asociadas.",
  "Almacenamiento",
  "Preparación",
  "Zona temporal",
  "Despacho",
  "Volver a datos maestros",
  "Cargando almacén",
  "Estamos recuperando la estructura del almacén.",
  "No se pudo cargar el almacén",
  "Nueva zona",
  "Sin zonas.",
  "Ubicaciones asociadas",
  "Ver ubicaciones",
  "Quitar filtro",
  "Todas las zonas",
  "Filtrar por tipo",
  "Todos los tipos",
  "Buscar código o código de barras",
  "Exportando…",
  "Exportar CSV",
  "Nueva ubicación",
  "La creación de ubicaciones requiere permiso de Zonas para seleccionar una zona.",
  "Actualizando ubicaciones…",
  "Sin ubicaciones",
  "No hay ubicaciones para este filtro.",
  "Código de barras",
  "Zona",
  "Pasillo",
  "Orden de preparación",
  "Existencias",
  "asignadas",
  "Editar zona",
  "Activa",
  "Editar ubicación",
  "Seleccionar zona",
  "La zona actual se conserva. Cambiarla requiere permiso de Zonas.",
  "Nivel",
  "Posición",
  "Orden de ubicación",
  "Eliminar zona",
  "El backend rechazará la operación si aún tiene ubicaciones asociadas.",
  "Eliminar ubicación",
  "No puede tener existencias ni referencias de ubicaciones preferidas.",
  "Asignadas",
  "Esta ubicación no tiene existencias.",
  "Disponible",
  "Datos maestros",
  "Almacén seleccionado:",
  "Validando almacén",
  "Estamos comprobando el contexto operativo seleccionado.",
  "No se pudo validar el almacén",
  "Almacén no disponible",
  "No hay un almacén activo asignado para este usuario."
];

  it('provides Italian and English catalog entries for user, permission and warehouse workflows', () => {
    // Some valid translations are identical to their Spanish source (for example, "Zona").
    // Check catalog coverage rather than comparing translated text with the source string.
    expect(getTranslationCoverage('it', keys).missing).toEqual([]);
    expect(getTranslationCoverage('en', keys).missing).toEqual([]);
    for (const key of keys) {
      expect(translate('es', key)).toBe(key);
    }
  });
});


describe('F1.11 purchasing, suppliers and customers translations — batch 5', () => {
  const keys = [
    "Estamos consultando las órdenes del almacén seleccionado.",
    "No hay órdenes que coincidan con los filtros.",
    "No se pudieron cargar los proveedores",
    "Nombre del proveedor",
    "Persona de contacto",
    "Correo electrónico",
    "Dirección de envío / Remitente",
    "Proveedor activo",
    "Buscar proveedor",
    "Nombre, contacto o correo",
    "Cargando proveedores",
    "Estamos consultando el directorio de proveedores.",
    "Sin proveedores",
    "No hay proveedores con estos criterios.",
    "Desactivar",
    "proveedores",
    "Primera",
    "Última",
    "Detalle del proveedor",
    "Desactivar proveedor",
    "El proveedor dejará de aparecer como activo. Podrás consultarlo en el filtro Inactivos y reactivarlo editándolo.",
    "Esta acción eliminará permanentemente el proveedor y no se puede deshacer.",
    "Cargando clientes",
    "Estamos buscando clientes en los pedidos del almacén autorizado.",
    "Sin coincidencias",
    "No hay clientes para estos criterios de búsqueda.",
  ];

  it('provides Italian and English catalog entries for purchasing, supplier and customer workflows', () => {
    expect(getTranslationCoverage('it', keys).missing).toEqual([]);
    expect(getTranslationCoverage('en', keys).missing).toEqual([]);
    for (const key of keys) {
      expect(translate('es', key)).toBe(key);
    }
  });
});


describe('F1.11 sales orders translations — batch 6A', () => {
  const keys = [
    'Abrir',
    'Almacén ID',
    'Anulado',
    'Artículo ID',
    'Asignación actualizada. Cantidad reservada: ',
    'Asignada',
    'Añadir otro bin',
    'Bin ID',
    'Bins',
    'Cantidad actualizada y asignación liberada.',
    'Confirmar despacho de cantidades recogidas',
    'Confirmar liberación de inventario',
    'Crear RMA',
    'Crear devolución (RMA)',
    'Código o nombre del artículo',
    'Datos del pedido',
    'Despachando…',
    'Despachar disponible y crear backorder',
    'Despacho administrativo',
    'Devolver',
    'Direcciones',
    'El servidor bloqueó el despacho porque estas líneas no tienen una marca SHORT. Si confirmas, solo se despachará la cantidad ya recogida; el resto quedará sin enviar.',
    'Eliminar esta línea liberará las unidades reservadas de inventario.',
    'Empacada',
    'Enviada',
    'Estado del pedido revertido.',
    'Estamos recuperando los pedidos del almacén seleccionado.',
    'Eventos SHORT_PICK de los últimos 30 días.',
    'Faltante',
    'Faltantes que requieren confirmación',
    'Faltantes recientes',
    'Fecha de despacho',
    'Fulfillment parcial',
    'Fulfillment parcial registrado; se creó el pedido pendiente.',
    'Indica cantidades por cada línea enviada. Las cantidades máximas son informativas; el servidor valida las devoluciones permitidas.',
    'Indica unidades que no se podrán despachar. La operación despacha lo ya recogido, reduce las líneas originales y crea un backorder por el resto.',
    'La API exige al menos una línea. El artículo se valida en el servidor.',
    'La asignación no cambió: no había inventario disponible o se alcanzó el límite.',
    'Las tareas seleccionadas se liberan y devuelven unidades al bin. Las no seleccionadas permanecen recogidas; el servidor impide estados incompatibles.',
    'Liberar cantidades recogidas',
    'Liberar una unidad',
    'Línea 1',
    'Línea 2',
    'Línea eliminada y asignación liberada.',
    'Motivo / notas',
    'No hay faltantes registrados en el período.',
    'No hay pedidos relacionados.',
    'No hay stock disponible en ubicaciones de este almacén.',
    'No se encontraron pedidos para los filtros actuales.',
    'Nuevo estado',
    'Origen externo',
    'Pedido creado. Se muestran las cantidades asignadas por el servidor.',
    'Pedidos relacionados',
    'Pendiente de asignar',
    'Prioridad (0–10)',
    'RMA anulado.',
    'RMA creado correctamente.',
    'Recepción de devolución registrada.',
    'Recibir devolución',
    'Recogida',
    'Reducir la cantidad por debajo de lo reservado liberará la diferencia y requerirá volver a recogerla.',
    'Registrar picking',
    'Reservar una unidad',
    'Revertir estado',
    'Seleccionar artículo',
    'Sin asignar',
    'Sin pedidos',
    'Sistema de origen',
    'Solo liberar picking',
    'Tracking',
    'Vista',
    'pedidas',
    'recogidas',
    '¿Anular este RMA? Esta operación es exclusiva de ADMIN y deja el registro auditado.',
  ];

  it('provides Italian and English catalog entries and preserves Spanish source copy', () => {
    expect(getTranslationCoverage('it', keys).missing).toEqual([]);
    expect(getTranslationCoverage('en', keys).missing).toEqual([]);
    for (const key of keys) expect(translate('es', key)).toBe(key);
  });
});


describe('F1.11 backorders and backorder detail translations — batch 6B', () => {
  const keys = [
    "No tienes acceso al almacén seleccionado.",
    "El almacén o la cola seleccionada cambió. Vuelve a abrir la cancelación desde la cola actual.",
    "El almacén o la cola cambió, o el backorder ya no pertenece al contexto actual o su estado no permite cancelarlo.",
    "No se pudo cancelar el backorder.",
    "Backorder marcado como reembolsado. El pedido original no fue cancelado.",
    "Backorder cancelado. El pedido original no fue modificado.",
    "Pedidos retenidos por falta de inventario y pedidos que ya pueden continuar a despacho.",
    "Pedidos en esta cola",
    "Colas de pedidos pendientes",
    "Pedido, original, cliente o SKU",
    "La cola se limita al almacén seleccionado.",
    "No se pudieron cargar los backorders",
    "Cargando backorders",
    "Estamos consultando los pedidos pendientes y su disponibilidad.",
    "Sin pedidos pendientes",
    "No hay resultados para este filtro.",
    "No hay pedidos esperando inventario.",
    "No hay pedidos listos para despacho.",
    "Backorder",
    "Días pendientes",
    "Disponible desde",
    "Artículos pendientes",
    "Fecha estimada",
    "No se encontró una orden de compra abierta para este artículo en este almacén.",
    "Cancelar backorder",
    "Para abrir el detalle o cancelar necesitas el permiso Pedidos de venta.",
    "Se cancelará únicamente el backorder",
    "El pedido original",
    "no se cancelará por esta acción.",
    "El servidor validará que sea un backorder cancelable, comprobará su pedido original y aplicará la liberación operativa correspondiente. Las órdenes POS sin padre no pueden cancelarse desde esta acción.",
    "Solicitado por el cliente",
    "Conservar backorder",
    "Volver a pedidos pendientes",
    "Verificando permisos…",
    "Permiso adicional requerido",
    "La cola de backorders está disponible, pero el detalle y la cancelación utilizan las operaciones de Sales Orders. Necesitas el permiso Pedidos de venta para continuar.",
    "Cargando backorder",
    "Estamos recuperando el pedido pendiente y sus líneas.",
    "No se pudo cargar el backorder",
    "Almacén no autorizado",
    "No tienes acceso al almacén de este pedido.",
    "Cliente no especificado",
    "Relación del pedido",
    "Pedido pendiente",
    "Abrir pedido original",
    "Estado del pedido original",
    "Este pedido no tiene una relación de pedido padre disponible. Puede ser una orden POS retenida por falta de stock y no es cancelable mediante la operación específica de backorders.",
    "Pendiente desde",
    "Disponible para despacho desde",
    "Unidades pendientes",
    "Unidades resueltas",
    "El detalle no contiene líneas.",
    "Reservado",
    "Resuelto",
    "El historial de auditoría requiere el permiso Auditoría o Revisión de fraude.",
    "Este pedido aparece en la cola por falta de inventario, pero no es una orden de tipo backorder con pedido padre. El endpoint de cancelación específica no lo admite.",
    "El pedido original está cancelado. La cancelación en cascada debe dejar este backorder en estado terminal; no se permite ejecutar otra cancelación.",
    "Un backorder enviado no puede cancelarse por esta operación.",
    "Este estado no mantiene reservas de inventario; la cancelación no requiere liberar cantidades recogidas.",
    "Si existen reservas activas, el servidor liberará las cantidades asignadas y las tareas pendientes.",
    "El servidor restaurará las cantidades recogidas/empacadas en la ubicación de recepción predeterminada y limpiará el estado operativo de las líneas.",
    "Backorder no encontrado",
    "No se encontró el pedido pendiente solicitado.",
  ];

  it('provides Italian and English catalog entries and preserves Spanish source copy', () => {
    expect(getTranslationCoverage('it', keys).missing).toEqual([]);
    expect(getTranslationCoverage('en', keys).missing).toEqual([]);
    for (const key of keys) expect(translate('es', key)).toBe(key);
  });
});


describe('F1.11 returns/RMA and refunds translations — batch 6C', () => {
  const keys = [
    "Anulada",
    "Autorizar una devolución",
    "Busca un pedido enviado. El sistema descuenta las cantidades ya autorizadas en otros RMA; Flask vuelve a validar el límite de forma transaccional.",
    "Buscar pedidos enviados",
    "Buscar por número o cliente",
    "Buscar reembolso",
    "Cargando devoluciones",
    "Cargando reembolsos",
    "Consulta administrativa",
    "Debe realizarse desde el POS. Esta vista solo consulta el registro administrativo y no modifica pagos ni inventario.",
    "Detalle de nota de crédito",
    "Detalle del reembolso",
    "Devoluciones RMA del pedido original",
    "Ejecución del reembolso",
    "El historial de recepciones se oculta a usuarios no ADMIN porque el endpoint Flask no aplica warehouse scope.",
    "El importe almacenado no tiene el signo o valor esperado",
    "Esta pantalla no emite ni repite reembolsos. La devolución del dinero debe ejecutarse en el POS mediante el flujo de pago correspondiente.",
    "Estamos consultando las devoluciones registradas.",
    "Estamos recuperando las notas de crédito y sus líneas.",
    "Este RMA está anulado. Las operaciones de recepción y anulación permanecen bloqueadas.",
    "Fecha registrada",
    "Filtrar por estado",
    "Importe del crédito",
    "Inconsistencia del crédito: el importe debe ser negativo y las cantidades de sus líneas también. Verifica el registro en el POS y el libro contable.",
    "La cantidad máxima se calcula como enviado menos devoluciones RMA no anuladas.",
    "La consulta de relaciones entre pedidos está limitada a ADMIN porque el endpoint /related no aplica warehouse scope.",
    "La creación y recepción de RMA está temporalmente limitada a ADMIN: los endpoints Flask actuales no aplican warehouse scope en esas mutaciones ni en la consulta de relaciones.",
    "La edición de memo requiere el grant fraud en el contrato Flask actual.",
    "La recepción física requiere ADMIN hasta que Flask aplique aislamiento por almacén en el endpoint receive-return.",
    "La relación se establece a través del pedido original; no existe un vínculo directo entre esta nota de crédito y una RMA específica.",
    "La respuesta de creación fue incierta y el backend no ofrece idempotencia para create-rma. No vuelvas a enviar la solicitud en esta sesión; verifica la lista de RMA antes de reintentar tras recargar.",
    "Las notas de crédito parciales se relacionan con el pedido original. Se muestran juntas para facilitar la conciliación.",
    "Líneas de la nota de crédito",
    "Motivo / nota",
    "No hay líneas en esta nota de crédito",
    "No hay otros reembolsos registrados para este pedido",
    "No hay una RMA asociada al pedido original",
    "No se encontraron reembolsos",
    "No se pudieron cargar las devoluciones",
    "No se pudieron cargar los reembolsos",
    "RMA",
    "Recepción y stock: receive-return registra la recepción e incrementa inventario en el bin elegido dentro de la misma operación. El backend no ofrece clasificación vendible/dañado/cuarentena ni descarte independiente; no se ejecutan esas decisiones desde esta pantalla.",
    "Reembolsos del mismo pedido",
    "Registro administrativo de notas de crédito generadas por el POS.",
    "Solicitar",
    "Valor almacenado",
    "Ya autorizado"
];

  it('provides Italian and English catalog entries and preserves Spanish source copy', () => {
    expect(getTranslationCoverage('it', keys).missing).toEqual([]);
    expect(getTranslationCoverage('en', keys).missing).toEqual([]);
    for (const key of keys) expect(translate('es', key)).toBe(key);
  });
});


describe('F1.11 transfer orders and inter-warehouse transfers translations — batch 6D', () => {
  const keys = [
    "Transferencias internas",
    "Traslada inventario entre almacenes con preparación, revisión y aprobación controladas.",
    "Nueva transferencia · no disponible",
    "La ejecución de transferencias está temporalmente deshabilitada. Flask aún no ofrece reserva exacta por línea/bin, despacho, inventario en tránsito, recepción y put-away como operaciones separadas. El historial sigue disponible en modo consulta.",
    "No se pudieron cargar las transferencias",
    "Transferencia creada",
    "líneas registradas",
    "Se reservaron cantidades parciales por falta de stock disponible. Revisa los faltantes antes de iniciar el picking.",
    "Comprometido",
    "Descargar faltantes CSV",
    "Crear transferencia",
    "Una orden representa un único almacén origen y un único destino.",
    "Almacén origen",
    "Seleccionar origen",
    "Almacén destino",
    "Seleccionar destino",
    "Notas",
    "Archivo CSV",
    "columnas: sku, quantity",
    "Líneas de artículos",
    "Puedes cargar un CSV o pegar las filas directamente. Se admite encabezado sku,quantity.",
    "filas detectadas",
    "Cantidad",
    "Creando…",
    "Crear y reservar",
    "Todos",
    "Destino",
    "Órdenes de traslado",
    "registros",
    "Página",
    "Estamos consultando los movimientos entre almacenes.",
    "Sin transferencias",
    "No hay transferencias para los filtros seleccionados.",
    "Orden",
    "Creada por",
    "DETALLE DE TRANSFERENCIA",
    "Hay un envío pendiente de aprobación. Debe aprobarse o rechazarse antes de iniciar otra preparación o enviar más cantidades.",
    "Eliminar",
    "Iniciar picking",
    "Ver progreso de preparación",
    "Enviar resultado de picking",
    "Resumen de cantidades",
    "Recogido",
    "Aprobado / transferido",
    "Reserva pendiente de liberar o aprobar",
    "Recogido pendiente de aprobación",
    "Faltante inicial",
    "Líneas de transferencia",
    "Artículo",
    "Aprobado",
    "Reserva pendiente",
    "Por aprobar",
    "Acción",
    "Cerrar faltante",
    "Progreso del picker",
    "Envíos para aprobación",
    "Todavía no hay envíos de picking para revisar.",
    "Enviado por",
    "Aprobado por",
    "Rechazado el",
    "Cantidades incluidas en esta aprobación",
    "Snapshot del envío",
    "El servidor no incluyó lines_snapshot en esta respuesta; no se puede reconstruir el contenido histórico de este envío.",
    "Aprobar y mover inventario",
    "Motivo de rechazo (opcional)",
    "Rechazar",
    "Movimientos entre almacenes",
    "Transfiere existencias entre almacenes autorizados con registro transaccional e idempotente.",
    "La transferencia directa está deshabilitada en este recorrido. El endpoint actual mueve inventario inmediatamente y no mantiene mercancía en tránsito ni ofrece recepción/put-away separados. El historial permanece disponible en consulta.",
    "No se pudieron cargar los movimientos",
    "Selecciona un almacén",
    "Ubicación origen",
    "Busca código de ubicación",
    "Buscando ubicaciones…",
    "No hay ubicaciones coincidentes en este almacén.",
    "Ubicación destino",
    "Busca por SKU o nombre (mín. 2 caracteres)",
    "Buscando productos…",
    "No se encontraron productos.",
    "Motivo",
    "Procesando…",
    "Transferir inventario",
    "Todos los almacenes autorizados",
    "Limpiar filtros",
    "Cargando movimientos",
    "Sin movimientos",
    "No hay movimientos que coincidan con los filtros.",
    "Responsable",
  ];

  it('provides Italian and English catalog entries and preserves Spanish source copy', () => {
    expect(getTranslationCoverage('it', keys).missing).toEqual([]);
    expect(getTranslationCoverage('en', keys).missing).toEqual([]);
    for (const key of keys) expect(translate('es', key)).toBe(key);
  });
});


describe('F1.11 API tokens and integration platform translations — batch 6E', () => {
  const keys = [
    "La rotación invalida el secreto anterior. ¿Continuar?",
    "La revocación impedirá usar este token. Esta acción no se puede deshacer. ¿Continuar?",
    "La eliminación borra permanentemente el registro del token. ¿Continuar?",
    "Emisión, rotación, revocación y control de scopes.",
    "Nuevo token",
    "Secreto generado — solo se muestra esta vez",
    "Cópialo y guárdalo ahora. No puede recuperarse desde el listado; si lo pierdes tendrás que rotar el token.",
    "Ya lo he guardado · Ocultar",
    "Crear token",
    "Expira el (opcional)",
    "Almacenes autorizados",
    "Sin almacenes seleccionados, el token no tendrá acceso a ningún almacén.",
    "No hay almacenes disponibles.",
    "Tipos de evento",
    "Lista permitida para eventos salientes.",
    "Endpoints salientes",
    "Selecciona al menos un endpoint o configura un origen y recursos entrantes.",
    "Permisos entrantes",
    "Ninguno (token solo saliente)",
    "El origen y los recursos entrantes deben configurarse juntos.",
    "Permitir mapping overrides",
    "Cargando tokens",
    "Estamos consultando los tokens de integración.",
    "Sin tokens",
    "No hay tokens registrados.",
    "Eventos / Endpoints",
    "Origen entrante",
    "Expiración",
    "Rotación",
    "Último uso",
    "Rotar",
    "Canales de integración y su estado operativo.",
    "Nuevo canal",
    "No se pudieron cargar los canales",
    "Crear",
    "Cargando canales",
    "Estamos recuperando los canales de integración.",
    "Sin canales",
    "Todavía no hay canales de integración registrados.",
    "Nuevo grupo",
    "No se pudo cargar la configuración",
    "Cargando conectores",
    "Estamos recuperando conectores y consumer groups.",
    "Nuevo conector",
    "Sin conectores",
    "Sin consumer groups",
    "No hay grupos de consumo registrados.",
    "Editar conector",
    "No se pudieron cargar los conectores",
    "Estamos recuperando la configuración de integración.",
    "Webhooks de notificación operativa.",
    "Nueva notificación",
    "No se pudieron cargar las notificaciones",
    "URL",
    "Cargando notificaciones",
    "Estamos recuperando las notificaciones.",
    "Sin notificaciones",
    "No hay notificaciones para mostrar.",
    "Probar",
    "No se pudieron cargar las suscripciones",
    "Cargando webhooks",
    "Estamos recuperando las suscripciones webhook.",
    "Sin suscripciones",
    "No hay suscripciones webhook registradas.",
    "El lote supera el límite de seguridad. Confirma explícitamente para reintentarlo.",
  ];

  it('provides Italian and English catalog entries and preserves Spanish source copy', () => {
    expect(getTranslationCoverage('it', keys).missing).toEqual([]);
    expect(getTranslationCoverage('en', keys).missing).toEqual([]);
    for (const key of keys) expect(translate('es', key)).toBe(key);
  });

  it('translates English-origin connector labels in Spanish', () => {
    expect(translate('es', 'Connector Registry')).toBe('Registro de conectores');
    expect(translate('es', 'Consumer Groups')).toBe('Grupos de consumo');
    expect(translate('es', 'Group ID')).toBe('ID del grupo');
  });
});


describe('F1.11 inventory, POS, settings and administration translations — consolidated batches 6F–6G', () => {
  const keys = [
    "Revisión de ajustes",
    "Revisa las diferencias pendientes antes de modificar las existencias.",
    "Consulta el historial de ajustes y las decisiones de conteo del almacén.",
    "Se requiere preview autoritativo del servidor",
    "Ajuste directo no disponible",
    "No se pudieron cargar los ajustes",
    "Ajuste directo temporalmente deshabilitado",
    "El servidor aplica el ajuste inmediatamente y no ofrece una operación de preview. Para evitar cambios sin revisar su impacto y sin una confirmación respaldada por el servidor, esta acción permanecerá deshabilitada. El historial y la revisión de ajustes de conteo siguen disponibles.",
    "Pendientes de revisión",
    "Registro de ajustes",
    "Aprobados",
    "Rechazados",
    "Cargando ajustes",
    "Estamos recuperando el historial de ajustes del almacén.",
    "Sin ajustes",
    "No existen ajustes pendientes en este almacén.",
    "Prueba otro estado o registra un ajuste directo.",
    "Diferencia",
    "Salida",
    "Código de motivo",
    "Motivo / justificación",
    "Rechazar ajuste",
    "Aprobar y aplicar",
    "Nuevo producto",
    "Buscar por SKU, nombre, UPC o MPN…",
    "Cargando productos",
    "Estamos recuperando el catálogo de artículos.",
    "Catálogo vacío",
    "UPC",
    "MPN",
    "Archivado",
    "Archivar",
    "Restaurar",
    "Editar producto",
    "Descripción",
    "Peso (lbs)",
    "Punto de reposición",
    "Sin configurar",
    "Cantidad de reposición",
    "Bin por defecto (ID)",
    "Cargando detalle",
    "Estamos recuperando la información del producto.",
    "Códigos de barras alternativos",
    "Largo (in)",
    "Ancho (in)",
    "Alto (in)",
    "Control por lote",
    "Control por número de serie",
    "Los registros de inventario recibidos no identifican su almacén. No pueden atribuirse al almacén seleccionado ni interpretarse como sus existencias exclusivas.",
    "Sin existencias.",
    "Eliminar producto",
    "El producto y sus datos asociados se eliminarán de forma permanente. No se puede eliminar si tiene inventario o historial de pedidos.",
    "Resumen de ventas, reembolsos y transacciones del punto de venta.",
    "Filtrar terminal",
    "ID de usuario",
    "Comparación con día anterior",
    "ventas",
    "Comparación semanal",
    "Esta semana",
    "Semana anterior",
    "Medios de pago",
    "Sin datos",
    "Terminales activas",
    "Cargando resumen POS",
    "Estamos calculando el resumen de actividad del punto de venta.",
    "Cargando transacciones",
    "Estamos recuperando las transacciones del período.",
    "Sin transacciones",
    "Cliente ocasional",
    "Detalle de transacción",
    "Tipo / Estado",
    "Método de pago",
    "Referencia externa",
    "Abrir Sales Order",
    "¿Eliminar esta ubicación preferida?",
    "No se pudieron cargar las ubicaciones preferidas",
    "Cargando ubicaciones…",
    "ubicaciones",
    "Cargando ubicaciones preferidas",
    "Estamos recuperando las asignaciones y el catálogo de ubicaciones.",
    "Sin ubicaciones preferidas",
    "Parámetros operativos y comportamiento de la plataforma.",
    "Configuración global del sistema: estos valores no se guardan por almacén.",
    "Cambios sin guardar",
    "Descartar",
    "Ajustes guardados correctamente.",
    "Cargando configuración",
    "Estamos recuperando la configuración del sistema.",
    "No se puede editar la configuración sin cargar primero los valores del servidor.",
    "Reintentar carga",
    "Activado",
    "Desactivado",
    "ID del bin",
    "JSON de canales: corrige el formato para continuar",
    "Origin",
    "Label",
    "Añadir canal",
    "Confirmar cambios sensibles",
    "Estos cambios pueden alterar el flujo operativo o la visibilidad de funciones. Revisa los ajustes antes de aplicarlos:",
    "Confirmar y guardar",
    "Registro de auditoría",
    "Historial de acciones operativas y de seguridad. Los eventos son de solo lectura.",
    "Actor / usuario",
    "Nombre de usuario",
    "Filas por página",
    "Cargando auditoría",
    "Estamos recuperando los eventos de auditoría.",
    "Sin eventos",
    "No hay eventos para los filtros seleccionados.",
    "Actor",
    "Contexto",
    "Dispositivo",
    "Evento de auditoría",
    "Metadata / contexto",
    "Los valores sensibles identificados se ocultan antes de mostrarse. El registro no permite modificar ni eliminar eventos.",
    "No se pudieron cargar los registros",
    "Cargando registros",
    "Estamos consultando la operación seleccionada.",
    "Sin registros",
    "No hay registros para mostrar con los filtros actuales."
  ];

  it('provides Italian and English catalog entries and preserves Spanish source copy', () => {
    expect(getTranslationCoverage('it', keys).missing).toEqual([]);
    expect(getTranslationCoverage('en', keys).missing).toEqual([]);
    for (const key of keys) expect(translate('es', key)).toBe(key);
  });
});
