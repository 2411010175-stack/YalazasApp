from pptx import Presentation
from pptx.util import Inches, Pt
from pptx.dml.color import RGBColor
from pptx.enum.text import PP_ALIGN
from pptx.enum.shapes import MSO_SHAPE
r=Presentation();r.slide_width=Inches(13.333);r.slide_height=Inches(7.5)
navy='163F73';blue='4285EC';pale='EDF4FC';gray='39485A';black='172334';white='FFFFFF'
def rgb(x):return RGBColor.from_string(x)
def rect(s,x,y,w,h,c):
 z=s.shapes.add_shape(MSO_SHAPE.RECTANGLE,Inches(x),Inches(y),Inches(w),Inches(h));z.fill.solid();z.fill.fore_color.rgb=rgb(c);z.line.fill.background()
def text(s,x,y,w,h,t,size=18,color=black,bold=False,align=None,font='Arial'):
 z=s.shapes.add_textbox(Inches(x),Inches(y),Inches(w),Inches(h));f=z.text_frame;f.clear();f.word_wrap=True;f.margin_left=Inches(.03);f.margin_right=Inches(.03);f.margin_top=Inches(.02);f.margin_bottom=0;p=f.paragraphs[0];p.text=t;p.font.name=font;p.font.size=Pt(size);p.font.bold=bold;p.font.color.rgb=rgb(color)
 if align is not None:p.alignment=align
 return z
def slide(title):
 s=r.slides.add_slide(r.slide_layouts[6]);s.background.fill.solid();s.background.fill.fore_color.rgb=rgb(white)
 text(s,.4,.15,5,.3,'UNDC  |  INGENIER\u00cdA DE SISTEMAS',12,navy,True)
 text(s,8.7,.13,4.2,.48,'UNIVERSIDAD NACIONAL DE CA\u00d1ETE\nARQUITECTURA DE SOFTWARE',10,black,True,PP_ALIGN.RIGHT)
 rect(s,.4,.74,12.5,.02,'B6CBE1');rect(s,0,7.2,13.333,.3,blue)
 text(s,.8,7.22,11.8,.24,'Universidad Nacional de Ca\u00f1ete - UNDC 2026. Todos los derechos reservados',9,white,True,PP_ALIGN.CENTER)
 text(s,12.6,6.95,.35,.18,str(len(r.slides)),9,gray,False,PP_ALIGN.RIGHT)
 if title:text(s,.65,.92,12.1,.66,title,27,navy,True)
 return s
def blocks(title,items,note=None):
 s=slide(title)
 for i,(h,b) in enumerate(items):
  y=1.83+i*1.15
  rect(s,.72,y,.08,.91,blue);text(s,.94,y,11.45,.38,h,19,navy,True);text(s,.94,y+.43,11.3,.67,b,17,gray)
 if note:s.notes_slide.notes_text_frame.text=note
 return s
def table(title, rows, widths, rowh=.77):
 s=slide(title); y=1.8
 for ri,row in enumerate(rows):
  x=.65
  for ci,cell in enumerate(row):
   rect(s,x,y+ri*rowh,widths[ci]-.03,rowh-.03,navy if ri==0 else (pale if ri%2 else 'F8FAFD'))
   text(s,x+.09,y+ri*rowh+.1,widths[ci]-.18,rowh-.09,cell,15,white if ri==0 else black,ri==0)
   x+=widths[ci]
 return s
s=slide(None)
text(s,.8,1.18,11.75,1.15,'TENDENCIAS EN ARQUITECTURA DE SOFTWARE APLICADAS A YALAZA\u2019S APP',28,black,True,PP_ALIGN.CENTER,'Times New Roman')
text(s,1.2,2.55,10.9,.32,'AUTORES:',19,black,True,PP_ALIGN.CENTER,'Times New Roman')
text(s,1.2,2.94,10.9,1.5,'AROTINCO CHUMPITAZ JESUS\nCUSIHUAMAN ROJAS SANDRO\nMAR\u00cdN SANCHEZ SHANTAL\nRAMOS HUAPAYA ALEX\nRAMOS ZAVALA ROBERT',17,black,False,PP_ALIGN.CENTER,'Times New Roman')
text(s,1.2,4.6,10.9,.3,'DOCENTE:',19,black,True,PP_ALIGN.CENTER,'Times New Roman')
text(s,1.2,4.98,10.9,.35,'LUIS ENRIQUE RAMIREZ PACHECO',17,black,False,PP_ALIGN.CENTER,'Times New Roman')
text(s,1.2,5.55,10.9,.3,'CURSO:',19,black,True,PP_ALIGN.CENTER,'Times New Roman')
text(s,1.2,5.93,10.9,.35,'ARQUITECTURA DE SOFTWARE - VI - T - B2',17,black,False,PP_ALIGN.CENTER,'Times New Roman')
blocks('Introducci\u00f3n al proyecto Yalaza\u2019s App',[
('Prop\u00f3sito','Apoyar la atenci\u00f3n y gesti\u00f3n del restaurante mediante una aplicaci\u00f3n m\u00f3vil y un panel administrativo.'),
('Usuarios principales','Clientes, meseros, cocineros, repartidores y administradores participan en distintas etapas de la atenci\u00f3n.'),
('Operaciones','El sistema comprende cat\u00e1logo, pedidos, mesas, cocina, reparto, inventario y seguimiento de ventas.'),
('Base tecnol\u00f3gica','Android con Kotlin, Firebase Authentication y Firestore, adem\u00e1s de un panel web administrativo.')])
blocks('Flujo general de atenci\u00f3n y gesti\u00f3n',[
('1. Inicio del pedido','El cliente consulta el cat\u00e1logo o el mesero registra una comanda para la mesa.'),
('2. Preparaci\u00f3n','Cocina visualiza las comandas y actualiza el estado durante la preparaci\u00f3n.'),
('3. Entrega','El pedido se atiende en mesa, se recoge o se entrega a domicilio seg\u00fan la modalidad.'),
('4. Gesti\u00f3n administrativa','El administrador consulta ventas y gestiona productos, insumos, mesas y usuarios.')],
'La aplicaci\u00f3n integra varios procesos del restaurante. Las funciones se describen a partir del c\u00f3digo y la documentaci\u00f3n del proyecto; su funcionamiento en producci\u00f3n depende de configuraci\u00f3n y pruebas.')
blocks('Base actual y oportunidad de evoluci\u00f3n',[
('Sincronizaci\u00f3n y acceso','Firebase Authentication identifica usuarios y Firestore permite compartir informaci\u00f3n entre pantallas.'),
('Componentes del proyecto','Existen m\u00f3dulos Android para cocina, mesas, reparto y administraci\u00f3n, as\u00ed como un panel web.'),
('Automatizaci\u00f3n existente','El repositorio contiene c\u00f3digo de funciones y una API de pedidos; su despliegue y uso efectivo deben comprobarse.'),
('Necesidad de crecimiento','Coordinar m\u00e1s procesos y aprovechar los datos exige definir responsabilidades, seguridad y tratamiento de fallos.')])
table('Cuadro de decisi\u00f3n: tendencias 1 a 5',[
['Tendencia de la semana 13','Relaci\u00f3n con el proyecto','Decisi\u00f3n'],
['1. Arquitecturas impulsadas por IA','An\u00e1lisis de demanda y recomendaciones','Elegida'],
['2. Arquitectura basada en eventos','Coordinar cambios entre las \u00e1reas','Elegida'],
['3. Microservicios / arquitectura componible','Separar capacidades de negocio','Evaluar al crecer'],
['4. Limpia / hexagonal / DDD','Organizar reglas y facilitar mantenimiento','Complementaria'],
['5. Serverless / FaaS','Automatizar l\u00f3gica en la nube','Elegida']],[5.0,5.0,2.05],.76)
table('Cuadro de decisi\u00f3n: tendencias 6 a 10',[
['Tendencia de la semana 13','Relaci\u00f3n con el proyecto','Decisi\u00f3n'],
['6. Edge computing','Procesamiento cercano al dispositivo','Menor prioridad'],
['7. Zero Trust','Control de identidad y privilegios','Transversal'],
['8. Multi-cloud / cloud-native','Portabilidad y servicios en la nube','Evaluar costos'],
['9. Data mesh','Gesti\u00f3n de datos por dominios','Menor prioridad'],
['10. Low-code / no-code','Prototipos y automatizaciones','Complementaria']],[5.0,5.0,2.05],.76)
blocks('\u00bfPor qu\u00e9 se eligieron estas tres tendencias?',[
('Eventos: coordinaci\u00f3n','Permite estudiar c\u00f3mo comunicar cambios entre cocina, reparto, notificaciones y administraci\u00f3n.'),
('Serverless: automatizaci\u00f3n','Se relaciona con Firebase y con tareas que se ejecutan cuando ocurre una acci\u00f3n concreta.'),
('IA: decisiones futuras','Ofrece posibilidades de an\u00e1lisis cuando el restaurante re\u00fana informaci\u00f3n real suficiente.'),
('Criterio de selecci\u00f3n','La elecci\u00f3n es cualitativa y busca cubrir necesidades diferentes. La seguridad sigue siendo transversal.')])
table('Comparaci\u00f3n de las tendencias seleccionadas',[
['Criterio','Eventos (EDA)','Serverless / FaaS','IA'],
['Pregunta principal','\u00bfC\u00f3mo comunicar cambios?','\u00bfC\u00f3mo ejecutar tareas?','\u00bfC\u00f3mo aprovechar datos?'],
['Ejemplo','Pedido listo','Enviar notificaci\u00f3n','Estimar demanda'],
['Aporte','Desacoplar procesos','Reducir gesti\u00f3n de servidores','Apoyar decisiones'],
['Condici\u00f3n','Control de fallos y duplicados','Configurar y vigilar costos','Datos y evaluaci\u00f3n'],
['Etapa','Al integrar procesos','Seg\u00fan necesidad concreta','Con datos suficientes']],[2.4,3.2,3.2,3.2],.76)
blocks('Arquitectura basada en eventos: concepto',[
('\u00bfQu\u00e9 es un evento?','Es un hecho relevante que ya ocurri\u00f3, por ejemplo: PedidoCreado o PedidoListo.'),
('Productor','El componente que identifica la acci\u00f3n publica informaci\u00f3n sobre el cambio.'),
('Consumidores','Los componentes interesados reciben el evento y realizan sus propias acciones.'),
('Comunicaci\u00f3n desacoplada','Los componentes no necesitan invocarse directamente para cada acci\u00f3n, aunque deben acordar el formato del evento.')])
blocks('EDA aplicada a Yalaza\u2019s: ejemplo futuro',[
('Pedido listo','Cocina cambia el estado y se registra el evento PedidoListo.'),
('Atenci\u00f3n en mesa','El mesero recibe un aviso para servir la comanda correspondiente.'),
('Entrega a domicilio','El m\u00f3dulo de reparto consulta o recibe el aviso para organizar la entrega.'),
('Seguimiento y administraci\u00f3n','El cliente visualiza el progreso y la administraci\u00f3n puede analizar tiempos de atenci\u00f3n.')],
'Estos pasos describen una propuesta conceptual. Una actualizaci\u00f3n de Firestore y una notificaci\u00f3n no equivalen necesariamente a un bus de eventos completo.')
blocks('EDA: beneficios y requisitos',[
('Beneficios esperados','Permite integrar nuevos consumidores y reducir dependencias directas entre m\u00f3dulos.'),
('Tratamiento de fallos','Se necesitan reintentos, monitoreo y mecanismos para evitar ejecutar dos veces la misma acci\u00f3n.'),
('Trazabilidad','Un historial de eventos requiere almacenamiento y pol\u00edticas expl\u00edcitas: no aparece autom\u00e1ticamente.'),
('Decisi\u00f3n de dise\u00f1o','Conviene introducirlo cuando la coordinaci\u00f3n entre procesos justifique su complejidad.')])
blocks('Serverless y FaaS: concepto',[
('\u00bfQu\u00e9 significa serverless?','El proveedor administra la infraestructura necesaria para ejecutar el servicio.'),
('\u00bfQu\u00e9 es FaaS?','Una funci\u00f3n ejecuta una tarea espec\u00edfica cuando recibe una solicitud o un evento.'),
('Escalado y costos','La capacidad puede ajustarse a la demanda. El costo depende del consumo, las cuotas y otros servicios.'),
('Responsabilidad del equipo','El equipo conserva el control de la l\u00f3gica, permisos, pruebas, seguridad y monitoreo.')])
blocks('Serverless en Yalaza\u2019s: ejemplos futuros',[
('Notificaciones','Una funci\u00f3n podr\u00eda avisar al cliente cuando el pedido cambie de estado.'),
('Im\u00e1genes del cat\u00e1logo','Podr\u00eda procesar im\u00e1genes cuando se actualicen productos, seg\u00fan el servicio de almacenamiento utilizado.'),
('Validaciones comerciales','Una funci\u00f3n o API confiable podr\u00eda verificar reglas de negocio antes de confirmar una operaci\u00f3n.'),
('Tarifa de entrega','La l\u00f3gica de tarifa ya existe en el proyecto; una evoluci\u00f3n ser\u00eda ejecutarla y validarla en el servidor.')])
blocks('IA en la arquitectura: concepto',[
('Datos del negocio','Los pedidos, productos, horarios y tiempos de atenci\u00f3n pueden aportar informaci\u00f3n para el an\u00e1lisis.'),
('Entrenamiento','Un modelo aprende patrones a partir de datos hist\u00f3ricos seleccionados y preparados.'),
('Predicci\u00f3n','El sistema usa el modelo para estimar un resultado o proponer una recomendaci\u00f3n.'),
('Evaluaci\u00f3n continua','Se comprueba la calidad de las predicciones y se actualiza el modelo cuando sea necesario.')])
blocks('IA aplicada a Yalaza\u2019s: ejemplos futuros',[
('Demanda por horario','Estimar qu\u00e9 productos podr\u00edan tener mayor salida para apoyar la planificaci\u00f3n de cocina e insumos.'),
('Recomendaciones','Sugerir combos o productos relacionados a partir de patrones de compra, si existen datos suficientes.'),
('Tiempo de entrega','Estimar tiempos considerando informaci\u00f3n hist\u00f3rica y condiciones disponibles.'),
('Prioridad de preparaci\u00f3n','Apoyar la organizaci\u00f3n de la cola de cocina con reglas claras y supervisi\u00f3n humana.')])
blocks('Condiciones para incorporar IA',[
('Datos reales y suficientes','Se necesita reunir registros representativos antes de entrenar y evaluar modelos.'),
('Calidad y privacidad','Es necesario corregir inconsistencias y limitar el uso de informaci\u00f3n personal.'),
('Pruebas de utilidad','Se comparan las predicciones con resultados reales y con una alternativa simple.'),
('Supervisi\u00f3n','Las sugerencias apoyan al personal; las decisiones relevantes requieren control y revisi\u00f3n.')])
table('Beneficios posibles por \u00e1rea del restaurante',[
['\u00c1rea','Aplicaci\u00f3n futura','Beneficio esperado'],
['Cocina','Eventos y estimaci\u00f3n de demanda','Mejor coordinaci\u00f3n y planificaci\u00f3n'],
['Meseros','Avisos cuando la comanda est\u00e9 lista','Atenci\u00f3n m\u00e1s oportuna'],
['Reparto','Eventos y estimaci\u00f3n de tiempos','Mejor seguimiento de entregas'],
['Administraci\u00f3n','Automatizaci\u00f3n y an\u00e1lisis de datos','Apoyo a la gesti\u00f3n de recursos'],
['Cliente','Seguimiento y recomendaciones','Informaci\u00f3n oportuna y personalizaci\u00f3n']],[2.45,4.9,4.7],.76)
blocks('Ruta propuesta de evoluci\u00f3n',[
('1. Consolidar la base','Validar procesos existentes, permisos, consistencia de datos y pruebas por rol.'),
('2. Automatizar tareas','Evaluar funciones o servicios para validaciones y notificaciones que aporten valor.'),
('3. Integrar eventos','Dise\u00f1ar eventos, reintentos y monitoreo cuando aumente la coordinaci\u00f3n entre m\u00f3dulos.'),
('4. Evaluar IA','Reunir datos reales, definir una necesidad concreta y comprobar si el modelo aporta una mejora.')])
blocks('Conclusi\u00f3n general',[
('Alcance del proyecto','Yalaza\u2019s App integra actividades de atenci\u00f3n, cocina, reparto y administraci\u00f3n del restaurante.'),
('Tres enfoques complementarios','Eventos coordinan cambios, serverless ejecuta tareas e IA permite analizar datos para apoyar decisiones.'),
('Adopci\u00f3n progresiva','Cada tendencia debe aplicarse cuando sus beneficios justifiquen sus requisitos t\u00e9cnicos y operativos.'),
('Objetivo final','Mejorar la coordinaci\u00f3n del servicio y apoyar decisiones sin perder control de seguridad y calidad.')])
blocks('Fuentes y alcance',[
('Material de clase','S13 AS tendencias en la Arquitectura - alumnos.pptx. Arquitectura de Software, Semana 13.'),
('Documento base','Tendencias Arquitect\u00f3nicas Aplicadas a Yalazas App (3).pdf.'),
('Proyecto','Repositorio AplicacionYalazas: m\u00f3dulos Android, panel web y documentaci\u00f3n t\u00e9cnica.'),
('Alcance de la propuesta','Los beneficios son esperados y las aplicaciones futuras requieren dise\u00f1o, pruebas y validaci\u00f3n.')])
r.save('Yalazas_Tendencias_Exposicion_Ampliada.pptx')

