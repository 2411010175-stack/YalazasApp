import type { Pedido } from '../domain';
import { tieneRevisionDigital } from '../comprobantes';

/** El estado de la foto procede de paymentProofStatus, nunca del número de boleta. */
export default function AccesoComprobantePago({ pedido, abrir }: { pedido: Pedido; abrir: () => void }) {
  if (!tieneRevisionDigital(pedido)) return <span className="muted-label">{pedido.paymentStatus === 'PAGADO'
    ? 'Cobro confirmado' : pedido.paymentMethod === 'EFECTIVO' ? 'Cobro en efectivo' : 'Cobro presencial'}</span>;
  const recibido = pedido.paymentProofStatus === 'EN_REVISION';
  const aprobado = pedido.paymentStatus === 'PAGADO';
  const rechazado = pedido.paymentProofStatus === 'RECHAZADO';
  return <div className="acceso-comprobante">
    <span className={`estado estado-${aprobado ? 'entregado' : rechazado ? 'cancelado' : recibido ? 'revision' : 'neutro'}`}>
      {aprobado ? 'Pago validado' : rechazado ? 'Nueva imagen solicitada' : recibido ? 'Comprobante enviado' : 'Esperando imagen'}
    </span>
    {recibido && !aprobado && pedido.status !== 'CANCELADO' && <span className="acceso-comprobante-pendiente">Pendiente de validación</span>}
    <button type="button" className={`btn ${recibido && !aprobado ? 'btn-yalaza' : 'btn-borde'}`} onClick={abrir}>
      <i className="bi bi-image me-2" aria-hidden="true" />
      {recibido && !aprobado && pedido.status !== 'CANCELADO' ? 'Revisar comprobante'
        : pedido.paymentProofStatus ? 'Ver comprobante' : 'Consultar comprobante'}
    </button>
  </div>;
}
