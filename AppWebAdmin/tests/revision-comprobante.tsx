// Entrada exclusiva de desarrollo: no se incluye en dist ni consulta datos de Firebase.
import { useEffect, useState } from 'react';
import { createRoot } from 'react-dom/client';
import { Bytes, Timestamp } from 'firebase/firestore';
import 'bootstrap/dist/css/bootstrap.min.css';
import 'bootstrap-icons/font/bootstrap-icons.css';
import '../src/styles.css';
import RevisionComprobantePago, { type ServicioComprobantes } from '../src/components/RevisionComprobantePago';
import { mismaRevision, type ComprobantePrivado } from '../src/comprobantes';
import { datosDemo } from '../src/fixtures';
import { type Pedido } from '../src/domain';
import Ventas from '../src/pages/Ventas';
import Resumen from '../src/pages/Resumen';

let modo = 'imagen';
let version = 1;
let escrituras = 0;
let pedido: Pedido = { ...datosDemo.pedidos.find(p => p.id === 'ejemploRT772')!, id: 'pedido-PRUEBA1', status: 'ENTREGADO', customerName: 'Cliente de prueba' };
const archivo = await (await fetch('./fixtures/comprobante-prueba.jpg')).blob();
const bytes = Bytes.fromUint8Array(new Uint8Array(await archivo.arrayBuffer()));
let comprobante: ComprobantePrivado = crearComprobante();
const suscriptores = new Set<() => void>();
const pintores = new Set<() => void>();
function crearComprobante(): ComprobantePrivado {
  return { archivo, revision: { pedidoId: pedido.id, imagen: bytes, subidoPor: 'cliente-prueba', subidoEn: Timestamp.fromMillis(1700000000000 + version) }, confirmadoServidor: true };
}
function notificar() { suscriptores.forEach(fn => fn()); pintores.forEach(fn => fn()); }
const servicio: ServicioComprobantes = {
  observar(_id, cambiar, error) {
    const emitir = () => {
      if (modo === 'permiso') error(Object.assign(new Error('denegado'), { code: 'permission-denied' }));
      else cambiar({ confirmadoServidor: true, comprobante: modo === 'vacio' ? null : modo === 'corrupta'
        ? { ...comprobante, archivo: new Blob(['imagen dañada'], { type: 'image/jpeg' }) } : comprobante });
    };
    suscriptores.add(emitir);
    const temporizador = window.setTimeout(emitir, 30);
    pintores.forEach(fn => fn());
    return () => { window.clearTimeout(temporizador); suscriptores.delete(emitir); pintores.forEach(fn => fn()); };
  },
  async revisar(_id, aprobar, _uid, vista) {
    if (!mismaRevision(comprobante.revision, vista)) throw new Error('La imagen cambió.');
    await new Promise(resolve => setTimeout(resolve, 400));
    escrituras++;
    pedido = { ...pedido, paymentProofStatus: aprobar ? 'APROBADO' : 'RECHAZADO', paymentStatus: aprobar ? 'PAGADO' : 'PENDIENTE' };
    notificar();
  },
};

function Prueba() {
  const [, renderizar] = useState(0);
  const [abierto, setAbierto] = useState(true);
  const [aviso, setAviso] = useState('');
  const [listaVentas, setListaVentas] = useState(false);
  const [mostrarResumen, setMostrarResumen] = useState(false);
  const [pedidoInicialId, setPedidoInicialId] = useState<string | null>(null);
  useEffect(() => { const fn = () => renderizar(x => x + 1); pintores.add(fn); renderizar(v => v + 1); return () => { pintores.delete(fn); }; }, []);
  function cambiar(nuevo: string) {
    modo = nuevo; version++;
    comprobante = crearComprobante();
    pedido = { ...pedido, paymentProofStatus: nuevo === 'vacio' ? '' : 'EN_REVISION', paymentStatus: 'PENDIENTE' };
    notificar(); setAbierto(true);
  }
  return <main className="container py-4" style={{ color: 'white' }}>
    <h1 className="fs-4">Prueba local de comprobantes</h1>
    <p>Datos ficticios. Los controles de esta página no acceden a Firebase.</p>
    <div className="d-flex gap-2 flex-wrap mb-4">
      <button onClick={() => cambiar('imagen')}>Comprobante correcto</button>
      <button onClick={() => cambiar('vacio')}>Sin imagen</button>
      <button onClick={() => cambiar('permiso')}>Error de permisos</button>
      <button onClick={() => cambiar('corrupta')}>Imagen dañada</button>
      <button onClick={() => cambiar('imagen')}>Nueva imagen</button>
      <button onClick={() => setAbierto(x => !x)}>{abierto ? 'Cerrar visor' : 'Abrir visor'}</button>
      <button onClick={() => setListaVentas(x => !x)}>{listaVentas ? 'Ver componente' : 'Ver lista de ventas'}</button>
      <button onClick={() => { setMostrarResumen(true); setListaVentas(false); }}>Ver resumen</button>
    </div>
    <p>Revisiones guardadas: <output aria-label="Revisiones guardadas">{escrituras}</output> · Escuchas activas: <output aria-label="Escuchas activas">{suscriptores.size}</output></p>
    {aviso && <p role="status">{aviso}</p>}
    {mostrarResumen ? <Resumen datos={{ ...datosDemo, pedidos: [pedido] }} listo={true}
      ir={() => { setMostrarResumen(false); setListaVentas(true); }}
      abrirPedido={id => { setPedidoInicialId(id); setMostrarResumen(false); setListaVentas(true); }} />
      : listaVentas ? <Ventas datos={{ ...datosDemo, pedidos: [pedido] }} uid="admin-prueba" demo={false} servicioComprobantes={servicio} pedidoInicialId={pedidoInicialId}
      ejecutar={async (fn, exito) => { try { await fn(); setAviso(exito); return true; } catch (e) { setAviso(String(e)); return false; } }} />
      : abierto && <RevisionComprobantePago pedido={pedido} uid="admin-prueba" demo={false} servicio={servicio}
      ejecutar={async (fn, exito) => { try { await fn(); setAviso(exito); return true; } catch (e) { setAviso(String(e)); return false; } }} />}
  </main>;
}
createRoot(document.getElementById('prueba-comprobantes')!).render(<Prueba />);
