import { doc, onSnapshot, runTransaction, serverTimestamp, type Firestore, type Unsubscribe } from 'firebase/firestore';
import { leerComprobante, mismaRevision, type CambioComprobante, type RevisionComprobante } from './comprobantes.ts';

/** Se escucha exclusivamente el documento privado del pedido abierto y se libera al cerrar. */
export function escucharComprobantePrivado(firestore: Firestore, pedidoId: string,
  alCambiar: (cambio: CambioComprobante) => void, alError: (error: Error) => void): Unsubscribe {
  return onSnapshot(doc(firestore, 'orders', pedidoId, 'privado', 'comprobante'),
    { includeMetadataChanges: true }, snapshot => {
      try {
        const confirmadoServidor = !snapshot.metadata.fromCache && !snapshot.metadata.hasPendingWrites;
        alCambiar({ confirmadoServidor,
          comprobante: snapshot.exists() ? leerComprobante(pedidoId, snapshot.data(), confirmadoServidor) : null });
      } catch (error) { alError(error instanceof Error ? error : new Error('No se pudo leer la imagen.')); }
    }, alError);
}

/** La revisión relee pedido y evidencia en una transacción; las reglas autorizan al administrador. */
export async function revisarComprobantePrivado(firestore: Firestore, pedidoId: string,
  aprobar: boolean, adminUid: string, vista: RevisionComprobante): Promise<void> {
  if (!adminUid || vista.pedidoId !== pedidoId) throw new Error('Abre el comprobante de este pedido antes de revisarlo.');
  const pedidoRef = doc(firestore, 'orders', pedidoId);
  const imagenRef = doc(firestore, 'orders', pedidoId, 'privado', 'comprobante');
  await runTransaction(firestore, async tx => {
    const [pedido, documento] = await Promise.all([tx.get(pedidoRef), tx.get(imagenRef)]);
    if (!pedido.exists() || !documento.exists()) throw new Error('Este pedido aún no tiene un comprobante disponible.');
    const datos = pedido.data();
    if (!['YAPE', 'PLIN', 'TRANSFERENCIA'].includes(datos.paymentMethod)
      || datos.paymentProofStatus !== 'EN_REVISION' || datos.paymentStatus !== 'PENDIENTE'
      || datos.status === 'CANCELADO') throw new Error('Este pago ya fue revisado o el pedido cambió.');
    const actual = leerComprobante(pedidoId, documento.data(), true);
    if (!mismaRevision(actual.revision, vista)) {
      throw new Error('El cliente envió otro comprobante. Revisa la imagen actualizada antes de confirmar.');
    }
    tx.update(pedidoRef, aprobar ? {
      paymentProofStatus: 'APROBADO', paymentStatus: 'PAGADO',
      paymentVerifiedBy: adminUid, paymentVerifiedAt: serverTimestamp(),
    } : { paymentProofStatus: 'RECHAZADO' });
  });
}
