import test from 'node:test';
import assert from 'node:assert/strict';
import { PDFDocument } from 'pdf-lib';
import { detalleDocumentoVenta, resumenReporteVentas } from '../src/documentosVenta.ts';
import { generarPDFPedido, generarPDFVentas } from '../src/pdfVentas.ts';

export const pedidoDocumento = (extra = {}) => ({
  id: 'pedido-ABC123', userId: 'cliente-prueba', customerName: 'María Muñoz Peña', phone: '999 000 000',
  address: 'Av. Unión 123', reference: 'Frente al parque', comment: 'Sin picante, por favor.',
  timestamp: new Date('2026-12-02T17:30:00Z'), status: 'ENTREGADO', paymentStatus: 'PAGADO', paymentProofStatus: '',
  paymentMethod: 'EFECTIVO', paymentAmount: 50, paymentChange: 17, total: 33, deliveryFee: 3,
  items: [{ productId: 'alitas', name: 'Alitas Acevichadas', quantity: 2, subtotal: 30,
    selectedSauces: ['BBQ Clásica', 'Acevichada'], notes: 'Con mayonesa adicional' }],
  isDelivery: true, serviceType: 'DELIVERY', tableNumber: 0, ...extra,
});
const contexto = { sede: { name: 'San Antonio', address: 'Av. José Peña 232' }, emitidoEn: new Date('2026-12-02T18:00:00Z') };
const filtros = { desde: '', hasta: '', metodo: 'Todos', canal: 'Todos', estado: 'Todos', busqueda: '' };

test('documentos conservan el total histórico y separan productos, delivery y ajustes', () => {
  const p = pedidoDocumento();
  assert.deepEqual([detalleDocumentoVenta(p).productos, detalleDocumentoVenta(p).delivery, detalleDocumentoVenta(p).total], [3000, 300, 3300]);
  assert.equal(detalleDocumentoVenta(p).ajuste, 0);
  assert.equal(detalleDocumentoVenta(pedidoDocumento({ total: 31 })).ajuste, -200);
  assert.equal(p.items[0].subtotal, 30);
});

test('pendientes, anulados y cobros en curso no inflan las ventas realizadas', () => {
  const r = resumenReporteVentas([pedidoDocumento(), pedidoDocumento({ status: 'CANCELADO' }),
    pedidoDocumento({ paymentStatus: 'PENDIENTE' }), pedidoDocumento({ status: 'EN_CAMINO' })]);
  assert.equal(r.cantidad, 4); assert.equal(r.realizadas, 1); assert.equal(r.ventas, 3300);
  assert.equal(r.pendientes, 3300); assert.equal(r.anulados, 1); assert.equal(r.cobradosEnCurso, 3300);
  assert.equal(r.delivery, 300);
  assert.equal(r.porMetodo.reduce((s, m) => s + m.importe, 0), r.ventas);
});

test('la suma monetaria trabaja en céntimos y el comprobante por revisar no dice pagado', () => {
  const p = pedidoDocumento({ items: [{ quantity: 1, subtotal: .1 }, { quantity: 1, subtotal: .2 }], deliveryFee: 0, total: .3,
    paymentMethod: 'YAPE', paymentStatus: 'PENDIENTE', paymentProofStatus: 'EN_REVISION' });
  assert.equal(detalleDocumentoVenta(p).ajuste, 0);
  assert.equal(detalleDocumentoVenta(p).pago, 'Pago en revisión');
});

test('el reporte pagina todos los pedidos y admite nombres largos, tildes y caracteres de móvil', async () => {
  const pedidos = Array.from({ length: 95 }, (_, i) => pedidoDocumento({ id: `pedido-${i}`, customerName: `José Muñoz ${'apellido extenso '.repeat(8)} 🍗` }));
  const pdf = await PDFDocument.load(await generarPDFVentas(pedidos, filtros, contexto));
  assert.ok(pdf.getPageCount() > 3);
  assert.ok(pdf.getPage(0).getWidth() > pdf.getPage(0).getHeight());
});

test('nota A4 admite observaciones extensas y el ticket conserva el ancho de 80 mm', async () => {
  const nota = await PDFDocument.load(await generarPDFPedido(pedidoDocumento({ comment: 'Instrucción para cocina. '.repeat(600) }), 'nota', contexto));
  assert.ok(nota.getPageCount() > 1);
  assert.ok(Math.abs(nota.getPage(0).getWidth() - 595.28) < .1);
  const ticket = await PDFDocument.load(await generarPDFPedido(pedidoDocumento(), 'ticket', contexto));
  assert.ok(Math.abs(ticket.getPage(0).getWidth() - 226.77) < .1);
  assert.ok(ticket.getPage(0).getHeight() < 841.89);
});

test('el reporte vacío se genera y un periodo invertido se rechaza explícitamente', async () => {
  assert.equal((await PDFDocument.load(await generarPDFVentas([], filtros, contexto))).getPageCount(), 1);
  await assert.rejects(generarPDFVentas([], { ...filtros, desde: '2026-12-03', hasta: '2026-12-02' }, contexto), /fecha inicial/);
});
