import { doc, onSnapshot, runTransaction, serverTimestamp, type Unsubscribe } from 'firebase/firestore';
import { db } from './firebase';

export type Sucursal = { id: string; name: string; address: string };
export type ConfiguracionSucursales = { branches: Sucursal[]; activeId: string };

// Compatibilidad con los datos existentes: la sede inicial se muestra sin escribir en Firestore.
export const sucursalesIniciales: ConfiguracionSucursales = {
  branches: [{ id: 'san-antonio', name: 'San Antonio', address: '' }],
  activeId: 'san-antonio',
};

function referencia() {
  if (!db) throw new Error('Configura Firebase antes de administrar sucursales.');
  return doc(db, 'settings', 'branches');
}

function leer(raw: Record<string, unknown> | undefined): ConfiguracionSucursales {
  if (!raw) return sucursalesIniciales;
  const branches = (Array.isArray(raw.branches) ? raw.branches : []).filter(
    (v): v is Sucursal => typeof v?.id === 'string' && typeof v?.name === 'string' && typeof v?.address === 'string',
  );
  if (!branches.length || !branches.some(s => s.id === raw.activeId)) throw new Error('La configuración de sucursales no es válida.');
  return { branches, activeId: raw.activeId as string };
}

export function escucharSucursales(cambiar: (valor: ConfiguracionSucursales) => void,
  error: (causa: Error) => void): Unsubscribe {
  return onSnapshot(referencia(), { includeMetadataChanges: true }, snapshot => {
    if (snapshot.metadata.fromCache || snapshot.metadata.hasPendingWrites) return;
    try { cambiar(leer(snapshot.data())); } catch (e) { error(e as Error); }
  }, error);
}

function validar(name: string, address: string) {
  if (!name || name.length > 60) throw new Error('El nombre debe tener entre 1 y 60 caracteres.');
  if (!address || address.length > 160) throw new Error('La dirección debe tener entre 1 y 160 caracteres.');
}

/** Cada cambio relee el documento para no pisar una edición simultánea de Android o web. */
export async function guardarSucursal(id: string | null, nombre: string, direccion: string): Promise<void> {
  const name = nombre.trim();
  const address = direccion.trim();
  validar(name, address);
  const ref = referencia();
  await runTransaction(ref.firestore, async tx => {
    const actual = leer((await tx.get(ref)).data());
    if (actual.branches.some(s => s.name.toLocaleLowerCase() === name.toLocaleLowerCase() && s.id !== id)) {
      throw new Error('Ya existe una sucursal con ese nombre.');
    }
    let branches: Sucursal[];
    let activeId = actual.activeId;
    if (id) {
      if (!actual.branches.some(s => s.id === id)) throw new Error('La sucursal ya no existe.');
      branches = actual.branches.map(s => s.id === id ? { ...s, name, address } : s);
    } else {
      if (actual.branches.length >= 20) throw new Error('Se alcanzó el máximo de 20 sucursales.');
      const nuevoId = crypto.randomUUID();
      branches = [...actual.branches, { id: nuevoId, name, address }];
      // La primera sucursal añadida no altera automáticamente la sede activa.
      activeId = actual.activeId;
    }
    tx.set(ref, { branches, activeId, updatedAt: serverTimestamp() });
  });
}

export async function activarSucursal(id: string): Promise<void> {
  const ref = referencia();
  await runTransaction(ref.firestore, async tx => {
    const actual = leer((await tx.get(ref)).data());
    if (!actual.branches.some(s => s.id === id)) throw new Error('La sucursal ya no existe.');
    tx.set(ref, { ...actual, activeId: id, updatedAt: serverTimestamp() });
  });
}

export function sucursalActiva(config: ConfiguracionSucursales): Sucursal {
  return config.branches.find(s => s.id === config.activeId) ?? sucursalesIniciales.branches[0];
}
