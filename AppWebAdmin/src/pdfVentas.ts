import { PDFDocument, StandardFonts, rgb, type PDFFont, type PDFImage } from 'pdf-lib';
import { canal, codigo, fecha, nombreEstado, type Pedido } from './domain.ts';
import { centimos, detalleDocumentoVenta, fechaDocumento, horaDocumento, importeDocumento, resumenReporteVentas,
  type FiltrosReporteVentas, type SedeDocumento, type TipoDocumentoVenta } from './documentosVenta.ts';

export interface ContextoPDFVenta { sede: SedeDocumento; emitidoEn?: Date; logo?: Uint8Array }
const rosa = rgb(.82, .07, .31), tinta = rgb(.13, .17, .15), gris = rgb(.40, .44, .42), claro = rgb(.95, .96, .95);

/** Maquetador compartido: mide el texto y divide filas extensas sin recortar su contenido. */
async function lienzo(titulo: string, contexto: ContextoPDFVenta, formato: 'reporte' | TipoDocumentoVenta) {
  const pdf = await PDFDocument.create();
  pdf.setTitle(`Yalaza's - ${titulo}`); pdf.setAuthor("Yalaza's");
  const regular = await pdf.embedFont(StandardFonts.Helvetica);
  const bold = await pdf.embedFont(StandardFonts.HelveticaBold);
  const soportados = new Set(regular.getCharacterSet());
  const limpiar = (t: string) => Array.from(String(t ?? '').normalize('NFC'))
    .map(c => c === '\n' || c === '\t' ? c : soportados.has(c.codePointAt(0)!) ? c : ' ').join('').replace(/\t/g, ' ');
  let logo: PDFImage | undefined;
  if (contexto.logo) { try { logo = await pdf.embedPng(contexto.logo); } catch { /* El nombre conserva la identidad si el logo no se puede leer. */ } }
  const ticket = formato === 'ticket';
  const ancho = ticket ? 226.77 : formato === 'nota' ? 595.28 : 841.89;
  const alto = formato === 'reporte' ? 595.28 : 841.89;
  const margen = ticket ? 13 : 32, limite = ticket ? 38 : 47;
  const util = ancho - margen * 2;
  const emitido = contexto.emitidoEn ?? new Date();
  let pagina = pdf.addPage([ancho, alto]), y = alto - margen, inicioContenido = y;
  const finales = new Map<number, number>();
  function texto(t: string, x: number, posY: number, size = 10, negrita = false, color = tinta) {
    pagina.drawText(limpiar(t), { x, y: posY, size, font: negrita ? bold : regular, color });
  }
  function envolver(t: string, width: number, size = 10, negrita = false): string[] {
    const fuente: PDFFont = negrita ? bold : regular;
    const lineas: string[] = [];
    for (const parrafo of limpiar(t).split('\n')) {
      let linea = '';
      for (const palabra of parrafo.split(/\s+/).filter(Boolean)) {
        const candidata = linea ? `${linea} ${palabra}` : palabra;
        if (fuente.widthOfTextAtSize(candidata, size) <= width) { linea = candidata; continue; }
        if (linea) { lineas.push(linea); linea = ''; }
        for (const c of palabra) {
          if (linea && fuente.widthOfTextAtSize(linea + c, size) > width) { lineas.push(linea); linea = ''; }
          linea += c;
        }
      }
      lineas.push(linea);
    }
    return lineas.length ? lineas : [''];
  }
  function cabecera() {
    y = alto - margen;
    if (ticket) {
      if (logo) { const d = logo.scaleToFit(70, 44); pagina.drawImage(logo, { x: (ancho - d.width) / 2, y: y - d.height, ...d }); y -= d.height + 8; }
      for (const [t, size] of [["YALAZA'S", 14], [titulo, 10], [contexto.sede.name, 9]] as const) {
        for (const l of envolver(t, util, size, true)) { texto(l, (ancho - bold.widthOfTextAtSize(l, size)) / 2, y - size, size, true); y -= size + 5; }
      }
      if (contexto.sede.address) for (const l of envolver(contexto.sede.address, util, 8)) { texto(l, margen, y - 8, 8); y -= 11; }
    } else {
      let x = margen;
      if (logo) { const d = logo.scaleToFit(62, 40); pagina.drawImage(logo, { x, y: y - d.height, ...d }); x += 77; }
      texto("YALAZA'S", x, y - 12, 15, true, rosa);
      texto(titulo, x, y - 31, 12, true);
      const sedeLineas = envolver(`Sede mostrada: ${contexto.sede.name}${contexto.sede.address ? ` · ${contexto.sede.address}` : ''}`, ancho - x - margen - 145, 8);
      sedeLineas.forEach((l, i) => texto(l, x, y - 45 - i * 10, 8, false, gris));
      texto('GENERADO', ancho - margen - 117, y - 10, 8, true, gris);
      texto(`${fechaDocumento(emitido)} ${horaDocumento(emitido)}`, ancho - margen - 117, y - 23, 8);
      y -= Math.max(63, 52 + sedeLineas.length * 10);
    }
    pagina.drawLine({ start: { x: margen, y }, end: { x: ancho - margen, y }, color: rosa, thickness: 1.5 }); y -= 17;
    inicioContenido = y;
  }
  cabecera();
  function nuevaPagina() { finales.set(pdf.getPageCount() - 1, y); pagina = pdf.addPage([ancho, alto]); cabecera(); }
  function asegurar(h: number) { if (y - h < limite) nuevaPagina(); }
  function parrafo(t: string, size = ticket ? 9 : 10, negrita = false, color = tinta) {
    for (const l of envolver(t, util, size, negrita)) { asegurar(size + 5); texto(l, margen, y - size, size, negrita, color); y -= size + 5; }
    y -= 3;
  }
  function espacio(h = 10) { asegurar(h); y -= h; }
  function tabla(encabezados: string[], filas: string[][], proporciones: number[], derecha: number[] = []) {
    const widths = proporciones.map(p => p * util), size = ticket ? 8 : 9, leading = size + 4;
    let paginaTabla = -1;
    function encabezado() {
      asegurar(46);
      pagina.drawRectangle({ x: margen, y: y - 25, width: util, height: 25, color: tinta });
      let x = margen;
      encabezados.forEach((t, i) => { texto(t, x + 6, y - 16, ticket ? 7 : 8, true, rgb(1, 1, 1)); x += widths[i]; });
      y -= 25; paginaTabla = pdf.getPageCount();
    }
    encabezado();
    filas.forEach((fila, filaIdx) => {
      const celdas = fila.map((t, i) => envolver(t, widths[i] - 12, size));
      const longitud = Math.max(1, ...celdas.map(c => c.length));
      // Una fila normal se mueve completa a la página siguiente; solo se divide si supera una página entera.
      const altoFila = longitud * leading + 12;
      if (altoFila > y - limite && altoFila <= inicioContenido - 25 - limite) { nuevaPagina(); encabezado(); }
      let desde = 0;
      while (desde < longitud) {
        if (paginaTabla !== pdf.getPageCount()) encabezado();
        const disponibles = Math.floor((y - limite - 12) / leading);
        if (disponibles < 1) { nuevaPagina(); encabezado(); continue; }
        const lineas = Math.min(longitud - desde, disponibles), height = lineas * leading + 12;
        if (filaIdx % 2 === 0) pagina.drawRectangle({ x: margen, y: y - height, width: util, height, color: claro });
        let x = margen;
        celdas.forEach((celda, i) => {
          celda.slice(desde, desde + lineas).forEach((l, j) => texto(l,
            derecha.includes(i) ? x + widths[i] - 6 - regular.widthOfTextAtSize(l, size) : x + 6,
            y - 6 - size - j * leading, size));
          x += widths[i];
        });
        y -= height; desde += lineas;
        if (desde < longitud) { nuevaPagina(); encabezado(); }
      }
    });
    espacio(10);
  }
  function cerrar() {
    finales.set(pdf.getPageCount() - 1, y);
    pdf.getPages().forEach((p, i) => {
      const base = ticket ? Math.max(14, (finales.get(i) ?? limite) - 28) : 23;
      p.drawText(ticket ? `Documento interno · ${i + 1}/${pdf.getPageCount()}` : 'Yalaza\'s · Documento interno · Importes en soles (PEN)',
        { x: margen, y: base, size: ticket ? 7 : 8, font: regular, color: gris });
      if (!ticket) p.drawText(`${i + 1} / ${pdf.getPageCount()}`, { x: ancho - margen - 32, y: base, size: 8, font: regular, color: gris });
      // El último tramo del rollo se ajusta al contenido, sin una hoja vacía bajo el ticket.
      if (ticket) { const inferior = Math.max(0, base - 12); p.setMediaBox(0, inferior, ancho, alto - inferior); p.setCropBox(0, inferior, ancho, alto - inferior); }
    });
    return pdf.save();
  }
  return { pdf, parrafo, tabla, espacio, cerrar };
}

export async function generarPDFPedido(pedido: Pedido, tipo: TipoDocumentoVenta, contexto: ContextoPDFVenta): Promise<Uint8Array> {
  const l = await lienzo(tipo === 'ticket' ? 'TICKET DE VENTA' : 'NOTA DE VENTA', contexto, tipo);
  const d = detalleDocumentoVenta(pedido), f = fecha(pedido.timestamp);
  l.parrafo(`${tipo === 'nota' ? d.referencia : codigo(pedido.id)} · ${d.canal}${pedido.serviceType === 'MESA' ? ` · Mesa ${pedido.tableNumber}` : ''}`, 11, true);
  l.parrafo(`${d.pago} · ${d.estado}`, 10, true);
  l.parrafo(f ? `Fecha del pedido: ${fechaDocumento(f)} ${horaDocumento(f)}` : 'Fecha del pedido: sin registrar');
  l.parrafo(`Cliente: ${pedido.customerName || 'Cliente de mostrador'}`);
  if (pedido.phone) l.parrafo(`Teléfono: ${pedido.phone}`);
  if (pedido.serviceType !== 'MESA' && pedido.address) l.parrafo(`Entrega: ${pedido.address}`);
  if (pedido.reference) l.parrafo(`Referencia: ${pedido.reference}`);
  l.espacio();
  l.tabla(['Producto / detalle', 'Cant.', 'Importe'], pedido.items.map(i => [
    [i.name, i.selectedSauces?.length ? `Salsas: ${i.selectedSauces.join(', ')}` : '', i.notes ? `Nota: ${i.notes}` : ''].filter(Boolean).join('\n'),
    String(i.quantity), importeDocumento(centimos(i.subtotal)),
  ]), tipo === 'ticket' ? [.53, .12, .35] : [.65, .10, .25], [1, 2]);
  const totales = [['Subtotal de productos', importeDocumento(d.productos)], ['Delivery', importeDocumento(d.delivery)]];
  if (d.ajuste) totales.push(['Ajuste registrado del pedido', importeDocumento(d.ajuste)]);
  totales.push(['TOTAL', importeDocumento(d.total)]);
  l.tabla(['Concepto', 'Importe'], totales, [.65, .35], [1]);
  l.parrafo(`Medio de pago: ${pedido.paymentMethod || 'Sin definir'}`);
  if (pedido.paymentMethod === 'EFECTIVO') {
    l.parrafo(`${d.pagado ? 'Efectivo recibido' : 'Monto declarado'}: ${importeDocumento(centimos(pedido.paymentAmount))}`);
    l.parrafo(`${d.pagado ? 'Vuelto registrado' : 'Vuelto previsto'}: ${importeDocumento(centimos(pedido.paymentChange))}`);
  }
  if (pedido.waiterName) l.parrafo(`Mesero: ${pedido.waiterName}`);
  if (pedido.deliveryDriverName) l.parrafo(`Repartidor: ${pedido.deliveryDriverName}`);
  if (pedido.receiptNumber) l.parrafo(`Boleta fiscal asociada: ${pedido.receiptNumber}`);
  if (pedido.comment) { l.espacio(); l.parrafo('Observaciones', 10, true); l.parrafo(pedido.comment); }
  l.espacio(); l.parrafo('¡Gracias por tu preferencia!', 10, true, rosa);
  l.parrafo('Documento interno. No sustituye una boleta o factura.', 8);
  l.parrafo(`ID del pedido: ${pedido.id}`, 8);
  return l.cerrar();
}

export async function generarPDFVentas(pedidos: Pedido[], filtros: FiltrosReporteVentas, contexto: ContextoPDFVenta): Promise<Uint8Array> {
  if (filtros.desde && filtros.hasta && filtros.desde > filtros.hasta) throw new Error('La fecha inicial no puede ser posterior a la fecha final.');
  const l = await lienzo('REPORTE DE VENTAS', contexto, 'reporte'), r = resumenReporteVentas(pedidos);
  const fechaFiltro = (iso: string, defecto: string) => iso ? iso.split('-').reverse().join('/') : defecto;
  l.parrafo(`Periodo: ${fechaFiltro(filtros.desde, 'Inicio del historial')} a ${fechaFiltro(filtros.hasta, 'Actualidad')}`, 11, true);
  l.parrafo(`Filtros: Medio de pago: ${filtros.metodo} · Canal: ${filtros.canal} · Estado: ${filtros.estado}${filtros.busqueda.trim() ? ` · Búsqueda: ${filtros.busqueda.trim()}` : ''}`, 9);
  l.tabla(['Pedidos incluidos', 'Ventas realizadas', 'Pendiente de pago', 'Anulados'], [[
    String(r.cantidad), `${importeDocumento(r.ventas)} (${r.realizadas} pedidos)`,
    `${importeDocumento(r.pendientes)} (${r.cantidadPendientes} pedidos)`, String(r.anulados),
  ]], [.2, .3, .3, .2]);
  l.parrafo(`Ventas realizadas = pedidos entregados y pagados. Delivery incluido en esas ventas: ${importeDocumento(r.delivery)}.`, 9);
  l.parrafo(`Cobros de pedidos aún en curso: ${importeDocumento(r.cobradosEnCurso)}. Se muestran por separado de las ventas realizadas.`, 9);
  l.parrafo('VENTAS REALIZADAS POR MEDIO DE PAGO', 10, true, rosa);
  l.tabla(['Medio de pago', 'Pedidos', 'Importe'], r.porMetodo.filter(m => m.cantidad > 0).map(m => [m.metodo, String(m.cantidad), importeDocumento(m.importe)]), [.50, .2, .3], [1, 2]);
  l.parrafo('DETALLE DE LOS PEDIDOS FILTRADOS', 10, true, rosa);
  if (!pedidos.length) l.parrafo('No hay pedidos para los filtros seleccionados.');
  else l.tabla(['Pedido', 'Fecha / hora', 'Cliente / atención', 'Canal', 'Estado / pago', 'Medio', 'Total'], pedidos.map(p => {
    const f = fecha(p.timestamp), d = detalleDocumentoVenta(p);
    return [codigo(p.id), f ? `${fechaDocumento(f)}\n${horaDocumento(f)}` : 'Sin fecha',
      `${p.customerName || 'Cliente de mostrador'}\n${p.waiterName ? `Mesero: ${p.waiterName}` : p.deliveryDriverName ? `Repartidor: ${p.deliveryDriverName}` : 'Atención no registrada'}`,
      `${canal(p)}${p.serviceType === 'MESA' ? `\nMesa ${p.tableNumber}` : ''}`,
      `${nombreEstado(p.status)}\n${d.pago}`, p.paymentMethod || 'Sin definir', importeDocumento(centimos(p.total))];
  }), [.10, .12, .24, .11, .18, .12, .13], [6]);
  l.parrafo(`TOTAL DE VENTAS REALIZADAS: ${importeDocumento(r.ventas)}`, 12, true, rosa);
  l.parrafo('El reporte incluye todos los pedidos filtrados, aunque la pantalla muestre solo los primeros 30. Los pedidos pendientes y anulados no suman a las ventas realizadas.', 9);
  l.parrafo('La sede del encabezado corresponde a la configuración vigente. El sistema aún no separa ventas por sucursal.', 8);
  return l.cerrar();
}
