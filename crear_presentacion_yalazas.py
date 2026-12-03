from pptx import Presentation
from pptx.util import Inches, Pt
from pptx.dml.color import RGBColor
from pptx.enum.text import PP_ALIGN, MSO_ANCHOR
from pptx.enum.shapes import MSO_SHAPE, MSO_CONNECTOR

prs=Presentation(); prs.slide_width=Inches(13.333); prs.slide_height=Inches(7.5)
BG='15191F'; WHITE='F7F3EC'; MUTED='BFC5CA'; ORANGE='F49A42'; RED='D8653B'; DARK='232A32'; LINE='525E68'; GREEN='81C7AA'
def color(h): return RGBColor.from_string(h)
def rect(s,x,y,w,h,fill,round=False,line=None):
 sh=s.shapes.add_shape(MSO_SHAPE.ROUNDED_RECTANGLE if round else MSO_SHAPE.RECTANGLE, Inches(x), Inches(y), Inches(w), Inches(h)); sh.fill.solid(); sh.fill.fore_color.rgb=color(fill); sh.line.fill.background() if not line else None
 if line: sh.line.color.rgb=color(line)
 return sh
def text(s,x,y,w,h,t,size=20,col=WHITE,bold=False,align=None):
 box=s.shapes.add_textbox(Inches(x),Inches(y),Inches(w),Inches(h)); tf=box.text_frame; tf.clear(); tf.word_wrap=True; tf.margin_left=tf.margin_right=Inches(.02); tf.margin_top=Inches(.02); tf.margin_bottom=0
 p=tf.paragraphs[0]; p.text=t; p.font.name='Arial'; p.font.size=Pt(size); p.font.bold=bold; p.font.color.rgb=color(col)
 if align is not None:p.alignment=align
 return box
def base(title,sub=None):
 s=prs.slides.add_slide(prs.slide_layouts[6]); s.background.fill.solid(); s.background.fill.fore_color.rgb=color(BG)
 text(s,.65,.42,12,.63,title,30,WHITE,True)
 if sub:text(s,.67,1.17,11.8,.5,sub,16,MUTED)
 rect(s,.67,7.12,11.95,.015,LINE); text(s,.68,7.17,10,.22,'YALAZA’S APP  ·  ARQUITECTURA DE SOFTWARE',9,MUTED); text(s,12.0,7.16,.55,.2,str(len(prs.slides)),9,MUTED,align=PP_ALIGN.RIGHT)
 return s
def box(s,x,y,w,h,title,body,accent=ORANGE):
 rect(s,x,y,w,h,DARK,True); rect(s,x,y,.07,h,accent); text(s,x+.23,y+.18,w-.45,.42,title,20,WHITE,True); text(s,x+.23,y+.75,w-.45,h-.9,body,17,MUTED)
def node(s,x,y,w,h,label,fill=DARK,fs=17):
 rect(s,x,y,w,h,fill,True); text(s,x+.1,y+.17,w-.2,h-.25,label,fs,WHITE,True,PP_ALIGN.CENTER)
def link(s,x1,y1,x2,y2):
 sh=s.shapes.add_connector(MSO_CONNECTOR.STRAIGHT, Inches(x1), Inches(y1), Inches(x2), Inches(y2)); sh.line.color.rgb=color(ORANGE); sh.line.width=Pt(2)

# 1
s=prs.slides.add_slide(prs.slide_layouts[6]); s.background.fill.solid();s.background.fill.fore_color.rgb=color(BG)
rect(s,8.35,0,4.98,7.5,'24211F'); rect(s,9.65,.8,2.15,4.4,'0D1014',True); rect(s,9.82,1.1,1.81,3.75,'F2E6D4',True); rect(s,10.05,1.45,1.35,1.05,RED,True); text(s,10.09,1.69,1.3,.4,'PEDIDO',16,WHITE,True,PP_ALIGN.CENTER); rect(s,10.04,2.72,1.37,.15,'C9B49C'); rect(s,10.04,3.03,1.08,.15,'C9B49C'); rect(s,10.04,3.7,1.36,.42,RED,True); text(s,8.84,5.75,3.85,.8,'CLIENTE · COCINA · REPARTO',14,ORANGE,True,PP_ALIGN.CENTER)
text(s,.72,.7,7.1,.5,'UNIVERSIDAD NACIONAL DE CAÑETE',14,ORANGE,True); text(s,.7,1.5,7.55,1.8,'Tendencias en arquitectura de software',36,WHITE,True); text(s,.72,3.25,7.2,.7,'Aplicadas a Yalaza’s App',28,ORANGE,True); text(s,.73,4.25,6.8,.9,'Arquitectura de Software  ·  Semana 13\nIngeniería de Sistemas',17,MUTED); text(s,.73,5.65,7.2,.9,'Arotinco · Cusihuaman · Marín\nRamos Huapaya · Ramos Zavala',15,WHITE)
# 2
s=base('El reto: coordinar cada pedido','De la compra en el celular a la preparación y entrega.')
for i,(a,b,desc) in enumerate([('1','Cliente','Selecciona productos y confirma el pedido.'),('2','Cocina','Recibe el pedido y actualiza su preparación.'),('3','Reparto','Consulta la entrega asignada y su destino.'),('4','Administración','Supervisa pedidos, productos y ventas.')]):
 x=.7+i*3.15; text(s,x,2.05,.6,.55,a,30,ORANGE,True); text(s,x,2.75,2.8,.5,b,21,WHITE,True); text(s,x,3.45,2.65,1.1,('Selecciona productos y confirma el pedido.','Recibe el pedido y actualiza su preparación.','Consulta la entrega asignada y su destino.','Supervisa pedidos, productos y ventas.')[i],17,MUTED)
text(s,.75,5.8,11.8,.55,'Necesidad central: compartir información oportuna entre los participantes.',20,GREEN,True)
# 3
s=base('Tres tendencias, tres funciones','Cada enfoque responde a una necesidad diferente del sistema.')
box(s,.7,2,3.85,3.35,'Serverless','Ejecuta procesos en la nube bajo demanda.\n\nEjemplo: enviar una notificación.',ORANGE)
box(s,4.75,2,3.85,3.35,'Eventos (EDA)','Comunica cambios para que distintos módulos reaccionen.\n\nEjemplo: pedido creado.',RED)
box(s,8.8,2,3.85,3.35,'Inteligencia artificial','Analiza datos para apoyar decisiones futuras.\n\nEjemplo: estimar la demanda.',GREEN)
text(s,.8,6.2,11.6,.4,'Se complementan y pueden adoptarse de manera gradual.',19,WHITE,True)
# 4
s=base('EDA: los módulos reaccionan a eventos','Un evento representa una acción relevante que ya ocurrió.')
node(s,.8,3,2.3,1,'Cliente\nconfirma',fs=17); node(s,4,3,2.55,1,'Pedido\ncreado',RED); link(s,3.1,3.5,4,3.5)
for y,l in [(2.15,'Cocina'),(3.25,'Notificaciones'),(4.35,'Administración')]:
 node(s,9.5,y,2.7,.72,l,fs=16);link(s,6.55,3.5,8.6,3.5);link(s,8.6,2.51,8.6,4.71);link(s,8.6,y+.36,9.5,y+.36)
text(s,.85,5.9,11.6,.6,'El registro y la entrega confiable requieren diseño, reintentos y supervisión.',17,MUTED)
# 5
s=base('EDA en Yalaza’s: evolución del pedido','Ejemplo propuesto para conectar cocina, reparto y seguimiento.')
stages=[('01','Pedido\ncreado'),('02','En\ncocina'),('03','En\ncamino'),('04','Pedido\nentregado')]
for i,(n,l) in enumerate(stages):
 x=.8+i*3.15; text(s,x,2.35,1,.4,n,18,ORANGE,True); node(s,x,2.95,2.55,1.25,l, RED if i==1 else DARK)
 if i<3:link(s,x+2.55,3.57,x+3.15,3.57)
text(s,.8,5.25,11.6,.9,'Firestore puede actualizar pantallas en tiempo real. Un bus de eventos y una auditoría completa serían decisiones adicionales.',19,MUTED)
# 6
s=base('Serverless: funciones que responden a una acción','El equipo desarrolla la lógica y el proveedor administra la infraestructura.')
node(s,.9,2.7,2.55,1.2,'Pedido\nconfirmado');node(s,5.2,2.7,2.8,1.2,'Función\nen la nube',RED);node(s,9.6,2.7,2.6,1.2,'Notificación\nal cliente');link(s,3.45,3.3,5.2,3.3);link(s,8,3.3,9.6,3.3)
text(s,1,5,11.5,1,'Aplicaciones propuestas: validar operaciones, calcular una tarifa de envío y procesar imágenes del menú.',19,WHITE)
text(s,1,6.17,11.3,.45,'El costo depende del consumo, los límites y los servicios utilizados.',15,MUTED)
# 7
s=base('IA: aprovechar los datos cuando existan','El informe plantea su incorporación como una etapa futura.')
box(s,.8,2,3.75,3.25,'Datos necesarios','Pedidos reales, productos, horarios y tiempos de atención.',ORANGE)
box(s,4.8,2,3.75,3.25,'Modelo','Aprende patrones a partir de datos suficientes y evaluados.',RED)
box(s,8.8,2,3.75,3.25,'Aplicación','Sugiere productos o estima demanda y tiempos de entrega.',GREEN)
text(s,.85,5.95,11.6,.7,'Antes de usar IA: recopilar datos de calidad y proteger la información personal.',17,MUTED)
# 8
s=base('Comparación de las tendencias','La elección depende de la necesidad y la etapa del proyecto.')
cols=[.8,3.4,6.4,9.45]; widths=[2.5,2.9,2.95,2.95]
rows=[['Criterio','Serverless','Eventos (EDA)','IA'],['Propósito','Ejecutar lógica','Comunicar cambios','Apoyar decisiones'],['Ejemplo','Notificación','Pedido creado','Prever demanda'],['Requisito','Funciones y reglas','Eventos y gestión de fallos','Datos reales y evaluación'],['Complejidad','Baja a media','Media a alta','Alta']]
for r,row in enumerate(rows):
 y=2.05+r*.78
 for c,v in enumerate(row):
  rect(s,cols[c],y,widths[c]-.07,.7,RED if r==0 else DARK)
  text(s,cols[c]+.12,y+.13,widths[c]-.3,.51,v,15,WHITE if r==0 else MUTED,r==0)
# 9
s=base('Arquitectura propuesta para Yalaza’s','Esquema conceptual de una posible evolución del proyecto.')
node(s,.75,2.15,2.65,1,'App Android\nKotlin');node(s,4.6,2.15,3.1,1,'Firebase\nAuth + Firestore',RED);node(s,9.55,2.15,2.95,1,'Cocina y\nadministración');link(s,3.4,2.65,4.6,2.65);link(s,7.7,2.65,9.55,2.65)
node(s,4.6,4.25,3.1,1,'Funciones\nen la nube');node(s,9.55,4.25,2.95,1,'Notificaciones\ny reparto');link(s,6.15,3.15,6.15,4.25);link(s,7.7,4.75,9.55,4.75)
text(s,.78,5.95,11.8,.65,'Eventos e IA se incorporarían según las necesidades y los datos disponibles.',17,MUTED)
# 10
s=base('Ruta de evolución recomendada','Una propuesta gradual para evitar complejidad antes de tiempo.')
for i,(a,b,c) in enumerate([('1','Base funcional','Consolidar pedidos, estados, roles y reglas de seguridad.'),('2','Automatización','Evaluar funciones serverless donde aporten valor.'),('3','Más módulos','Diseñar eventos, reintentos y seguimiento de errores.'),('4','Analítica e IA','Evaluar modelos cuando haya datos reales suficientes.')]):
 y=1.95+i*1.12; text(s,.82,y,.65,.55,a,28,ORANGE,True); text(s,1.65,y,3.05,.55,b,20,WHITE,True); text(s,4.9,y,7.2,.65,c,18,MUTED)
# 11
s=base('Conclusiones','Una arquitectura puede crecer junto con el restaurante.')
text(s,.9,2.05,11.6,.85,'01   Serverless permite automatizar tareas sin administrar servidores.',21,WHITE)
text(s,.9,3.1,11.6,.85,'02   Los eventos pueden coordinar módulos a medida que el sistema crece.',21,WHITE)
text(s,.9,4.15,11.6,.85,'03   La IA necesita datos reales y una evaluación previa de sus resultados.',21,WHITE)
rect(s,.9,5.6,11.5,.75,RED,True); text(s,1.12,5.78,11.05,.4,'Objetivo: mejorar la coordinación y la atención de cada pedido.',19,WHITE,True,PP_ALIGN.CENTER)
# 12
s=base('Fuente y contexto del proyecto')
text(s,.9,2,11.4,1.1,'Tendencias Arquitectónicas Aplicadas a Yalazas App (3).pdf',22,WHITE,True)
text(s,.9,3.15,11.3,1.2,'Informe académico de Arquitectura de Software, Semana 13. Universidad Nacional de Cañete, 2026.',18,MUTED)
text(s,.9,4.6,11.3,1.2,'Los ejemplos de pedidos, cocina, reparto y administración se relacionan con el proyecto Yalaza’s App. Los diagramas son ilustraciones conceptuales.',18,MUTED)
prs.save('Yalazas_Tendencias_Arquitectura.pptx')
