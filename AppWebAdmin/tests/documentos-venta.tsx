// Entrada de desarrollo con datos ficticios. No se incluye en la compilación de producción.
import { createRoot } from 'react-dom/client';
import 'bootstrap/dist/css/bootstrap.min.css';
import 'bootstrap-icons/font/bootstrap-icons.css';
import '../src/styles.css';
import Ventas from '../src/pages/Ventas';
import { datosDemo } from '../src/fixtures';
import type { Pedido } from '../src/domain';

const base: Pedido = { ...datosDemo.pedidos[0], id: 'prueba-ABC001', customerName: 'María Muñoz Peña',
  address: 'Av. Unión 123, San Antonio', reference: 'Frente al parque', timestamp: new Date('2026-12-02T17:30:00Z'),
  paymentMethod: 'EFECTIVO', paymentStatus: 'PAGADO', paymentProofStatus: '', status: 'ENTREGADO',
  paymentAmount: 50, paymentChange: 17, total: 33, deliveryFee: 3,
  serviceType: 'DELIVERY', isDelivery: true, tableNumber: 0, waiterName: '', deliveryDriverName: 'José Pérez',
  items: [{ productId: 'alitas', name: 'Alitas Acevichadas', quantity: 2, subtotal: 30,
    selectedSauces: ['BBQ Clásica', 'Acevichada'], notes: 'Sin picante' }], comment: 'Llamar al llegar. ¡Gracias!' };
const pedidos: Pedido[] = Array.from({ length: 64 }, (_, i) => ({ ...base, id: `prueba-ABC${String(i + 1).padStart(3, '0')}`,
  customerName: i === 63 ? `José Muñoz ${'Apellido de prueba '.repeat(20)}` : base.customerName,
  paymentMethod: i % 2 === 0 ? 'EFECTIVO' : 'YAPE' }));
pedidos.push({ ...base, id: 'prueba-PEN001', status: 'PENDIENTE', paymentStatus: 'PENDIENTE', paymentMethod: 'YAPE', paymentProofStatus: 'EN_REVISION' },
  { ...base, id: 'prueba-ANU001', status: 'CANCELADO' }, { ...base, id: 'prueba-CUR001', status: 'EN_CAMINO' });

createRoot(document.getElementById('prueba-documentos')!).render(<main className="container py-4">
  <h1 className="fs-5">Prueba local de documentos de venta</h1><p>Datos ficticios. Las acciones de esta página no guardan cambios.</p>
  <Ventas datos={{ ...datosDemo, pedidos }} uid="admin-prueba" demo={true} ejecutar={async () => false}
    sede={{ name: 'San Antonio', address: 'Av. José Peña 232' }} />
</main>);
