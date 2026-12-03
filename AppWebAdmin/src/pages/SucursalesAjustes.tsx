import { useState } from 'react';
import { activarSucursal, guardarSucursal, sucursalActiva, type ConfiguracionSucursales, type Sucursal } from '../sucursales';
import { Modal, Tarjeta, botonBorde, botonRosa } from '../ui';

type Ejecutar = (accion: () => Promise<unknown>, exito: string) => Promise<boolean>;

export default function SucursalesAjustes({ config, demo, ejecutar }: {
  config: ConfiguracionSucursales; demo: boolean; ejecutar: Ejecutar;
}) {
  const [editar, setEditar] = useState<Sucursal | null | 'nueva'>(null);
  const [nombre, setNombre] = useState('');
  const [direccion, setDireccion] = useState('');
  const activa = sucursalActiva(config);

  function abrir(sucursal: Sucursal | 'nueva') {
    setEditar(sucursal);
    setNombre(sucursal === 'nueva' ? '' : sucursal.name);
    setDireccion(sucursal === 'nueva' ? '' : sucursal.address);
  }

  return <>
    <Tarjeta title="Sucursales" action={<button className={botonRosa} onClick={() => abrir('nueva')}><i className="bi bi-plus-lg me-1" />Nueva sucursal</button>}>
      <div className="mb-3"><span className="muted-label">Sucursal activa</span><div className="fs-5 fw-bold">{activa.name}</div>
        <div className="text-secondary small">{activa.address || 'Dirección pendiente de registrar'}</div></div>
      <div className="row g-2">{config.branches.map(s => <div className="col-12 col-lg-6" key={s.id}>
        <div className="border rounded-3 p-3 h-100 d-flex flex-column" style={{ borderColor: '#3b433e' }}>
          <div className="d-flex justify-content-between gap-2"><strong>{s.name}</strong>{s.id === config.activeId && <span className="estado estado-normal">Activa</span>}</div>
          <div className="muted-label mt-1 mb-3">{s.address || 'Sin dirección registrada'}</div>
          <div className="d-flex flex-wrap gap-2 mt-auto"><button className={botonBorde} onClick={() => abrir(s)}>Editar</button>
            {s.id !== config.activeId && <button className={botonBorde} disabled={demo} onClick={() => void ejecutar(() => activarSucursal(s.id), 'Sucursal activa actualizada')}>Establecer como activa</button>}
          </div>
        </div>
      </div>)}</div>
      <p className="muted-label mt-3 mb-0">Por ahora, pedidos, mesas, inventario y ventas se comparten entre las sucursales.</p>
    </Tarjeta>
    {editar && <Modal ancho="modal-md" titulo={editar === 'nueva' ? 'Añadir sucursal' : `Editar · ${editar.name}`} cerrar={() => setEditar(null)}
      footer={<><button className={botonBorde} onClick={() => setEditar(null)}>Cancelar</button>
        <button className={botonRosa} disabled={demo || !nombre.trim() || !direccion.trim()}
          onClick={() => void ejecutar(() => guardarSucursal(editar === 'nueva' ? null : editar.id, nombre, direccion),
            editar === 'nueva' ? 'Sucursal añadida' : 'Sucursal actualizada').then(ok => { if (ok) setEditar(null); })}>Guardar</button></>}>
      <label className="form-label" htmlFor="sucursal-nombre">Nombre de la sucursal</label>
      <input id="sucursal-nombre" className="form-control mb-3" maxLength={60} value={nombre} onChange={e => setNombre(e.target.value)} placeholder="San Antonio" />
      <label className="form-label" htmlFor="sucursal-direccion">Dirección</label>
      <input id="sucursal-direccion" className="form-control" maxLength={160} value={direccion} onChange={e => setDireccion(e.target.value)} placeholder="Av. ..." />
    </Modal>}
  </>;
}
