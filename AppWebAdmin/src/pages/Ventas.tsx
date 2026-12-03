import { useEffect, useMemo, useRef, useState } from 'react';
import {
  canal, codigo, dinero, fecha, fechaCorta, horaCorta, nombreEstado, pagoEnRevision,
  prioridad, type Datos, type Pedido,
} from '../domain';
import { cambiarEstadoPedido } from '../repository';
import RevisionComprobantePago, { type ServicioComprobantes } from '../components/RevisionComprobantePago';
import AccesoComprobantePago from '../components/AccesoComprobantePago';
import { tieneRevisionDigital } from '../comprobantes';
import DocumentoVenta from '../components/DocumentoVenta';
import { sedeDocumentoInicial, type SedeDocumento, type TipoDocumentoVenta } from '../documentosVenta';
import { descargarPDFVenta, imprimirDocumentoVenta, obtenerLogoDocumento } from '../salidaDocumentosVenta';
import { EncabezadoPagina, Estado, Modal, Tarjeta, Vacio, botonBorde, botonSuave } from '../ui';

const localISO = (d: Date) => `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`;
type Ejecutar = (accion: () => Promise<unknown>, exito: string) => Promise<boolean>;

export default function Ventas({ datos, uid, demo, ejecutar, busquedaInicial = '', pedidoInicialId, servicioComprobantes, sede = sedeDocumentoInicial }: {
  datos: Datos; uid: string; demo: boolean; ejecutar: Ejecutar; busquedaInicial?: string; pedidoInicialId?: string | null; servicioComprobantes?: ServicioComprobantes; sede?: SedeDocumento;
}) {
  const [desde, setDesde] = useState('');
  const [hasta, setHasta] = useState('');
  const [rapido, setRapido] = useState('Todo');
  const [metodo, setMetodo] = useState('Todos');
  const [filtroCanal, setFiltroCanal] = useState('Todos');
  const [estado, setEstado] = useState('Todos');
  const [busqueda, setBusqueda] = useState(busquedaInicial);
  const [detalleId, setDetalleId] = useState<string | null>(null);
  // Los estados e importes se leen de la escucha vigente, no de una copia del pedido.
  const detalle: Pedido | null = datos.pedidos.find(p => p.id === detalleId) ?? null;
  const [mostrarMas, setMostrarMas] = useState(false);
  const [tipoDocumento, setTipoDocumento] = useState<TipoDocumentoVenta>('ticket');
  const [generando, setGenerando] = useState('');
  const [errorSalida, setErrorSalida] = useState('');
  const [resultadoSalida, setResultadoSalida] = useState('');
  const documento = useRef<HTMLDivElement>(null);
  const bloqueoSalida = useRef(false);
  const rangoInvalido = !!(desde && hasta && desde > hasta);

  useEffect(() => { if (busquedaInicial) setBusqueda(busquedaInicial); }, [busquedaInicial]);
  useEffect(() => { if (pedidoInicialId) setDetalleId(pedidoInicialId); }, [pedidoInicialId]);

  const filtrados = useMemo(() => datos.pedidos.filter(p => {
    const f = fecha(p.timestamp);
    if (desde && (!f || localISO(f) < desde)) return false;
    if (hasta && (!f || localISO(f) > hasta)) return false;
    if (metodo !== 'Todos' && p.paymentMethod !== metodo) return false;
    if (filtroCanal !== 'Todos' && canal(p) !== filtroCanal) return false;
    if (estado === 'Cobrado' && p.paymentStatus !== 'PAGADO') return false;
    if (estado === 'Anulado' && p.status !== 'CANCELADO') return false;
    if (estado === 'En curso' && ['CANCELADO', 'ENTREGADO'].includes(p.status)) return false;
    if (estado === 'Revisar pago' && !pagoEnRevision(p)) return false;
    const q = busqueda.trim().toLocaleLowerCase();
    return !q || [p.id, codigo(p.id), p.customerName, p.phone, p.deliveryDriverName ?? '', p.waiterName ?? ''].some(s => s.toLocaleLowerCase().includes(q));
  }).sort((a, b) => prioridad(a) - prioridad(b) || (fecha(b.timestamp)?.getTime() ?? 0) - (fecha(a.timestamp)?.getTime() ?? 0)), [datos.pedidos, desde, hasta, metodo, filtroCanal, estado, busqueda]);

  const totalCobrado = filtrados.filter(p => p.status === 'ENTREGADO' && p.paymentStatus === 'PAGADO').reduce((s, p) => s + p.total, 0);

  function rango(nombre: string) {
    const hoy = new Date();
    const inicio = new Date(hoy);
    if (nombre === 'Ayer') inicio.setDate(inicio.getDate() - 1);
    if (nombre === 'Esta semana') inicio.setDate(inicio.getDate() - ((inicio.getDay() + 6) % 7));
    if (nombre === 'Este mes') inicio.setDate(1);
    setDesde(localISO(inicio));
    setHasta(localISO(nombre === 'Ayer' ? inicio : hoy));
    setRapido(nombre);
  }

  function cerrarDetalle() { setDetalleId(null); }

  async function exportarExcel() {
    const writeExcelFile = (await import('write-excel-file/browser')).default;
    const cabecera = ['Pedido', 'Fecha', 'Hora', 'Cliente', 'Atendido por', 'Canal', 'Estado', 'Medio de pago', 'Pago', 'Monto S/', 'Boleta fiscal'];
    const filas = filtrados.map(p => [codigo(p.id), fechaCorta(p.timestamp), horaCorta(p.timestamp), p.customerName,
      p.waiterName || p.deliveryDriverName || 'Administración', canal(p), nombreEstado(p.status),
      p.paymentMethod, p.paymentStatus, p.total, p.receiptNumber || 'Sin boleta emitida']);
    await writeExcelFile([cabecera, ...filas], { columns: [19, 18, 10, 28, 24, 17, 20, 20, 16, 16, 24].map(width => ({ width })),
      stickyRowsCount: 1, sheet: 'Ventas Yalazas' }, { fontFamily: 'Arial', fontSize: 11 })
      .toFile(`ventas-yalazas-${localISO(new Date())}.xlsx`);
  }

  async function exportarPDF() {
    const { generarPDFVentas } = await import('../pdfVentas');
    const bytes = await generarPDFVentas(filtrados, { desde, hasta, metodo, canal: filtroCanal, estado, busqueda },
      { sede, logo: await obtenerLogoDocumento() });
    descargarPDFVenta(bytes, `ventas-yalazas-${localISO(new Date())}.pdf`);
  }

  async function realizarSalida(tipo: string, accion: () => Promise<void>, mensaje: string) {
    if (bloqueoSalida.current) return;
    bloqueoSalida.current = true; setGenerando(tipo); setErrorSalida(''); setResultadoSalida('');
    try { await accion(); setResultadoSalida(mensaje); }
    catch (e) { setErrorSalida(e instanceof Error ? e.message : 'No se pudo generar el documento. Inténtalo nuevamente.'); }
    finally { bloqueoSalida.current = false; setGenerando(''); }
  }

  async function exportarDocumento() {
    if (!detalle) return;
    const { generarPDFPedido } = await import('../pdfVentas');
    const bytes = await generarPDFPedido(detalle, tipoDocumento, { sede, logo: await obtenerLogoDocumento() });
    descargarPDFVenta(bytes, `${tipoDocumento === 'ticket' ? 'ticket' : 'nota-venta'}-yalazas-${codigo(detalle.id).slice(1)}.pdf`);
  }

  async function imprimir() {
    const contenido = documento.current?.firstElementChild;
    if (!(contenido instanceof HTMLElement)) throw new Error('Abre un pedido antes de imprimir.');
    await imprimirDocumentoVenta(contenido, tipoDocumento);
  }

  const siguientes: Record<string, string[]> = { PENDIENTE: ['EN_PROCESO', 'CANCELADO'], EN_PROCESO: ['LISTO_PARA_ENTREGA', 'CANCELADO'],
    LISTO_PARA_ENTREGA: ['EN_CAMINO', 'CANCELADO'], EN_CAMINO: ['ENTREGADO', 'CANCELADO'] };
  const accionesEstado = detalle?.serviceType === 'MESA' ? ['CANCELADO'].filter(s => (siguientes[detalle.status] ?? []).includes(s))
    : (siguientes[detalle?.status ?? ''] ?? []).filter(s => s !== 'ENTREGADO' || detalle?.paymentStatus === 'PAGADO');

  return <>
    <EncabezadoPagina etiqueta="OPERACIÓN Y REPORTES" titulo="Ventas y filtros"
      descripcion="Pedidos ordenados por atención urgente; filtra el historial y descarga reportes."
      acciones={<><button className={botonBorde} disabled={!!generando || rangoInvalido} onClick={() => void realizarSalida('excel', exportarExcel, 'Reporte Excel descargado.')}><i className="bi bi-file-earmark-spreadsheet me-2" aria-hidden="true" />{generando === 'excel' ? 'Generando…' : 'Excel'}</button><button className={botonBorde} disabled={!!generando || rangoInvalido} onClick={() => void realizarSalida('reporte', exportarPDF, `PDF generado con ${filtrados.length} pedidos filtrados.`)}><i className="bi bi-file-earmark-pdf me-2" aria-hidden="true" />{generando === 'reporte' ? 'Generando PDF…' : 'PDF de ventas'}</button></>} />
    {rangoInvalido && <div className="alert alert-warning" role="alert">La fecha «Desde» no puede ser posterior a «Hasta».</div>}
    {errorSalida && <div className="alert alert-danger" role="alert">{errorSalida}</div>}
    {resultadoSalida && <p className="muted-label" role="status">{resultadoSalida}</p>}
    <Tarjeta className="mb-3"><div className="row g-2 align-items-end">
      <div className="col-6 col-md-3 col-xl-2"><label className="form-label" htmlFor="ventas-desde">Desde</label><input id="ventas-desde" type="date" className="form-control" value={desde} onChange={e => { setDesde(e.target.value); setRapido(''); }} /></div>
      <div className="col-6 col-md-3 col-xl-2"><label className="form-label" htmlFor="ventas-hasta">Hasta</label><input id="ventas-hasta" type="date" className="form-control" value={hasta} onChange={e => { setHasta(e.target.value); setRapido(''); }} /></div>
      <div className="col-12 col-md-6 col-xl-5"><label className="form-label">Accesos rápidos</label><div className="filtro-rapido">{['Hoy', 'Ayer', 'Esta semana', 'Este mes'].map(n => <button key={n} className={rapido === n ? 'activo' : ''} onClick={() => rango(n)}>{n}</button>)}<button className={rapido === 'Todo' ? 'activo' : ''} onClick={() => { setDesde(''); setHasta(''); setRapido('Todo'); }}>Todo</button></div></div>
      <div className="col-12 col-xl-3"><label className="form-label" htmlFor="ventas-buscar">Buscar pedido o cliente</label><input id="ventas-buscar" className="form-control" placeholder="Código, nombre o teléfono" value={busqueda} onChange={e => setBusqueda(e.target.value)} /></div>
      <div className="col-6 col-lg-4"><label className="form-label" htmlFor="ventas-medio">Medio de pago</label><select id="ventas-medio" className="form-select" value={metodo} onChange={e => setMetodo(e.target.value)}>{['Todos', 'EFECTIVO', 'YAPE', 'PLIN', 'TRANSFERENCIA', 'TARJETA'].map(x => <option key={x}>{x}</option>)}</select></div>
      <div className="col-6 col-lg-4"><label className="form-label" htmlFor="ventas-canal">Canal</label><select id="ventas-canal" className="form-select" value={filtroCanal} onChange={e => setFiltroCanal(e.target.value)}>{['Todos', 'Salón', 'Para llevar', 'Delivery'].map(x => <option key={x}>{x}</option>)}</select></div>
      <div className="col-12 col-lg-4"><label className="form-label" htmlFor="ventas-estado">Estado</label><select id="ventas-estado" className="form-select" value={estado} onChange={e => setEstado(e.target.value)}>{['Todos', 'Revisar pago', 'Cobrado', 'En curso', 'Anulado'].map(x => <option key={x}>{x}</option>)}</select></div>
    </div></Tarjeta>
    <Tarjeta title={`${filtrados.length} pedidos`} action={<span className="muted-label">Ventas completadas y pagadas: <strong className="text-lima">{dinero(totalCobrado)}</strong></span>}>
      {filtrados.length ? <><div className="tabla-wrap"><table className="tabla-y"><thead><tr><th>Pedido</th><th>Fecha / hora</th><th>Cliente / repartidor</th><th>Comprobante de pago</th><th>Atendido por</th><th>Monto</th><th>Pago</th><th>Estado</th><th>Acciones</th></tr></thead>
        <tbody>{filtrados.slice(0, mostrarMas ? undefined : 30).map(p => <tr key={p.id} className={pagoEnRevision(p) ? 'fila-prioritaria' : ''}>
          <td className="row-strong"><button className="btn-link-sutil" onClick={() => setDetalleId(p.id)} aria-label={`Abrir pedido ${codigo(p.id)}`}>{codigo(p.id)}</button></td><td>{fechaCorta(p.timestamp)}<div className="row-sub">{horaCorta(p.timestamp)} · {canal(p)}</div></td>
          <td>{p.customerName || 'Cliente'}<div className="row-sub">{p.deliveryDriverName || p.phone || '—'}</div></td>
          <td><AccesoComprobantePago pedido={p} abrir={() => setDetalleId(p.id)} /></td>
          <td>{p.waiterName || '—'}</td><td className="row-strong">{dinero(p.total)}</td>
          <td><span className="pill-control">{p.paymentMethod || '—'}</span><div className="row-sub mt-1">{p.paymentStatus}</div></td>
          <td><Estado pedido={p} /></td>
          <td><button className="btn-link-sutil" onClick={() => setDetalleId(p.id)}>Ver ticket</button></td>
        </tr>)}</tbody></table></div>{filtrados.length > 30 && <button className={`${botonBorde} mt-3`} onClick={() => setMostrarMas(!mostrarMas)}>{mostrarMas ? 'Mostrar menos' : `Ver ${filtrados.length - 30} más`}</button>}</> : <Vacio icono="bi-search" titulo="No se encontraron pedidos" texto="Ajusta el rango de fechas o los filtros." />}
    </Tarjeta>
    {detalle && <Modal ancho={tieneRevisionDigital(detalle) ? 'modal-xl' : 'modal-lg'} titulo={`Pedido ${codigo(detalle.id)}`} cerrar={cerrarDetalle} footer={<><button className={botonBorde} onClick={cerrarDetalle}>Cerrar</button><button className={botonBorde} disabled={!!generando} onClick={() => void realizarSalida('documento', exportarDocumento, 'Documento de venta descargado.')}><i className="bi bi-file-earmark-pdf me-1" aria-hidden="true" />{generando === 'documento' ? 'Generando…' : tipoDocumento === 'ticket' ? 'PDF del ticket' : 'PDF de nota de venta'}</button><button className={botonSuave} disabled={!!generando} onClick={() => void realizarSalida('imprimir', imprimir, 'Documento preparado para imprimir.')}><i className="bi bi-printer me-1" aria-hidden="true" />{tipoDocumento === 'ticket' ? 'Imprimir ticket' : 'Imprimir nota de venta'}</button></>}>
      {tieneRevisionDigital(detalle) && <RevisionComprobantePago
        key={detalle.id} pedido={detalle} uid={uid} demo={demo} ejecutar={ejecutar} servicio={servicioComprobantes} />}
      <div className="documento-selector" role="group" aria-label="Formato del documento">
        <button className={botonBorde} aria-pressed={tipoDocumento === 'ticket'} onClick={() => setTipoDocumento('ticket')}>Ticket de venta</button>
        <button className={botonBorde} aria-pressed={tipoDocumento === 'nota'} onClick={() => setTipoDocumento('nota')}>Nota de venta</button>
      </div>
      <p className="documento-ayuda">{tipoDocumento === 'ticket' ? 'Formato compacto para papel de 80 mm.' : 'Formato A4 con datos del cliente, detalle y resumen del pago.'}</p>
      {errorSalida && <div className="alert alert-danger" role="alert">{errorSalida}</div>}
      <div className="ticket-print" ref={documento}><DocumentoVenta pedido={detalle} sede={sede} tipo={tipoDocumento} /></div>
      {!!accionesEstado.length && <div className="mt-3 pt-3 border-top"><h3 className="fs-6">Cambiar estado</h3><div className="d-flex gap-2 flex-wrap">{accionesEstado.map(s => <button key={s} className={s === 'CANCELADO' ? 'btn btn-peligro' : botonBorde} disabled={demo} onClick={() => void ejecutar(() => cambiarEstadoPedido(detalle.id, s, uid), `Pedido actualizado: ${nombreEstado(s)}`).then(ok => { if (ok) cerrarDetalle(); })}>{s === 'CANCELADO' ? 'Anular pedido' : `Pasar a ${nombreEstado(s)}`}</button>)}</div></div>}
      <p className="muted-label mt-3 mb-0">Documentos internos de venta. La emisión de boletas y facturas requiere una integración de facturación.</p>
    </Modal>}
  </>;
}
