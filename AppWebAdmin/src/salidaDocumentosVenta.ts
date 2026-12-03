import estilosDocumento from './documentosVenta.css?inline';
import type { TipoDocumentoVenta } from './documentosVenta';

/** Archivo generado localmente: no sube el reporte ni la foto privada a ningún servidor. */
export function descargarPDFVenta(bytes: Uint8Array, nombre: string) {
  const url = URL.createObjectURL(new Blob([new Uint8Array(bytes)], { type: 'application/pdf' }));
  const enlace = document.createElement('a'); enlace.href = url; enlace.download = nombre;
  document.body.append(enlace); enlace.click(); enlace.remove();
  window.setTimeout(() => URL.revokeObjectURL(url), 30000);
}

let logo: Promise<Uint8Array | undefined> | undefined;
export function obtenerLogoDocumento(): Promise<Uint8Array | undefined> {
  return logo ??= fetch(`${import.meta.env.BASE_URL}yalaza-logo.png`).then(async r => r.ok ? new Uint8Array(await r.arrayBuffer()) : undefined).catch(() => undefined);
}

/** Imprime únicamente el documento en un marco aislado, sin mapas, botones ni fotos bancarias. */
export async function imprimirDocumentoVenta(documento: HTMLElement, tipo: TipoDocumentoVenta): Promise<void> {
  document.querySelector('iframe[data-impresion-venta]')?.remove();
  const marco = document.createElement('iframe');
  marco.dataset.impresionVenta = 'true'; marco.title = 'Impresión de venta';
  Object.assign(marco.style, { position: 'fixed', width: '1px', height: '1px', left: '-10000px', border: '0' });
  document.body.append(marco);
  try {
    const doc = marco.contentDocument, ventana = marco.contentWindow;
    if (!doc || !ventana) throw new Error('No se pudo preparar la impresión. Descarga el PDF e imprímelo desde tu visor.');
    const estilo = doc.createElement('style');
    estilo.textContent = `${estilosDocumento}\n@page{size:${tipo === 'ticket' ? '80mm 297mm' : 'A4'};margin:${tipo === 'ticket' ? '4mm' : '12mm'}}body{margin:0;background:#fff;color:#202323}`;
    doc.head.append(estilo);
    const copia = documento.cloneNode(true) as HTMLElement;
    copia.querySelectorAll('img').forEach(img => { img.src = new URL(img.getAttribute('src') || '', window.location.href).href; });
    doc.body.append(copia);
    await Promise.all(Array.from(doc.images).map(img => img.decode().catch(() => {})));
    await doc.fonts.ready;
    ventana.addEventListener('afterprint', () => marco.remove(), { once: true });
    ventana.focus(); ventana.print();
  } catch (e) { marco.remove(); throw e; }
}
