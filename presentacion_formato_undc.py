from pptx import Presentation
from pptx.util import Inches, Pt
from pptx.dml.color import RGBColor
from pptx.enum.text import PP_ALIGN
from pptx.enum.shapes import MSO_SHAPE, MSO_CONNECTOR

r=Presentation(); r.slide_width=Inches(13.333); r.slide_height=Inches(7.5)
navy='153C70'; blue='4285EC'; pale='EDF4FC'; black='141C28'; gray='505D6B'; white='FFFFFF'; green='287759'
def rgb(c): return RGBColor.from_string(c)
def rect(s,x,y,w,h,c,rounded=False):
 z=s.shapes.add_shape(MSO_SHAPE.ROUNDED_RECTANGLE if rounded else MSO_SHAPE.RECTANGLE, Inches(x), Inches(y), Inches(w), Inches(h));z.fill.solid();z.fill.fore_color.rgb=rgb(c);z.line.fill.background();return z
def text(s,x,y,w,h,t,sz=18,c=black,b=False,align=None,font='Arial'):
 z=s.shapes.add_textbox(Inches(x), Inches(y), Inches(w), Inches(h));f=z.text_frame;f.clear();f.word_wrap=True;f.margin_left=Inches(.02);f.margin_right=Inches(.02);f.margin_top=Inches(.02);f.margin_bottom=0;p=f.paragraphs[0];p.text=t;p.font.name=font;p.font.size=Pt(sz);p.font.bold=b;p.font.color.rgb=rgb(c)
 if align is not None:p.alignment=align
 return z
def slide(title=None):
 s=r.slides.add_slide(r.slide_layouts[6]);s.background.fill.solid();s.background.fill.fore_color.rgb=rgb(white)
 text(s,.35,.15,4.3,.48,'UNDC  |  INGENIERÍA DE SISTEMAS',12,navy,True)
 text(s,9.05,.13,3.85,.53,'UNIVERSIDAD NACIONAL DE CAÑETE\nARQUITECTURA DE SOFTWARE',10,black,True,PP_ALIGN.RIGHT)
 rect(s,.35,.76,12.65,.018,'B3C9E4');rect(s,0,7.21,13.333,.29,blue);text(s,.8,7.24,11.8,.2,'Universidad Nacional de Cañete - UNDC 2026. Todos los derechos reservados',9,white,True,PP_ALIGN.CENTER);text(s,12.7,6.95,.35,.2,str(len(r.slides)),10,gray,False,PP_ALIGN.RIGHT)
 if title:text(s,.62,.97,12.1,.6,title,27,navy,True)
 return s
def para(s,x,y,w,heading,body):
 text(s,x,y,w,.4,heading,19,navy,True);text(s,x,y+.53,w,1.05,body,17,gray)
def node(s,x,y,w,h,t,c=pale):
 rect(s,x,y,w,h,c,True);text(s,x+.1,y+.16,w-.2,h-.2,t,16,navy,True,PP_ALIGN.CENTER)
def line(s,x1,y1,x2,y2):
 z=s.shapes.add_connector(MSO_CONNECTOR.STRAIGHT, Inches(x1), Inches(y1), Inches(x2), Inches(y2));z.line.color.rgb=rgb(blue);z.line.width=Pt(2)
def table(s,rows,widths,y=1.92,rowh=.64,fs=15):
 x=.63
 for ri,row in enumerate(rows):
  x=.63
  for ci,v in enumerate(row):
   col=navy if ri==0 else ('EDF4FC' if ri%2 else 'F7F9FC');rect(s,x,y+ri*rowh,widths[ci]-.025,rowh-.025,col);text(s,x+.09,y+ri*rowh+.1,widths[ci]-.18,rowh-.1,v,fs,white if ri==0 else black,ri==0)
   x+=widths[ci]

s=slide();text(s,.9,1.15,11.5,1.05,'TENDENCIAS EN ARQUITECTURA DE SOFTWARE APLICADAS A YALAZA’S APP',28,black,True,PP_ALIGN.CENTER,'Times New Roman')
text(s,1.3,2.6,10.7,.35,'AUTORES:',18,black,True,PP_ALIGN.CENTER,'Times New Roman');text(s,1.3,2.98,10.7,1.37,'AROTINCO CHUMPITAZ JESUS\nCUSIHUAMAN ROJAS SANDRO\nMARÍN SANCHEZ SHANTAL\nRAMOS HUAPAYA ALEX\nRAMOS ZAVALA ROBERT',17,black,False,PP_ALIGN.CENTER,'Times New Roman')
text(s,1.3,4.6,10.7,.35,'DOCENTE:',18,black,True,PP_ALIGN.CENTER,'Times New Roman');text(s,1.3,4.97,10.7,.32,'LUIS ENRIQUE RAMIREZ PACHECO',17,black,False,PP_ALIGN.CENTER,'Times New Roman');text(s,1.3,5.52,10.7,.35,'CURSO:',18,black,True,PP_ALIGN.CENTER,'Times New Roman');text(s,1.3,5.9,10.7,.35,'ARQUITECTURA DE SOFTWARE - VI - T - B2',17,black,False,PP_ALIGN.CENTER,'Times New Roman')

s=slide('Introducción: ¿qué es Yalaza’s App?')
text(s,.75,1.75,11.8,.85,'Aplicación para apoyar la operación del restaurante y coordinar la atención entre sus diferentes áreas.',21,black)
para(s,.8,3.05,3.7,'Clientes y meseros','Consultan productos y gestionan pedidos para mesa, retiro o reparto.')
para(s,4.75,3.05,3.7,'Cocina y reparto','Preparan las comandas, actualizan estados y gestionan entregas.')
para(s,8.7,3.05,3.7,'Administración','Gestiona productos, insumos, mesas, usuarios y reportes de ventas.')
text(s,.8,6.2,11.6,.45,'Base tecnológica observada: Android/Kotlin, Firebase y panel web administrativo.',16,navy,True)

s=slide('El flujo abarca más que registrar pedidos')
st=[('Cliente / mesero','Registra pedido'),('Cocina','Prepara y marca listo'),('Atención / reparto','Entrega según modalidad'),('Administración','Revisa operación y ventas')]
for i,(a,b) in enumerate(st):
 x=.7+i*3.16;node(s,x,2.15,2.75,1.1,a);text(s,x,3.48,2.75,.8,b,17,gray,False,PP_ALIGN.CENTER)
 if i<3:line(s,x+2.75,2.7,x+3.16,2.7)
rect(s,.8,5.2,11.7,.9,pale,True);text(s,1.05,5.4,11.2,.55,'Procesos relacionados: mesas, catálogo, inventario, tarifas, usuarios y seguimiento.',18,navy,True,PP_ALIGN.CENTER)
text(s,.83,6.34,11.6,.4,'El diagrama resume el alcance del código; su disponibilidad depende de configuración y pruebas.',13,gray)

s=slide('Diez tendencias evaluadas: criterios de decisión')
text(s,.72,1.67,11.7,.55,'Se priorizan coordinación operativa, automatización en la nube y valor futuro de los datos.',18,gray)
rows=[['Tendencia de la semana 13','Valor para Yalaza’s','Decisión'],['1. Arquitecturas impulsadas por IA','Predicción y personalización','Seleccionada'],['2. Arquitectura basada en eventos','Coordinación entre módulos','Seleccionada'],['3. Microservicios 2.0 / componible','Separación de capacidades','Revisar al crecer'],['4. Limpia / hexagonal / DDD','Mantenimiento y reglas del negocio','Complementaria'],['5. Serverless / FaaS','Automatizar procesos en la nube','Seleccionada']]
table(s,rows,[5.3,4.7,2.05],2.36,.62,15)

s=slide('Evaluación de las demás tendencias')
rows=[['Tendencia de la semana 13','Valor para Yalaza’s','Decisión'],['6. Edge computing','Procesamiento cerca del dispositivo','Menor prioridad'],['7. Zero Trust','Protección de identidades y accesos','Transversal'],['8. Multi-cloud / cloud-native','Portabilidad y servicios administrados','Evaluar costos'],['9. Data mesh','Gestión de datos por dominios','Menor prioridad'],['10. Low-code / no-code','Prototipado y automatización','Complementaria']]
table(s,rows,[5.3,4.7,2.05],1.95,.66,15)
text(s,.75,6.26,11.8,.55,'La selección es cualitativa: Zero Trust y arquitectura limpia siguen siendo importantes para el proyecto.',15,gray)

s=slide('Comparación de las tres tendencias seleccionadas')
rows=[['Criterio','Eventos (EDA)','Serverless / FaaS','IA'],['Propósito','Comunicar cambios','Ejecutar lógica','Analizar y predecir'],['Ejemplo','Pedido listo','Notificación automática','Prever demanda'],['Beneficio','Mejor coordinación','Menos gestión de servidores','Apoyo a decisiones'],['Requisito','Reintentos y control de fallos','Funciones y control de costos','Datos reales y evaluación'],['Momento','Al integrar más procesos','Según necesidad concreta','Tras reunir datos suficientes']]
table(s,rows,[2.22,3.28,3.28,3.27],1.85,.68,14)

s=slide('Arquitectura basada en eventos: aplicación futura')
text(s,.75,1.7,11.8,.5,'Un cambio del negocio puede activar acciones en varias áreas.',18,gray)
node(s,.8,2.65,2.5,1,'Pedido listo', 'D8E9FB');node(s,4.05,2.65,2.65,1,'Evento publicado');line(s,3.3,3.15,4.05,3.15)
for y,label in [(2.05,'Avisar al mesero'),(3.0,'Preparar reparto'),(3.95,'Actualizar seguimiento')]:node(s,9.2,y,3.0,.7,label);line(s,6.7,3.15,8.5,3.15);line(s,8.5,2.4,8.5,4.3);line(s,8.5,y+.35,9.2,y+.35)
text(s,.8,5.55,11.7,.85,'Beneficio esperado: coordinar áreas con menor dependencia directa. Requiere diseñar registro, reintentos e idempotencia.',18,black)

s=slide('Serverless: aplicación futura')
para(s,.8,2,5.55,'¿Cómo se aplicaría?','Una función en la nube podría enviar avisos, procesar imágenes o ejecutar validaciones específicas.')
para(s,6.9,2,5.55,'¿Qué aportaría?','Menor administración de infraestructura y capacidad de ajustarse a la demanda.')
rect(s,.8,4.6,11.7,1.2,pale,True);text(s,1.1,4.88,11.1,.7,'Actualmente existen servicios Firebase y código de Functions. Su uso efectivo depende del despliegue y la configuración.',18,navy,True,PP_ALIGN.CENTER)
text(s,.8,6.17,11.5,.4,'El costo depende de ejecuciones, servicios y cuotas aplicables.',14,gray)

s=slide('IA: aplicación futura con datos reales')
for i,(a,b) in enumerate([('Datos','Pedidos, horarios, productos y tiempos.'),('Modelo','Analizar patrones y validar resultados.'),('Decisión','Sugerir productos y anticipar demanda.')]):
 x=.8+i*4.15;node(s,x,2.2,3.65,.8,a);text(s,x+.1,3.22,3.45,1.0,b,18,gray,False,PP_ALIGN.CENTER)
text(s,.8,5.2,11.5,.95,'Beneficios posibles: planificar insumos, apoyar la cocina y mejorar las recomendaciones. Se necesitan datos suficientes, calidad y protección de la información.',19,black)

s=slide('Beneficios esperados para el restaurante')
para(s,.8,1.95,5.5,'Operación coordinada','Eventos para conectar los cambios de pedido con cocina, meseros y reparto.')
para(s,6.9,1.95,5.5,'Automatización','Funciones para avisos y procesos repetitivos con menos trabajo manual.')
para(s,.8,4.35,5.5,'Planificación','Análisis de datos para estimar demanda y anticipar necesidades de insumos.')
para(s,6.9,4.35,5.5,'Experiencia del cliente','Seguimiento más oportuno y posibles sugerencias personalizadas.')

s=slide('Ruta de evolución para Yalaza’s')
for i,(a,b) in enumerate([('1. Consolidar','Validar roles, pedidos, mesas y seguridad.'),('2. Automatizar','Incorporar funciones donde aporten valor.'),('3. Desacoplar','Diseñar eventos para procesos que lo necesiten.'),('4. Analizar','Reunir datos reales y evaluar posibles modelos de IA.')]):
 y=1.85+i*1.13;text(s,.85,y,3.25,.5,a,20,navy,True);text(s,4.2,y,8.1,.65,b,18,gray);rect(s,.85,y+.78,11.45,.015,'CBD9E7')

s=slide('Conclusión general')
text(s,.85,1.95,11.7,1.3,'Yalaza’s App integra diversas actividades del restaurante y necesita coordinar información entre sus usuarios y módulos.',23,black)
text(s,.85,3.55,11.7,1.35,'Serverless, eventos e IA aportan capacidades complementarias. Su adopción debe responder a necesidades reales, datos disponibles y recursos del proyecto.',21,gray)
rect(s,.85,5.55,11.65,.8,navy,True);text(s,1.05,5.73,11.25,.45,'Una evolución gradual facilita un crecimiento ordenado y sostenible.',19,white,True,PP_ALIGN.CENTER)

s=slide('Fuentes y alcance de la presentación')
text(s,.85,1.9,11.7,.8,'• S13 AS tendencias en la Arquitectura - alumnos.pptx, Semana 13.',18,black)
text(s,.85,2.8,11.7,.9,'• Tendencias Arquitectónicas Aplicadas a Yalazas App (3).pdf.',18,black)
text(s,.85,3.75,11.7,1.1,'• Repositorio AplicacionYalazas: módulos Android, panel web y documentación técnica del proyecto.',18,black)
text(s,.85,5.15,11.7,.9,'Las aplicaciones y beneficios de las tendencias se presentan como propuestas futuras.',18,gray)
r.save('Yalazas_Tendencias_Formato_UNDC.pptx')
