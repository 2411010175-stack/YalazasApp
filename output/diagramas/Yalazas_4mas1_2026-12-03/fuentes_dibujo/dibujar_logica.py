"""Vista lógica UML en SVG y PNG con distribución determinista para lectura.
No modifica el código de las aplicaciones ni usa datos de clientes.
"""
from pathlib import Path
from PIL import Image, ImageDraw, ImageFont
from xml.sax.saxutils import escape
import json

OUT=Path(__file__).resolve().parents[1]
W,H=4200,3700
im=Image.new('RGB',(W,H),'white'); d=ImageDraw.Draw(im)
svg=[f'<svg xmlns="http://www.w3.org/2000/svg" width="{W}" height="{H}" viewBox="0 0 {W} {H}">',
     '<rect width="100%" height="100%" fill="white"/>']
fonts={}
def ft(size,bold=False):
    key=(size,bold)
    if key not in fonts:
        fonts[key]=ImageFont.truetype(r'C:\Windows\Fonts\arialbd.ttf' if bold else r'C:\Windows\Fonts\arial.ttf',size)
    return fonts[key]
def text(x,y,s,size=27,bold=False,color='#233B53',anchor='left'):
    font=ft(size,bold)
    d.text((x,y),s,font=font,fill=color,anchor='mt' if anchor=='center' else 'lt')
    svg.append(f'<text x="{x}" y="{y+size*.85}" text-anchor="'+('middle' if anchor=='center' else 'start')+f'" font-family="Arial" font-size="{size}" font-weight="'+('bold' if bold else 'normal')+f'" fill="{color}">{escape(s)}</text>')
def rect(x,y,w,h,fill='#F7F9FC',stroke='#A6B6C7',r=8):
    d.rounded_rectangle((x,y,x+w,y+h),r,fill=fill,outline=stroke,width=2)
    svg.append(f'<rect x="{x}" y="{y}" width="{w}" height="{h}" rx="{r}" fill="{fill}" stroke="{stroke}" stroke-width="2"/>')
def line(points,color='#526B83',width=4,dashed=False):
    d.line(points,fill=color,width=width,joint='curve')
    dash=' stroke-dasharray="12 8"' if dashed else ''
    svg.append('<polyline points="'+' '.join(f'{x},{y}' for x,y in points)+f'" fill="none" stroke="{color}" stroke-width="{width}"{dash}/>')
def wrap(s,width,size):
    words=s.split(); out=[]; cur=''
    for word in words:
        candidate=(cur+' '+word).strip()
        if cur and d.textlength(candidate,font=ft(size))>width:
            out.append(cur); cur=word
        else: cur=candidate
    if cur: out.append(cur)
    return out

panels=[]
def cls(name,fields,stereo='',methods=()): return (name,fields,stereo,methods)
panels=[
('A','Identidad y autorización',[
 cls('UserProfile',['uid, name, phone : String','role : String; active : Boolean','vehicleType / Plate / Model'],methods=['Perfil en users/{uid}']),
 cls('Role',['CLIENTE / MESERO / COCINERO','REPARTIDOR / ADMIN','ADMIN persiste ADMINISTRADOR']),
],['Authentication identifica; Firestore Rules consulta role y active.',
    'El usuario no puede concederse permisos ni activar su cuenta por UI.']),
('B','Catálogo y variantes del carrito',[
 cls('Product',['id, name, imageUrl, category','price, originalPrice : Double','isAvailable, allowsSauces, maxSauces']),
 cls('TarjetaCatalogo',['Proyección en catalog_cards','Textos, precio, foto y opciones'],methods=['aProducto(id)']),
 cls('ArticuloCarrito',['product : Product; quantity : Int','notes; selectedSauces','precioUnitarioFinal / subtotal']),
 cls('PromocionProducto',['productId; offerPrice; active'],methods=['aplicarA(producto)']),
 cls('RepositorioCarrito',['items : LiveData','Variantes por notas y salsas'],'Singleton', ['agregar / cantidad / total']),
],['ArticuloCarrito → Product. RepositorioCarrito mantiene variantes.',
    'TarjetaCatalogo es proyección; el detalle carga el producto completo.']),
('C','Complementos y promociones',[
 cls('ProductoConfigurado',['descripcion : String','precioUnitario; ahorroUnitario'],'interface'),
 cls('DecoradorProducto',['anterior : ProductoConfigurado'],'abstract / Decorator'),
 cls('ProductoBase',['producto : Product'],'adaptador'),
 cls('DecoradorOferta',['precioOferta; etiqueta'],'Decorator'),
 cls('DecoradorSalsas',['salsas; cantidadIncluida','cantidadExtra; recargo'],'Decorator'),
 cls('DecoradoresProducto',[],'object',['configurar(producto, salsas)']),
],['ProductoBase y DecoradorProducto realizan ProductoConfigurado.',
    'Oferta y Salsas heredan DecoradorProducto; envuelve anterior.']),
('D','Construcción y registro del pedido',[
 cls('ConstructorPedido',['Perfil + artículos + entrega/pago'],'Builder',['construir() : SolicitudPedido']),
 cls('SolicitudPedido',['items; profile; requestId','serviceType; tableNumber','totalAmount; deliveryFee; versión']),
 cls('Order',['id, userId, status, serviceType','total; items; paymentStatus','paymentProofStatus; inventoryUsage']),
 cls('OrderItem',['productId; name; quantity','subtotal; notes; selectedSauces']),
 cls('RepositorioPedidos',['Fachada de compra y persistencia'],'Facade / Repository',['registrar / conciliar / cancelar']),
],['ConstructorPedido → SolicitudPedido → RepositorioPedidos → Order.',
    'Order compone 1..* OrderItem. Las líneas conservan precio histórico.']),
('E','Receta, insumos y disponibilidad',[
 cls('Insumo',['id; name; unit = u / g / ml','stock; lowThreshold; pauseThreshold','lastConsumedOrderId']),
 cls('RecetaProducto',['productId; ingredients','sauceSlotsMl; sauceIngredients']),
 cls('IngredienteReceta',['ingredientId : String','quantity : Double']),
 cls('CalculadoraInsumos',[],'object',['evaluarProducto / salsasDisponibles','demandaArticulo / receta completa']),
 cls('RepositorioProductos',['products o catalog_cards','promotions + recipes + ingredients'],'Repository / Observer',['Flow; awaitClose cancela escucha']),
],['RecetaProducto compone IngredienteReceta → Insumo por ID.',
    'Capacidad mínima por receta; pausa manual/roja y salsas en ml.']),
('F','Entrega y tarifa versionada',[
 cls('EstrategiaTarifaEntrega',[],'interface / Strategy',['calcular(distanciaKm) : Double']),
 cls('ConfiguracionTarifaEntrega',['version; baseCents; extraKmCents','includedMeters; valida()']),
 cls('TarifaPorDistancia',['configuracion'],'Strategy',['Base + km adicional iniciado']),
 cls('TarifaRetiroEnLocal',[],'object / Strategy',['calcular(...) = 0']),
 cls('RepositorioTarifasEntrega',['Vigente + historial inmutable'],'Repository',['escuchar / guardar nueva versión']),
],['TarifaPorDistancia y Retiro realizan EstrategiaTarifaEntrega.',
    'Order conserva deliveryFee y deliveryTariffVersion de la venta.']),
('G','Ciclo de vida del pedido',[
 cls('EstadoPedido',['tipo : OrderStatus'],'sealed / State',['siguientes(rol) / opciones / permite']),
 cls('OrderStatus',['PENDIENTE / EN_PROCESO','LISTO_PARA_ENTREGA / EN_CAMINO','ENTREGADO / CANCELADO']),
 cls('RepositorioEstadosPedido',['Relee estado y rol en transacción'],'Repository',['cocina / cancelar / reparto / mesa']),
],['State: Pendiente, EnProceso, Listo, EnCamino, Entregado y Cancelado.',
    'Order.status es String; el repositorio consulta State antes de escribir.',
    'Rules vuelve a autorizar rol, propiedad, estado y campos.']),
('H','Pago privado y seguimiento',[
 cls('RepositorioImagenes',['Fotos públicas → Cloudinary','Comprobante JPEG → Firestore'],'Repository',['subir / obtener / revisar']),
 cls('UbicacionRepartidor',['latitude; longitude; accuracyMeters','updatedAt : Timestamp'],methods=['esValida / esReciente']),
 cls('RepositorioUbicacionRepartidor',['Posición por pedido EN_CAMINO'],'Repository'),
 cls('RepositorioRutaEstimada',['Ruta aproximada vía OSRM'],'Repository',['consultar(origen, destino, callback)']),
],['orders/{id}/privado/comprobante: solo dueño y administrador.',
    'orders/{id}/tracking/actual: repartidor asignado publica la posición.',
    'Revisión de pago separada de status; no hay verificación bancaria automática.']),
('I','Repositorios e infraestructura compartida',[
 cls('ServiciosFirebase',['auth : FirebaseAuth','firestore : FirebaseFirestore','storage : FirebaseStorage'],'object / Singleton'),
 cls('RepositorioMesas',['settings/salon'],'Repository'),
 cls('RepositorioSucursales',['settings/branches'],'Repository'),
 cls('RepositorioPromociones',['promotions/{productId}'],'Repository'),
],['Los repositorios de datos reutilizan ServiciosFirebase.',
    'Sucursales: solo nombre y dirección visibles; no partición operativa.',
    'Storage se conserva como referencia, sin subidas actuales.']),
]

text(W//2,28,'Yalaza’s — Vista lógica ampliada del modelo 4+1',52,True,anchor='center')
text(W//2,94,'Clases y contratos reales, agrupados para explicar el dominio y sus patrones',29,anchor='center')
coords={}
for index,(letter,title,nodes,notes) in enumerate(panels):
    row,col=divmod(index,3); x=70+col*1410; y=160+row*1030; pw,ph=1240,880
    coords[letter]=(x,y,pw,ph)
    rect(x,y,pw,ph)
    rect(x,y,pw,62,'#173A5E','#173A5E')
    text(x+25,y+15,letter+'. '+title,30,True,'#FFFFFF')
    for k,(name,fields,stereo,methods) in enumerate(nodes):
        rr,cc=divmod(k,2); cx=x+24+cc*608; cy=y+86+rr*215; cw=584; ch=195
        rect(cx,cy,cw,ch,'#FFFFFF','#7B91A8',3)
        rect(cx,cy,cw,56,'#E8EFF8','#7B91A8',3)
        if stereo:
            text(cx+cw/2,cy+5,'«'+stereo+'»',18,False,anchor='center')
            text(cx+cw/2,cy+27,name,24,True,anchor='center')
        else: text(cx+cw/2,cy+17,name,25,True,anchor='center')
        yy=cy+67
        for f in fields:
            for part in wrap(f,cw-28,23): text(cx+14,yy,part,23); yy+=28
        if methods:
            line([(cx,yy+1),(cx+cw,yy+1)],'#A6B6C7',1)
            yy+=9
            for method in methods:
                for part in wrap(method,cw-28,22): text(cx+14,yy,part,22); yy+=27
        assert yy<cy+ch+3,(name,yy,cy+ch)
    yy=y+752
    for note in notes:
        for part in wrap(note,pw-42,24): text(x+21,yy,part,24); yy+=29
    assert yy<=y+ph-8,(letter,yy)

def connector(points,n,cx,cy):
    line(points,'#526B83',4)
    x0,y0=points[-2]; x1,y1=points[-1]
    if x1==x0:
        sign=1 if y1>y0 else -1
        pts=[(x1,y1),(x1-11,y1-sign*19),(x1+11,y1-sign*19)]
    else:
        sign=1 if x1>x0 else -1
        pts=[(x1,y1),(x1-sign*19,y1-11),(x1-sign*19,y1+11)]
    d.polygon(pts,fill='#526B83')
    svg.append('<polygon points="'+' '.join(f'{x},{y}' for x,y in pts)+'" fill="#526B83"/>')
    d.ellipse((cx-22,cy-22,cx+22,cy+22),fill='white',outline='#E81B62',width=3)
    svg.append(f'<circle cx="{cx}" cy="{cy}" r="22" fill="white" stroke="#E81B62" stroke-width="3"/>')
    text(cx,cy-14,str(n),26,True,'#173A5E','center')

# Conexiones por corredores libres; los números remiten a la leyenda.
connector([(420,1040),(420,1190)],1,420,1114)
connector([(1820,1040),(1820,1100),(930,1100),(930,1190)],2,1360,1100)
connector([(2890,550),(2720,550)],3,2805,550)
connector([(2400,1190),(2400,1040)],4,2400,1114)
connector([(610,2220),(610,2070)],5,610,2145)
connector([(3510,2070),(3510,2130),(1100,2130),(1100,2070)],6,2700,2130)
connector([(1850,2220),(1850,2175),(230,2175),(230,2070)],7,1430,2175)

rect(70,3290,4060,280,'#F6F8FB','#BCC8D4')
text(100,3310,'Colaboraciones que conectan los bloques',31,True)
relations=[
'1. El perfil aporta identidad, rol y contacto a la construcción del pedido.',
'2. Las variantes del carrito se copian al Builder y a la solicitud.',
'3. Decorator configura precio y descripción sin modificar Product.',
'4. Recetas e insumos determinan qué productos puede ofrecer la carta.',
'5. State y el repositorio validan las transiciones del pedido remoto.',
'6. Strategy calcula la entrega; el pedido conserva tarifa y versión.',
'7. Pago, comprobante y ubicación se vinculan por ID al pedido.',
'Los repositorios reutilizan el Singleton; no hay Factory Method de paneles acreditada.'
]
for i,t in enumerate(relations):
    col=i//4; row=i%4
    for j,part in enumerate(wrap(t,1930,25)):
        text(100+col*2020,3370+row*43+j*28,part,25)
text(W//2,3600,'MESA: descuento transaccional temporal. Cliente/POS: sin descuento mientras no se active OrderApi.',26,True,anchor='center')
text(W//2,3645,'Código local revisado el 03/12/2026. Modelo de clases: detalle persistido por ID, no claves foráneas.',23,anchor='center')
svg.append('</svg>')
(OUT/'svg/02_vista_logica.svg').write_text('\n'.join(svg),encoding='utf8')
im.save(OUT/'png/02_vista_logica.png',dpi=(200,200))
(OUT/'fuentes_dibujo').mkdir(exist_ok=True)
data=[{'bloque':a,'titulo':b,'clases':[n[0] for n in ns]} for a,b,ns,nt in panels]
(OUT/'fuentes_dibujo/modelo_logico.json').write_text(json.dumps(data,ensure_ascii=False,indent=2),encoding='utf8')
print('Vista lógica: '+str(im.size))
