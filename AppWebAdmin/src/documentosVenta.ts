import { canal, codigo, nombreEstado, ventaRealizada, type Pedido } from './domain.ts';

export type TipoDocumentoVenta = 'ticket' | 'nota';
export interface SedeDocumento { name: string; address: string }
export interface FiltrosReporteVentas { desde: string; hasta: string; metodo: string; canal: string; estado: string; busqueda: string }
export const sedeDocumentoInicial: SedeDocumento = { name: "Yalaza's", address: '' };
export const centimos = (importe: number) => Math.round((Number.isFinite(importe) ? importe : 0) * 100);
export const importeDocumento = (valor: number) => `S/ ${(valor / 100).toLocaleString('es-PE', { minimumFractionDigits: 2, maximumFractionDigits: 2 })}`;
export const fechaDocumento = (valor: Date) => valor.toLocaleDateString('es-PE', { timeZone: 'America/Lima', day: '2-digit', month: '2-digit', year: 'numeric' });
export const horaDocumento = (valor: Date) => valor.toLocaleTimeString('es-PE', { timeZone: 'America/Lima', hour: '2-digit', minute: '2-digit', hour12: false });

/** Presenta los importes históricos; no consulta el precio actual ni vuelve a cobrar el pedido. */
export function detalleDocumentoVenta(pedido: Pedido) {
  const productos = pedido.items.reduce((s, i) => s + centimos(i.subtotal), 0);
  const delivery = centimos(pedido.deliveryFee);
  const total = centimos(pedido.total);
  return { productos, delivery, total, ajuste: total - productos - delivery,
    referencia: `NV-${codigo(pedido.id).slice(1)}`, canal: canal(pedido), estado: nombreEstado(pedido.status),
    pagado: pedido.paymentStatus === 'PAGADO',
    pago: pedido.paymentStatus === 'PAGADO' ? 'Pago confirmado'
      : pedido.paymentProofStatus === 'EN_REVISION' ? 'Pago en revisión' : 'Pago pendiente',
  };
}

/** Solo entregados y pagados son ventas realizadas; los demás importes se informan por separado. */
export function resumenReporteVentas(pedidos: Pedido[]) {
  const realizadas = pedidos.filter(ventaRealizada);
  const pendientes = pedidos.filter(p => p.status !== 'CANCELADO' && p.paymentStatus !== 'PAGADO');
  const cobradosEnCurso = pedidos.filter(p => p.status !== 'CANCELADO' && p.status !== 'ENTREGADO' && p.paymentStatus === 'PAGADO');
  const porMetodo = ['EFECTIVO', 'YAPE', 'PLIN', 'TRANSFERENCIA', 'TARJETA'].map(metodo => ({ metodo,
    cantidad: realizadas.filter(p => p.paymentMethod === metodo).length,
    importe: realizadas.filter(p => p.paymentMethod === metodo).reduce((s, p) => s + centimos(p.total), 0),
  }));
  const otros = realizadas.filter(p => !porMetodo.some(m => m.metodo === p.paymentMethod));
  if (otros.length) porMetodo.push({ metodo: 'OTROS', cantidad: otros.length, importe: otros.reduce((s, p) => s + centimos(p.total), 0) });
  return { cantidad: pedidos.length, realizadas: realizadas.length,
    ventas: realizadas.reduce((s, p) => s + centimos(p.total), 0),
    delivery: realizadas.reduce((s, p) => s + centimos(p.deliveryFee), 0),
    pendientes: pendientes.reduce((s, p) => s + centimos(p.total), 0), cantidadPendientes: pendientes.length,
    cobradosEnCurso: cobradosEnCurso.reduce((s, p) => s + centimos(p.total), 0),
    anulados: pedidos.filter(p => p.status === 'CANCELADO').length, porMetodo,
  };
}
