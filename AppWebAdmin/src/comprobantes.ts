import { Bytes, Timestamp } from 'firebase/firestore';
import type { Pedido } from './domain';

/** Los cobros presenciales ya pagados no requieren una foto del cliente. */
export function tieneRevisionDigital(pedido: Pick<Pedido, 'paymentMethod' | 'paymentProofStatus' | 'paymentStatus' | 'serviceType' | 'status'>): boolean {
  return ['YAPE', 'PLIN', 'TRANSFERENCIA'].includes(pedido.paymentMethod)
    && (!!pedido.paymentProofStatus || (pedido.paymentStatus === 'PENDIENTE' && pedido.serviceType !== 'MESA' && pedido.status !== 'CANCELADO'));
}

/** Referencia en memoria a la imagen que realmente se abrió, no una URL pública. */
export interface RevisionComprobante {
  pedidoId: string;
  imagen: Bytes;
  subidoPor: string;
  subidoEn: Timestamp;
}

export interface ComprobantePrivado {
  archivo: Blob;
  revision: RevisionComprobante;
  confirmadoServidor: boolean;
}

export interface CambioComprobante {
  comprobante: ComprobantePrivado | null;
  confirmadoServidor: boolean;
}

/** Android guarda Blob de Firestore; el SDK web lo recibe como Bytes. */
export function leerComprobante(pedidoId: string, datos: Record<string, unknown>, confirmadoServidor: boolean): ComprobantePrivado {
  if (!(datos.imagen instanceof Bytes)) throw new Error('El comprobante no contiene una imagen válida.');
  const bytes = datos.imagen.toUint8Array();
  if (!bytes.length || bytes.length > 716800) throw new Error('La imagen del comprobante está vacía o supera el tamaño permitido.');
  if (datos.mime !== 'image/jpeg') throw new Error('El comprobante no está guardado como una fotografía JPEG.');
  if (!(datos.subidoEn instanceof Timestamp) || typeof datos.subidoPor !== 'string' || !datos.subidoPor) {
    throw new Error('El comprobante no tiene los datos de envío necesarios para revisarlo.');
  }
  return {
    archivo: new Blob([new Uint8Array(bytes)], { type: 'image/jpeg' }),
    revision: { pedidoId, imagen: datos.imagen, subidoPor: datos.subidoPor, subidoEn: datos.subidoEn },
    confirmadoServidor,
  };
}

/** Evita aprobar una imagen nueva mientras otro administrador sigue viendo la anterior. */
export function mismaRevision(actual: RevisionComprobante, vista: RevisionComprobante): boolean {
  return actual.pedidoId === vista.pedidoId && actual.subidoPor === vista.subidoPor
    && actual.subidoEn.isEqual(vista.subidoEn) && actual.imagen.isEqual(vista.imagen);
}

export function mensajeErrorComprobante(error: unknown): string {
  const codigo = (error as { code?: string } | null)?.code ?? '';
  if (codigo.includes('permission-denied') || codigo.includes('unauthenticated')) {
    return 'Tu sesión no tiene permiso para ver este comprobante. Vuelve a iniciar sesión como administrador o solicita revisar los permisos del sistema.';
  }
  if (codigo.includes('unavailable') || codigo.includes('deadline-exceeded')) {
    return 'No pudimos conectar con el servidor. Revisa tu conexión a Internet y pulsa Reintentar.';
  }
  return error instanceof Error ? error.message : 'No se pudo abrir el comprobante. Inténtalo de nuevo.';
}
