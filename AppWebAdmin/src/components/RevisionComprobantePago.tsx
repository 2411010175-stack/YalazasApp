import { useEffect, useRef, useState } from 'react';
import { codigo, dinero, fechaCorta, horaCorta, pagoEnRevision, type Pedido } from '../domain';
import { mensajeErrorComprobante, type CambioComprobante, type ComprobantePrivado, type RevisionComprobante } from '../comprobantes';
import { observarComprobante, revisarPago } from '../repository';
import { botonBorde, botonRosa } from '../ui';

export interface ServicioComprobantes {
  observar: (id: string, alCambiar: (cambio: CambioComprobante) => void, alError: (error: Error) => void) => () => void;
  revisar: (id: string, aprobar: boolean, uid: string, vista: RevisionComprobante) => Promise<void>;
}
const servicioReal: ServicioComprobantes = { observar: observarComprobante, revisar: revisarPago };
type Ejecutar = (accion: () => Promise<unknown>, exito: string) => Promise<boolean>;

/** La imagen solo vive en memoria; la escucha y la URL local se liberan al cerrar el pedido. */
export default function RevisionComprobantePago({ pedido, uid, demo, ejecutar, servicio = servicioReal }: {
  pedido: Pedido; uid: string; demo: boolean; ejecutar: Ejecutar; servicio?: ServicioComprobantes;
}) {
  const [comprobante, setComprobante] = useState<ComprobantePrivado | null>(null);
  const [estado, setEstado] = useState<'cargando' | 'imagen' | 'vacio' | 'error'>('cargando');
  const [error, setError] = useState('');
  const [intento, setIntento] = useState(0);
  const [url, setUrl] = useState('');
  const [revisionImagen, setRevisionImagen] = useState<RevisionComprobante | null>(null);
  const [vista, setVista] = useState('');
  const [imagenFallida, setImagenFallida] = useState('');
  const [zoom, setZoom] = useState(100);
  const [decision, setDecision] = useState<'aprobar' | 'rechazar' | null>(null);
  const [dineroComprobado, setDineroComprobado] = useState(false);
  const [guardando, setGuardando] = useState(false);
  const bloqueo = useRef(false);
  const vigente = useRef(true);

  useEffect(() => { vigente.current = true; return () => { vigente.current = false; }; }, []);

  useEffect(() => {
    let activo = true;
    let dejar = () => {};
    setComprobante(null); setEstado(demo ? 'vacio' : 'cargando'); setError('');
    setDecision(null); setDineroComprobado(false);
    if (demo) return;
    const espera = window.setTimeout(() => {
      if (activo) setError('La conexión está tardando. Revisa tu acceso a Internet y pulsa Reintentar.');
    }, 12000);
    const fallo = (motivo: Error) => {
      if (!activo) return;
      window.clearTimeout(espera); setComprobante(null); setEstado('error');
      setDecision(null); setDineroComprobado(false); setError(mensajeErrorComprobante(motivo));
    };
    try {
      dejar = servicio.observar(pedido.id, cambio => {
        if (!activo) return;
        if (cambio.confirmadoServidor) window.clearTimeout(espera);
        setComprobante(cambio.comprobante); setError('');
        setEstado(cambio.comprobante ? 'imagen' : cambio.confirmadoServidor ? 'vacio' : 'cargando');
        setDecision(null); setDineroComprobado(false);
      }, fallo);
    } catch (motivo) { fallo(motivo instanceof Error ? motivo : new Error('No se pudo consultar el comprobante.')); }
    return () => { activo = false; window.clearTimeout(espera); dejar(); };
  }, [pedido.id, demo, intento, servicio]);

  useEffect(() => {
    setVista(''); setImagenFallida(''); setZoom(100);
    if (!comprobante) { setUrl(''); setRevisionImagen(null); return; }
    const nueva = URL.createObjectURL(comprobante.archivo);
    setUrl(nueva); setRevisionImagen(comprobante.revision);
    return () => URL.revokeObjectURL(nueva);
  }, [comprobante]);

  useEffect(() => { setDecision(null); setDineroComprobado(false); },
    [pedido.paymentProofStatus, pedido.paymentStatus, pedido.status, pedido.total, pedido.paymentMethod]);

  const pendiente = pagoEnRevision(pedido);
  const revisionActual = !!comprobante && revisionImagen === comprobante.revision;
  const imagenLista = revisionActual && !!url && vista === url && imagenFallida !== url;
  const revisarDisponible = pendiente && revisionActual && !!comprobante?.confirmadoServidor && !guardando && !demo;
  const estadoPago = pedido.paymentStatus === 'PAGADO' ? 'Pago validado'
    : pedido.paymentProofStatus === 'RECHAZADO' ? 'Nueva imagen solicitada'
    : pedido.paymentProofStatus === 'EN_REVISION' ? 'Pendiente de revisión' : 'Esperando comprobante';

  async function confirmar() {
    if (!decision || !revisarDisponible || !comprobante || bloqueo.current) return;
    if (decision === 'aprobar' && (!imagenLista || !dineroComprobado)) return;
    bloqueo.current = true; setGuardando(true); setError('');
    try {
      const ok = await ejecutar(() => servicio.revisar(pedido.id, decision === 'aprobar', uid, comprobante.revision),
        decision === 'aprobar' ? `Pago de ${codigo(pedido.id)} validado` : 'Comprobante rechazado: el cliente puede enviar otra imagen');
      if (ok && vigente.current) { setDecision(null); setDineroComprobado(false); }
    } catch (motivo) {
      if (vigente.current) setError(mensajeErrorComprobante(motivo));
    } finally {
      bloqueo.current = false;
      if (vigente.current) setGuardando(false);
    }
  }

  return <section className="revision-comprobante" aria-label="Revisión del comprobante de pago">
    <div className="comprobante-cabecera">
      <div><span className="eyebrow">PAGO DIGITAL · {pedido.paymentMethod}</span>
        <h3>Comprobante del cliente</h3><p>{pedido.customerName || 'Cliente'} · Pedido {codigo(pedido.id)}</p></div>
      <span className={`estado ${pedido.paymentStatus === 'PAGADO' ? 'estado-entregado' : pedido.paymentProofStatus === 'RECHAZADO' ? 'estado-cancelado' : 'estado-revision'}`}>{estadoPago}</span>
    </div>
    <div className="comprobante-distribucion">
      <div className="comprobante-visor">
        {estado === 'cargando' && <div className="comprobante-vacio" role="status"><span className="spinner-border text-lima" /><strong>Cargando imagen privada…</strong><span>Consultando el comprobante enviado desde la aplicación.</span></div>}
        {estado === 'vacio' && <div className="comprobante-vacio"><i className="bi bi-image" aria-hidden="true" /><strong>{demo ? 'Vista de ejemplo' : 'Todavía no hay una imagen'}</strong><span>{demo ? 'Los comprobantes reales se muestran al iniciar sesión como administrador.' : 'El cliente aún no adjunta un comprobante. Esta vista se actualizará cuando lo envíe.'}</span></div>}
        {estado === 'error' && <div className="comprobante-vacio"><i className="bi bi-exclamation-triangle text-oro" aria-hidden="true" /><strong>No se pudo abrir el comprobante</strong></div>}
        {estado === 'imagen' && <>
          <div className="comprobante-herramientas" aria-label="Controles de la imagen">
            <button className="btn-icon" aria-label="Alejar comprobante" disabled={zoom <= 50} onClick={() => setZoom(z => z - 25)}><i aria-hidden="true" className="bi bi-zoom-out" /></button>
            <span aria-live="polite">{zoom}%</span>
            <button className="btn-icon" aria-label="Acercar comprobante" disabled={zoom >= 250} onClick={() => setZoom(z => z + 25)}><i aria-hidden="true" className="bi bi-zoom-in" /></button>
            <button className="btn-link-sutil ms-auto" onClick={() => setZoom(100)}>Restablecer</button>
          </div>
          {imagenFallida === url && url ? <div className="comprobante-vacio" role="alert"><i aria-hidden="true" className="bi bi-file-earmark-x text-oro" /><strong>La imagen no se puede visualizar</strong><span>Puedes solicitar al cliente una nueva fotografía del comprobante.</span></div>
            : <div className="comprobante-lienzo" tabIndex={0} aria-label="Imagen ampliable del comprobante">
              {url && <img key={url} src={url} style={{ width: `${zoom}%` }} alt={`Comprobante privado del pedido ${codigo(pedido.id)}`}
                onLoad={() => setVista(url)} onError={() => setImagenFallida(url)} />}
            </div>}
          <div className="comprobante-meta"><i aria-hidden="true" className="bi bi-shield-lock me-1" />Imagen privada · {comprobante ? `${fechaCorta(comprobante.revision.subidoEn)} ${horaCorta(comprobante.revision.subidoEn)}` : ''}</div>
        </>}
      </div>
      <div className="comprobante-revision">
        <div className="comprobante-importe"><span>Total que debes verificar</span><strong>{dinero(pedido.total)}</strong></div>
        <div className="comprobante-instruccion"><i className="bi bi-bank" aria-hidden="true" /><p>Comprueba en Yape, Plin o tu banco que el importe llegó a la cuenta del restaurante antes de validar el pago.</p></div>
        {comprobante && !comprobante.confirmadoServidor && <p className="text-oro" role="status">Esperando la confirmación del servidor. La revisión se habilitará cuando se recupere la conexión.</p>}
        {error && <div className="comprobante-error" role="alert">{error}<button className={botonBorde} disabled={guardando} onClick={() => setIntento(n => n + 1)}>Reintentar</button></div>}
        {pendiente && !demo && <>
          {!decision ? <div className="comprobante-acciones">
            <button className={botonRosa} disabled={!revisarDisponible || !imagenLista} onClick={() => setDecision('aprobar')}><i aria-hidden="true" className="bi bi-check2-circle me-2" />Validar pago</button>
            <button className="btn btn-peligro" disabled={!revisarDisponible} onClick={() => setDecision('rechazar')}><i aria-hidden="true" className="bi bi-arrow-repeat me-2" />Pedir otra imagen</button>
            {!imagenLista && <small>Espera a que la imagen se muestre para validar el pago.</small>}
          </div> : <div className="comprobante-confirmacion">
            <strong>{decision === 'aprobar' ? 'Confirmar pago recibido' : 'Solicitar otro comprobante'}</strong>
            {decision === 'aprobar' ? <label className="form-check mt-3"><input className="form-check-input" type="checkbox" checked={dineroComprobado} disabled={guardando}
              onChange={e => setDineroComprobado(e.target.checked)} /><span className="form-check-label">He comprobado el importe de {dinero(pedido.total)} y que el dinero llegó al restaurante.</span></label>
              : <p className="mt-2">El pago seguirá pendiente y el cliente podrá enviar una nueva imagen desde su pedido.</p>}
            <button className={decision === 'aprobar' ? botonRosa : 'btn btn-peligro'} disabled={guardando || !revisarDisponible || (decision === 'aprobar' && (!dineroComprobado || !imagenLista))}
              onClick={() => void confirmar()}>{guardando ? 'Guardando…' : decision === 'aprobar' ? 'Confirmar pago' : 'Rechazar comprobante'}</button>
            <button className={`${botonBorde} mt-2`} disabled={guardando} onClick={() => { setDecision(null); setDineroComprobado(false); }}>Volver</button>
          </div>}
        </>}
        {pedido.paymentStatus === 'PAGADO' && <div className="comprobante-resuelto"><i aria-hidden="true" className="bi bi-check-circle text-lima" />Este pago ya fue validado por administración.</div>}
        {pedido.paymentProofStatus === 'RECHAZADO' && pedido.paymentStatus !== 'PAGADO' && <p className="text-oro">Esperando una nueva imagen del cliente. Aparecerá aquí automáticamente.</p>}
        <button className={`${botonBorde} mt-3`} disabled={demo || guardando} onClick={() => setIntento(n => n + 1)}><i aria-hidden="true" className="bi bi-arrow-clockwise me-2" />Volver a cargar</button>
      </div>
    </div>
  </section>;
}
