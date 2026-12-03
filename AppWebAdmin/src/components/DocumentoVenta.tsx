import { codigo, fecha, type Pedido } from '../domain';
import { centimos, detalleDocumentoVenta, fechaDocumento, horaDocumento, importeDocumento, type SedeDocumento, type TipoDocumentoVenta } from '../documentosVenta';
import '../documentosVenta.css';

/** La misma composición sirve como vista previa y como documento aislado de impresión. */
export default function DocumentoVenta({ pedido, sede, tipo }: { pedido: Pedido; sede: SedeDocumento; tipo: TipoDocumentoVenta }) {
  const d = detalleDocumentoVenta(pedido);
  const momento = fecha(pedido.timestamp);
  return <article className={`documento-venta documento-${tipo}`} aria-label={tipo === 'ticket' ? 'Ticket de venta' : 'Nota de venta'}>
    <header className="documento-cabecera">
      <img src={`${import.meta.env.BASE_URL}yalaza-logo.png`} alt="Yalaza's" />
      <div><strong className="documento-marca">YALAZA'S</strong><span>{sede.name}</span>{sede.address && <span>{sede.address}</span>}</div>
      <div className="documento-referencia"><h3>{tipo === 'ticket' ? 'TICKET DE VENTA' : 'NOTA DE VENTA'}</h3><strong>{tipo === 'ticket' ? codigo(pedido.id) : d.referencia}</strong><span>Documento interno</span></div>
    </header>
    <div className={`documento-situacion ${d.pagado ? 'documento-pagado' : ''}`}><strong>{d.pago}</strong><span>{d.estado}</span></div>
    <section className="documento-datos">
      <div><span>Pedido / fecha</span><strong>{codigo(pedido.id)}</strong><p>{momento ? `${fechaDocumento(momento)} · ${horaDocumento(momento)}` : 'Fecha no registrada'}</p><p>{d.canal}{pedido.serviceType === 'MESA' ? ` · Mesa ${pedido.tableNumber}` : ''}</p></div>
      <div><span>Cliente</span><strong>{pedido.customerName || 'Cliente de mostrador'}</strong>{pedido.phone && <p>{pedido.phone}</p>}
        {pedido.serviceType !== 'MESA' && pedido.address && <p>{pedido.address}</p>}{pedido.reference && <p>Referencia: {pedido.reference}</p>}</div>
    </section>
    <table className="documento-productos"><thead><tr><th>Producto / detalle</th><th>Cant.</th><th>Importe</th></tr></thead><tbody>
      {pedido.items.map((item, i) => <tr key={`${item.productId}-${i}`}><td><strong>{item.name}</strong>
        {item.selectedSauces?.length ? <small>Salsas: {item.selectedSauces.join(', ')}</small> : null}
        {item.notes && <small>Nota: {item.notes}</small>}</td><td>{item.quantity}</td><td>{importeDocumento(centimos(item.subtotal))}</td></tr>)}
    </tbody></table>
    <section className="documento-totales"><div><span>Subtotal de productos</span><strong>{importeDocumento(d.productos)}</strong></div>
      <div><span>Delivery</span><strong>{importeDocumento(d.delivery)}</strong></div>
      {!!d.ajuste && <div><span>Ajuste registrado del pedido</span><strong>{importeDocumento(d.ajuste)}</strong></div>}
      <div className="documento-total"><span>TOTAL</span><strong>{importeDocumento(d.total)}</strong></div></section>
    <section className="documento-pago"><strong>Información del pago</strong><p>{pedido.paymentMethod || 'Sin definir'} · {d.pago}</p>
      {pedido.paymentMethod === 'EFECTIVO' && <><p>{d.pagado ? 'Efectivo recibido' : 'Monto declarado'}: {importeDocumento(centimos(pedido.paymentAmount))}</p>
        <p>{d.pagado ? 'Vuelto registrado' : 'Vuelto previsto'}: {importeDocumento(centimos(pedido.paymentChange))}</p></>}
      {pedido.waiterName && <p>Mesero: {pedido.waiterName}</p>}{pedido.deliveryDriverName && <p>Repartidor: {pedido.deliveryDriverName}</p>}
      {pedido.receiptNumber && <p>Boleta fiscal asociada: {pedido.receiptNumber}</p>}
    </section>
    {pedido.comment && <section className="documento-observacion"><strong>Observaciones</strong><p>{pedido.comment}</p></section>}
    <footer className="documento-pie"><strong>¡Gracias por tu preferencia!</strong><p>Documento interno. No sustituye una boleta o factura.</p><small>ID del pedido: {pedido.id}</small></footer>
  </article>;
}
