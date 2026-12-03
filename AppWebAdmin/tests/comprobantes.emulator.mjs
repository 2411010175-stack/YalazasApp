import { test, before, after } from 'node:test';
import assert from 'node:assert/strict';
import { createRequire } from 'node:module';
import { readFile } from 'node:fs/promises';
import { initializeApp, deleteApp } from 'firebase/app';
import { Bytes, connectFirestoreEmulator, doc, getDocFromServer, getFirestore, serverTimestamp,
  setLogLevel, terminate, writeBatch } from 'firebase/firestore';
import { leerComprobante } from '../src/comprobantes.ts';
import { escucharComprobantePrivado, revisarComprobantePrivado } from '../src/repositorioComprobantes.ts';

// Solo se puede ejecutar contra el emulador, con un proyecto de demostración.
const host = process.env.FIRESTORE_EMULATOR_HOST ?? '';
if (!/^(127\.0\.0\.1|localhost):\d+$/.test(host)) throw new Error('Esta prueba requiere Firestore Emulator en localhost.');
const projectId = 'demo-yalazas-comprobantes';
const [hostname, port] = host.split(':');
const requireAdmin = createRequire(new URL('../../OrderApi/package.json', import.meta.url));
const { initializeApp: iniciarAdmin, deleteApp: cerrarAdmin } = requireAdmin('firebase-admin/app');
const { getFirestore: baseAdmin, FieldValue } = requireAdmin('firebase-admin/firestore');
const appAdmin = iniciarAdmin({ projectId }, 'prueba-comprobantes');
const admin = baseAdmin(appAdmin);
const apps = [];
const clientes = new Map();
const imagen = await readFile(new URL('./fixtures/comprobante-prueba.jpg', import.meta.url));
setLogLevel('silent');

function cliente(uid) {
  if (clientes.has(uid)) return clientes.get(uid);
  const app = initializeApp({ projectId }, `comprobantes-${uid}`);
  const db = getFirestore(app);
  connectFirestoreEmulator(db, hostname, Number(port), { mockUserToken: { sub: uid } });
  apps.push({ app, db }); clientes.set(uid, db); return db;
}
async function preparar(id) {
  const lote = admin.batch();
  lote.set(admin.doc(`orders/${id}`), { userId: 'cliente-1', customerName: 'Cliente de prueba',
    status: 'EN_PROCESO', paymentMethod: 'YAPE', paymentStatus: 'PENDIENTE', paymentProofStatus: 'EN_REVISION',
    total: 29.5, isDelivery: true, serviceType: 'DELIVERY', items: [] });
  lote.set(admin.doc(`orders/${id}/privado/comprobante`), { imagen, mime: 'image/jpeg',
    subidoPor: 'cliente-1', subidoEn: FieldValue.serverTimestamp() });
  await lote.commit();
  const snap = await getDocFromServer(doc(cliente('admin-1'), 'orders', id, 'privado', 'comprobante'));
  return leerComprobante(id, snap.data(), true).revision;
}
before(async () => {
  await Promise.all([['admin-1','ADMINISTRADOR',true], ['admin-2','ADMIN',true],
    ['cliente-1','CLIENTE',true], ['cliente-2','CLIENTE',true], ['admin-inactivo','ADMINISTRADOR',false]]
    .map(([uid, role, active]) => admin.doc(`users/${uid}`).set({ uid, role, active })));
});
after(async () => {
  await Promise.all(apps.map(async ({ app, db }) => { await terminate(db); await deleteApp(app); }));
  await admin.terminate(); await cerrarAdmin(appAdmin);
});

test('administración recibe la fotografía privada mediante la escucha del visor', async () => {
  const id = 'prueba-lectura'; await preparar(id);
  let dejar;
  const comprobante = await new Promise((resolve, reject) => {
    const espera = setTimeout(() => { dejar?.(); reject(new Error('La escucha no recibió datos del servidor.')); }, 10000);
    dejar = escucharComprobantePrivado(cliente('admin-1'), id, cambio => {
      if (!cambio.confirmadoServidor || !cambio.comprobante) return;
      clearTimeout(espera); resolve(cambio.comprobante);
    }, error => { clearTimeout(espera); reject(error); });
  });
  dejar();
  assert.equal(comprobante.archivo.size, imagen.length);
  assert.equal(comprobante.archivo.type, 'image/jpeg');
});

test('aprobar registra pago y administrador sin modificar el estado de cocina', async () => {
  const id = 'prueba-aprobar', vista = await preparar(id);
  await revisarComprobantePrivado(cliente('admin-1'), id, true, 'admin-1', vista);
  const datos = (await admin.doc(`orders/${id}`).get()).data();
  assert.equal(datos.paymentStatus, 'PAGADO');
  assert.equal(datos.paymentProofStatus, 'APROBADO');
  assert.equal(datos.paymentVerifiedBy, 'admin-1');
  assert.ok(datos.paymentVerifiedAt.toMillis() > 0);
  assert.equal(datos.status, 'EN_PROCESO');
});

test('rechazar conserva el pago pendiente y permite que el dueño envíe otra foto', async () => {
  const id = 'prueba-rechazar', vista = await preparar(id);
  await revisarComprobantePrivado(cliente('admin-1'), id, false, 'admin-1', vista);
  let datos = (await admin.doc(`orders/${id}`).get()).data();
  assert.equal(datos.paymentStatus, 'PENDIENTE');
  assert.equal(datos.paymentProofStatus, 'RECHAZADO');
  const db = cliente('cliente-1'), lote = writeBatch(db);
  lote.set(doc(db, 'orders', id, 'privado', 'comprobante'), { imagen: Bytes.fromUint8Array(imagen),
    mime: 'image/jpeg', subidoPor: 'cliente-1', subidoEn: serverTimestamp() });
  lote.update(doc(db, 'orders', id), { paymentProofStatus: 'EN_REVISION' });
  await lote.commit();
  await assert.rejects(revisarComprobantePrivado(cliente('admin-1'), id, true, 'admin-1', vista), /otro comprobante/);
  datos = (await admin.doc(`orders/${id}`).get()).data();
  assert.equal(datos.paymentStatus, 'PENDIENTE');
  assert.equal(datos.paymentProofStatus, 'EN_REVISION');
});

test('el cliente no puede aprobar su comprobante mediante el mismo repositorio web', async () => {
  const id = 'prueba-cliente', vista = await preparar(id);
  await assert.rejects(revisarComprobantePrivado(cliente('cliente-1'), id, true, 'cliente-1', vista),
    error => error.code === 'permission-denied');
  assert.equal((await admin.doc(`orders/${id}`).get()).data().paymentStatus, 'PENDIENTE');
});

test('otro cliente y un administrador inactivo no pueden leer la fotografía', async () => {
  const id = 'prueba-privacidad'; await preparar(id);
  for (const uid of ['cliente-2', 'admin-inactivo']) {
    await assert.rejects(getDocFromServer(doc(cliente(uid), 'orders', id, 'privado', 'comprobante')),
      error => error.code === 'permission-denied');
  }
});

test('dos administradores concurrentes solo pueden confirmar la revisión una vez', async () => {
  const id = 'prueba-concurrencia', vista = await preparar(id);
  const resultados = await Promise.allSettled(['admin-1','admin-2'].map(uid =>
    revisarComprobantePrivado(cliente(uid), id, true, uid, vista)));
  assert.equal(resultados.filter(r => r.status === 'fulfilled').length, 1);
  assert.equal(resultados.filter(r => r.status === 'rejected').length, 1);
  assert.equal((await admin.doc(`orders/${id}`).get()).data().paymentProofStatus, 'APROBADO');
});
