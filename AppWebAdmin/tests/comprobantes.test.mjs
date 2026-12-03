import test from 'node:test';
import assert from 'node:assert/strict';
import { Bytes, Timestamp } from 'firebase/firestore';
import { leerComprobante, mismaRevision, mensajeErrorComprobante, tieneRevisionDigital } from '../src/comprobantes.ts';

const datos = () => ({ imagen: Bytes.fromUint8Array(new Uint8Array([255, 216, 255, 217])),
  mime: 'image/jpeg', subidoPor: 'cliente-prueba', subidoEn: new Timestamp(100, 20) });

test('convierte Bytes de Firestore en un Blob JPEG sin cambiar su contenido', async () => {
  const imagen = leerComprobante('pedido-1', datos(), true);
  assert.equal(imagen.archivo.type, 'image/jpeg');
  assert.deepEqual(new Uint8Array(await imagen.archivo.arrayBuffer()), new Uint8Array([255, 216, 255, 217]));
  assert.equal(imagen.confirmadoServidor, true);
});

test('la imagen en caché no se presenta como confirmada por el servidor', () => {
  assert.equal(leerComprobante('pedido-1', datos(), false).confirmadoServidor, false);
});

test('rechaza imágenes vacías, demasiado grandes y datos sin autor o fecha', () => {
  for (const cambios of [{ imagen: Bytes.fromUint8Array(new Uint8Array()) },
    { imagen: Bytes.fromUint8Array(new Uint8Array(716801)) }, { imagen: 'una-url-publica' },
    { subidoPor: '' }, { subidoEn: null }, { mime: 'text/html' }]) {
    assert.throws(() => leerComprobante('pedido-1', { ...datos(), ...cambios }, true));
  }
});

test('la revisión vincula pedido, autor, fecha exacta e imagen', () => {
  const actual = leerComprobante('pedido-1', datos(), true).revision;
  assert.equal(mismaRevision(actual, leerComprobante('pedido-1', datos(), true).revision), true);
  for (const distinta of [{ ...actual, pedidoId: 'pedido-2' }, { ...actual, subidoPor: 'otra-persona' },
    { ...actual, subidoEn: new Timestamp(100, 21) },
    { ...actual, imagen: Bytes.fromUint8Array(new Uint8Array([1, 2, 3])) }]) {
    assert.equal(mismaRevision(actual, distinta), false);
  }
});

test('los errores de permisos y conexión explican cómo recuperar la vista', () => {
  assert.match(mensajeErrorComprobante({ code: 'permission-denied' }), /administrador/);
  assert.match(mensajeErrorComprobante({ code: 'unavailable' }), /Internet/);
});

test('el visor distingue la foto del cliente de los cobros presenciales sin comprobante', () => {
  const pedido = { paymentMethod: 'YAPE', paymentStatus: 'PENDIENTE', paymentProofStatus: '', serviceType: 'DELIVERY', status: 'PENDIENTE' };
  assert.equal(tieneRevisionDigital(pedido), true);
  assert.equal(tieneRevisionDigital({ ...pedido, paymentStatus: 'PAGADO' }), false);
  assert.equal(tieneRevisionDigital({ ...pedido, serviceType: 'MESA' }), false);
  assert.equal(tieneRevisionDigital({ ...pedido, paymentStatus: 'PAGADO', paymentProofStatus: 'APROBADO' }), true);
  assert.equal(tieneRevisionDigital({ ...pedido, paymentMethod: 'EFECTIVO' }), false);
});
