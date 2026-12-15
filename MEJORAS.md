# Lista de mejoras de JAT Control Suite

Lista interna. **Leerla antes de tocar cualquier programa de este repositorio** y comprobar,
antes de subir, que la versión nueva sigue cumpliendo cada punto. Cada mejora nueva que pida
Jorge se agrega aquí el mismo día.

## REGLA FIJA DE JORGE (no se rompe nunca)

1. **Toda mejora que se haga en JAT Control Suite se hace también en la versión de venta**
   (`JAT_Control_Suite_Venta.html`), el mismo día, adaptada a ella y sin datos de Tecnodigi.
2. **Ninguna mejora puede dañar lo que ya funciona.** Antes de subir se prueba que lo anterior
   sigue igual en la versión personal y en la de venta. *Lo que funciona no se cambia*, y las
   versiones nuevas conservan los arreglos ya hechos.
3. **Todo tiene que tener respaldo.** Lo que guarda un programa debe quedar también en un archivo
   que sobreviva si se desinstala la app o se borran los datos del navegador (egresos, avance,
   ubicaciones, kardex, categorías). Vale para JAT y para todos los proyectos futuros.

Esta regla también está en la "Bitácora JAT Control Suite".

## Antes de subir cualquier cambio (lección del 24 nov 2026)

- [ ] Todo cambio que toque la pantalla se prueba con captura en **celular (412 px)** y en **PC**, y se compara
      con la versión anterior. Nada se agrega a la cabecera del verificador del celular: es angosta.

## En todas las pantallas con escáner (Revisar, Sacar, Revisión de Mercadería, Venta; en PC lo que aplique, ver "Versión de PC")

- [ ] **Gatillo disparador**: botón rojo ESCANEAR; la cámara lee solo mientras se aprieta,
      un producto por apretón; toque corto = 2,5 s. **Solo gatillo** (16 nov 2026, Revisar y Sacar en
      Personal, Revisar en Venta): se quitó la lectura continua y el botón para cambiarla.
- [ ] **Bip de escáner y láser apagado al leer** (16 nov 2026, Revisar y Sacar en Personal, Revisar y Salida/LEER en
      Venta, Revisión de Mercadería): como una pistola lectora real, cuando el gatillo lee el código correcto suena al
      instante un bip corto y fuerte (`jatBipEscaner`, 2700 Hz, 0,1 s) y el láser se apaga; se suelta y se vuelve a
      apretar para el siguiente. El audio se despierta al apretar el gatillo (`jatBipDespertar`).
- [ ] **Gatillo arriba, junto a la cámara** (12 nov 2026, Revisar en Personal y Venta, solo celular):
      va a la derecha de la imagen de la cámara, el recuadro se corre a la izquierda para no quedar
      debajo. En tablet/PC (vista dividida) queda como antes. Bloque `jat-revisar-gatillo` al final.
- [ ] **Conteo como en la PC** (12 nov 2026, Revisar en Personal y Venta): cada escaneo dice y muestra
      "1 de 3", "2 de 3", "3 de 3. Producto completo". Si se pasa: **"Producto excedido"** (escanear un
      producto ya completo, +5/+10 o una cantidad escrita mayor a lo que falta; se guarda solo lo que
      faltaba). La ventana para escribir la cantidad sale sola **solo si el producto trae más de 10**
      (`HIGH_QTY_THRESHOLD = 11`); con 10 o menos se escanea 1 por 1. Botón **"🔢 Escribir cantidad"**
      debajo para escribirla a mano en cualquier producto.
- [ ] **El campo para escribir no se traba** (12 nov 2026): si el cursor ya estaba ahí sin teclado, al
      tocarlo se suelta y el toque lo toma con teclado; el programa no le roba el cursor mientras lo tocas;
      la cámara se esconde recién al levantar el dedo; un parpadeo del teclado no cierra el campo.
- [ ] **Cámara fija arriba y la lista se desliza debajo.** La cámara nunca se va con el scroll
      ni ocupa más de la mitad de la pantalla.
- [ ] **Filtros Pendientes / Revisados (o Sacados) / Todos**, en su propia fila y con contador.
- [ ] **Lee todos los códigos alrededor y escoge el correcto** (16 nov 2026, Revisar y Sacar en Personal,
      Revisar y Salida por ubicación en Venta): con el gatillo (o LEER) apretado la cámara lee la imagen completa, ordena los códigos del
      centro hacia afuera y marca el que coincide completo con el egreso (si hay varios, primero uno
      pendiente). Si lo que ve no está en el egreso sigue buscando; "Producto no encontrado" sale recién al
      soltar el gatillo (o a los 2,5 s del toque corto). Al **registrar ubicaciones** (Sacar y Venta) se
      sigue tomando solo el código del recuadro, porque ahí no hay egreso para comparar.
      **19 nov 2026:** también en Revisión de Mercadería (piloto): ahí, si al soltar lo visto es un producto del
      kardex que no va en el egreso, se anota como sobrante igual que antes; si no, solo avisa.
- [ ] **"Producto no encontrado. Verifique."** (19 nov 2026, Personal, Venta, Sacar y Revisión de Mercadería):
      si al soltar el gatillo no vio ningún código del egreso, lo dice en voz, lo muestra y vibra 3 veces.
      Cuando encuentra el correcto: bip, vibración, dice "1 de 2" y el láser se apaga (se suelta y se vuelve a apretar).
- [ ] **LEER se mantiene apretado** (19 nov 2026, Salida por ubicación y registrar ubicaciones en Venta): igual que el
      gatillo; toque corto sigue leyendo 2 s como antes.
- [ ] **Categorías en Revisar y el producto en negrita grande** (20 nov 2026, Jorge ve poco): en Personal, la lista
      de debajo de la cámara (Pendientes / Revisados / Todos) ahora tiene una fila de botones por categoría con
      pendientes/total y la lista agrupada con su título ("Cables — 1 pendiente de 2"); tocar otra vez la categoría
      vuelve a Todas. "Ver tabla" (Personal, Venta y PC) también va agrupada y con botones por categoría (PC no tenía).
      El **nombre del producto va en negrita y más grande** en todos los programas (Personal, Venta, PC, Sacar,
      Revisión de Mercadería). En "Ver tabla" del celular cada fila es una tarjeta con el producto arriba, a lo ancho,
      y el texto ya no sale casi blanco sobre fondo blanco en pantalla oscura. Bloque `jat-categorias-negrita`.
      Historia: las categorías no se borraron; desde el 9 nov la lista de debajo de la cámara pasó a ser la pantalla
      principal y quedó sin categorías (solo estaban en "Ver tabla").
- [ ] **Nombre del egreso completo y en negrita** (20 nov 2026, Jorge ve poco): en la lista de Inicio (Personal), en el
      botón Continuar, en la barra de Revisar (Personal y Venta), en Mis egresos (Venta) y en la lista de Revisión de
      Mercadería el nombre ya no se corta con "…": baja a otra línea, en negrita y más grande. Si un nombre largo
      se corta en algún lado, es un error: corregirlo igual.
- [ ] **Ventanas blancas nítidas** (20 nov 2026, Jorge ve poco): en Buscar egresos (y las demás ventanas blancas:
      Guardar como, etc.) el texto salía casi blanco sobre fondo blanco, gris y cortado. Ahora texto azul oscuro casi
      negro, nombre del egreso completo en negrita, borde grueso en el buscador y los porcentajes en colores fuertes
      (verde, naranja oscuro, azul). Regla: en este programa nada en gris claro; todo con contraste alto y en colores.
      Aplica a Personal, Venta y PC.
- [ ] **Teclado solo al tocar un campo**: ningún botón, tarjeta ni lectura abre el teclado.
- [ ] **Botón ＋ con las acciones de cada ventana**, en vez de barras de botones.
- [ ] **El ＋ y el gatillo no tapan ningún botón**: se esconden cuando hay otra ventana encima.
- [ ] **Ningún menú se corta**: los desplegables salen completos aunque el panel sea chico.
- [ ] **Buscar escribiendo**: al escribir con el teclado sale la lista de coincidencias para
      elegir con el dedo; mientras tanto se esconde la cámara para que el teclado no tape los
      resultados, y no se selecciona ni se guarda nada hasta elegir.
- [ ] **Que no se trabe**: la cámara no lee códigos ni texto mientras se escribe; nada de
      animaciones que repinten la cámara (el marco verde anima solo la opacidad).
- [ ] **Dictado por voz (🎤) en los buscadores**: Revisar (botón al lado del campo; un código dictado se
      busca como siempre, palabras muestran la lista para elegir con el dedo), Inicio, Kardex y Sacar
      (micrófono dentro del campo). En Venta: Revisión, Kardex, Bodega y demás buscadores; el verificador
      de Venta ya tenía 🎤, 🔢 y ⌨️. Dictar no abre el teclado. Necesita internet (Chrome).
- [ ] **El teclado no tapa la pantalla**: al tocar un campo, con el teclado abierto se esconden las
      pestañas, el ＋ y el gatillo, y el campo sube al tercio de arriba de lo visible (también dentro de
      Sacar). Al cerrar el teclado todo vuelve como estaba.
- [ ] Lectura de texto (OCR) para productos sin código de barras.
- [ ] Voz, sonido y vibración distintos por caso (correcto, repetido, no encontrado, completo).
- [ ] Aviso de producto repetido y de "ya está completo".
- [ ] **Fecha y hora de escaneo** (12 nov 2026): cada producto contado o sacado muestra
      🕒 dd/mm/aaaa HH:MM, en todos los programas (Revisar, Sacar, Revisión de Mercadería, Venta
      incluida su Salida por ubicación, y PC). También sale en los reportes: columna "Fecha y hora"
      en el PDF (con pie "Generado: … · Página x de y"), en el CSV/Excel y en la hoja de imprimir.
      En Revisión de Mercadería se guarda en cada producto (`t`) y va en el Excel.

## Egresos

- [ ] Se pueden elegir PDF desde OneDrive y Descargas sin que salgan en gris.
- [ ] El egreso se recibe también compartiendo el PDF desde WhatsApp. **24 nov 2026: ya funciona en la APK y en
      Personal y Venta instaladas como página**: WhatsApp › mantener presionado el PDF › Compartir › JAT Control
      Suite (APK) / JAT Personal / JAT Suite. También sale en "Abrir con". En Personal acepta además el respaldo
      `.hat`/`.json` y CSV (bloque `<script id="jat-compartido">`, `android/.../Compartidos.kt`, `sw.js`).
- [ ] Todo se guarda solo; no hay botón obligatorio de guardar.
- [ ] **PDF revisado al terminar** (12 nov 2026): cuando el egreso llega a 100 % verificado se genera solo
      "REVISADO_<egreso>_<fecha>_<hora>.pdf" (título "EGRESO REVISADO - 100% VERIFICADO" y hora de término).
      Se guarda en la carpeta de trabajo › Imprimir si está conectada (PC); si no, baja a Descargas. Además queda
      una copia en la lista **🖨️ Para imprimir** (menú y aviso de completado) con Imprimir, Compartir y "Ya impreso".
      Solo se genera cuando el egreso PASA a completo mientras se revisa, no al abrir uno ya completo.
      En Personal, Venta y PC. Revisión de Mercadería (piloto) no se toca.
- [ ] **Hoja A3 del egreso, formato A** (25 nov 2026, reemplaza al de "una sola hoja" del 20 nov): el botón
      "Imprimir" y el PDF (el revisado y el de "Exportar PDF") salen en A3 vertical (297 x 420 mm), todo en negro y
      **sin pie de página**. Cabecera de UNA línea: egreso · origen → destino · fecha, y a la derecha el recuadro
      "xx % REVISADO" (o "REVISADO 100 % · fecha hora" en el PDF revisado). Columnas: # · Código · Producto (negrita) ·
      Cant. · Verificado · Fecha · Hora (PENDIENTE subrayado, "—" si no tiene hora). Series/observación debajo del
      producto. **Hoja 1 con letra normal (14 px / 10,5 pt), unos 65 productos.** Lo que sobra va a la hoja 2 y la
      letra se achica solo lo necesario para que entre todo ahí, **mínimo 12 px / 9 pt** (no bajar: Jorge no ve bien);
      si ni así entra, se agregan hojas con 12 px. Desde la hoja 2 arriba dice "egreso — hoja X de N" y se repite la
      cabecera de la tabla. Funciones `jatDatosHojaEgreso`, `imprimirReporte`, `descargarReportePDF`, iguales en
      Personal, Venta y PC.
- [ ] En la versión personal, el egreso abierto en Inicio aparece en Sacar, y el elegido en
      Sacar pasa a Revisar (es el mismo documento).
- [ ] **Escáner USB / Bluetooth tipo pistola (NETUM y similares)** (20 nov 2026): escribe como un teclado, así que
      ya contaba con el cuadro de código tocado; ahora, si el cuadro pierde el foco (tocaste otra cosa), el primer
      dígito que llega lo vuelve a enfocar y ningún código se pierde. No actúa si escribes en otro campo ni si hay
      otra ventana abierta; no abre el teclado en pantalla (vuelve a salir normal al tocar el cuadro con el dedo).
      En Personal, Venta, Revisión de Mercadería y Sacar (ventana de registrar ubicación). PC ya lo traía.

- [ ] **Nunca "almacenamiento lleno"** (16 nov 2026, Personal y Venta): los egresos se guardan siempre en el
      almacén grande del teléfono (IndexedDB `jat_egresos` / `jatv_egresos`, clave `egresos`) y, si cabe, también en
      localStorage como copia. Si no cabe, se quita la copia vieja de localStorage para no abrir una versión atrasada.
      Al abrir se usa la versión más nueva de los dos. Las copias por egreso `hat_backup_*` viven en el almacén grande
      (se mueven solas al abrir). Sacar (`JAT_Salida_Mercaderia.html`) también lee los egresos del almacén grande.
      Ningún `localStorage.setItem` suelto puede romper el guardado (todos con try).

- [ ] **Bienvenida "Dónde se guardan tus datos"** (16 nov 2026, Personal, Venta y Revisión de Mercadería): la
      primera vez (en Venta después de iniciar sesión; en Revisión después de escribir el nombre) explica que todo se
      guarda en el teléfono y que el respaldo baja solo a **Descargas** con el nombre `<archivo>_auto_FECHA_HORA`
      (en la PC, si hay carpeta de trabajo conectada, va a su subcarpeta **Backups**), cuándo se guarda y cómo
      recuperarlo. Botones: "Guardar una copia ahora en OneDrive, Drive o WhatsApp", en PC "Elegir otra carpeta",
      "Entendido". Se vuelve a abrir con "¿Dónde?" junto a "Respaldar ahora", tocando "Último respaldo…" o, en
      Personal, Menú › "Dónde se guardan mis datos". Clave `<clave>_bienvenida`.
- [ ] **"Último respaldo: hoy 21:10 · en Descargas"**: dice dónde quedó y se pone en **rojo** si no hay respaldo o
      tiene más de 24 h.
- [ ] **Revisión de Mercadería ya tiene respaldo** (regla 3): `JAT_Revision_respaldo_auto_….json` al empezar una
      revisión, al cerrarla y una vez al día con cambios; ＋ › "Respaldar ahora" y "Recuperar respaldo" (no pisa lo
      que ya está, solo agrega las revisiones que falten).
- [ ] Sin egresos no se baja respaldo por "cambios del día".

## Importar egreso desde OneView (24 nov 2026, `oneview/`)

- [ ] **Lector único** `oneview/jat-oneview.js`: lee la pantalla del egreso de OneView (Información general + Detalle):
      número EGR, No. comprobante, fecha, bodega origen y destino, punto de emisión, y cada producto (código, producto,
      unidad, bodega, cantidad). Compara con "No. artículos" y avisa en rojo si no cuadra. No toca usuario ni contraseña.
- [ ] **App de Android**: Inicio › "Importar desde OneView" (y Menú) abre OneView dentro de la app (`OneViewActivity`);
      la sesión queda guardada como en Chrome y vuelve a la última página. Botón dorado **IMPORTAR ESTE EGRESO A JAT**
      → confirma (número, bodegas, productos, artículos) → entra a JAT. Solo `lavictoria.ec` puede usar http (`xml/red.xml`).
- [ ] **Chrome (celular o PC)**: favorito "JAT" (guía en `oneview/index.html`, con versión corta y completa). En el egreso
      abre una ventana con: "Abrir en la app JAT" (enlace `jatcs://oneview`), "Abrir en JAT (página web)" (`#oneview=`)
      y "Descargar archivo (respaldo)" (`.oneview.json`, se abre con "Abrir archivo de egreso" o compartiéndolo a la app).
- [ ] **Mismo camino que el PDF** (`procesarTablaPegada`): mismo nombre `EGR…_ORIGEN_A_DESTINO`, guardado y respaldo
      automático; si el egreso ya existía se **conserva el avance** de la revisión.
- [ ] **Códigos con letras al final** (2025122409004GD, 2025031333397N): Personal y Venta ahora los leen igual que PC
      (antes esos productos se perdían al leer el PDF o la tabla pegada).
- [ ] Regla 1: Venta recibe `#oneview=`, el archivo `.oneview.json` y el menú "Importar desde OneView" (guía con `?d=venta`).

## Kardex y ubicaciones

- [ ] **Kardex por categorías grandes** (las mismas de Sacar): fila de chips "Todas" + una por categoría
      con su cantidad, y la lista agrupada con su título (Cables, Guitarras y bajos…). Se respeta la
      categoría elegida a mano en Sacar (`jat_familias` / `jatv_familias`) y se recuerda el chip elegido
      (`jat_kardex_fam`). La tabla de categorías está copiada en `window.JATFamilias` (Personal y Venta):
      si se cambia `FAMILIAS`/`FAM_FIJA` en `JAT_Salida_Mercaderia.html`, copiarla igual ahí.
- [ ] Venta: Kardex con los mismos chips y grupos (usa la categoría del kardex del cliente).

- [ ] El kardex se carga desde el Excel de inventario tal como viene (encabezados en la fila 4).
- [ ] Lista agrupada por categoría del kardex o por ubicación.
- [ ] **Sacar: categorías grandes de bodega** (Cables, Guitarras y bajos, Cuerdas, Parlantes y
      amplificadores, Micrófonos, Redes y WiFi, Laptops…): cada categoría fina del kardex se junta en
      su familia (tabla `FAMILIAS` + correcciones `FAM_FIJA`); si no hay categoría, se adivina por el
      nombre. "Por categoría" es la vista por defecto y se recuerda (`jat_sacar_agrupar`).
- [ ] **Sacar: fila de chips por categoría** con pendientes/total para ver solo esa categoría.
- [ ] **Sacar: cambiar la categoría de un producto** en su ficha (o crear una nueva); se recuerda
      por código (`jat_familias`) y viaja en el archivo de ubicaciones.
- [ ] Las ubicaciones guardadas no se borran al reemplazar el kardex.
- [ ] Las ubicaciones se guardan en un archivo para subir a OneDrive.
- [ ] **Actualizar el kardex de los programas** (`kardex_categorias.json` y `kardex_nombres.json`) cuando Jorge
      mande el Excel nuevo (hoja "Inventario Ricaurte", encabezados en la fila 4). Mismo formato `{c:[categorías], m:{código:índice}}`
      y `{código:nombre}`; se conserva el orden de las categorías anteriores y las nuevas van al final.
      Reglas: categoría = `producto_articulo`; grupo LAPTOP → "LAPTOP"; artículo COCINA → "grupo · COCINA";
      MacBook archivada en el artículo "M5" del kardex → "LAPTOP". Antes de subir, comprobar que los códigos que ya
      estaban conservan su categoría (salvo esa corrección) y que todos los nuevos están en los dos archivos.

## Diseño

- [ ] Pantalla de Inicio simple: buscar egresos, cargar egreso, ingresar mercadería.
- [ ] Pestañas abajo. Versión personal: Inicio, Sacar, Revisar, Kardex, Menú.
- [ ] Botones grandes para dedo; nada de atajos de teclado de Windows en el celular.
- [ ] Icono distinto por programa: Personal azul y dorado, Venta rojo, Revisión verde, PC violeta (20 nov 2026:
      icono y manifiesto propios para guardar el acceso directo en el escritorio de la PC con su logo).
- [ ] El enlace corto de la página abre el programa (index.html), sin error.
- [ ] **Diseño industrial** (bloque `<style id="jat-industrial">` al final del archivo, todo bajo
      `body.d-ind`): cabecera oscura con marca y barra de estado (carpeta, egreso, guardado),
      panel KPI (progreso, verificadas, pendientes, escáner), chips Todos / Pendientes /
      Verificados, lista como tabla densa con código en monoespaciada y chip de estado,
      vista dividida cámara | lista desde 900 px de ancho.
- [ ] **Pantalla clara / oscura**: se cambia en la barra de estado, en Menú y en el "Más" de la
      cámara; se recuerda (`jat_tema`). Todo color nuevo va por variables para que sirva en ambos.
- [ ] En Menú se puede volver al diseño clásico (`jat_diseno`). El diseño nuevo no cambia IDs ni
      funciones: solo agrega estilos y elementos de lectura.
- [ ] **Diseño Marino (azul marino y dorado)** es el diseño por defecto (bloque `<style id="jat-marino">`,
      todo bajo `body.d-mar`, encima del industrial). Sin emojis en Inicio, Menú y hojas del ＋ (íconos de
      línea). Inicio: saludo, tarjeta "En curso" con anillo de avance, siguiente producto y su ubicación,
      botón "Continuar revisión" y "Sacar este egreso"; resumen Pendientes / Completos / Egresos; lista con
      anillos. ＋ dorado, gatillo rojo, retícula con esquinas doradas. Sacar (iframe) también en Marino.
      La primera vez abre en pantalla oscura. Menú → Diseño pasa por Marino → Industrial → Clásico.
- [ ] Venta: Diseño Marino con pantalla clara / oscura (`jatv_diseno`, `jatv_tema`), opciones en Más.

## Respaldo (regla fija 3)

- [ ] Módulo `JATRespaldo` en Personal y Venta. Baja solo un archivo a Descargas cuando entra un egreso
      nuevo, cuando un egreso queda completo y cuando hay cambios y el último respaldo tiene más de 4 h.
      Al abrir la app por primera vez con datos también respalda.
- [ ] Personal: archivo `JAT_Personal_respaldo_auto_FECHA.hat` con todos los egresos y además
      ubicaciones, pasillos, categorías y demás datos. Se recupera con Inicio → Abrir archivo de egreso;
      lo que ya está en el celular no se pisa.
- [ ] Venta: archivo `JAT_copia_auto_FECHA.json` con el mismo formato de Más → Restaurar una copia.
- [ ] Botón "Respaldar ahora" (permite mandar a OneDrive, Drive, WhatsApp o correo) y la línea
      "Último respaldo: …" en Inicio y Menú (Personal) y en Revisión y Más (Venta).
- [ ] Se pide a Chrome que no borre los datos de la app (`navigator.storage.persist`).
- [ ] El kardex no va en el respaldo: se recarga desde el Excel de inventario, que es su respaldo.

## App de Android (APK) de la versión personal (`android/`)

Se instala como cualquier app (`JATControlSuite.apk`, en Releases del repositorio) y trae adentro
`JAT_Control_Suite_Movil.html` + `JAT_Salida_Mercaderia.html`. Se compila sola en GitHub Actions
(`.github/workflows/android.yml`) cada vez que cambia una de esas páginas, los kardex, los íconos o `android/`.
Firmada con la misma llave `jat.keystore` de las otras apps JAT, así se actualiza encima sin perder datos.

- [ ] **Funciona sin internet**: pdf.js, jsPDF, SheetJS, ZXing, tesseract (OCR en español e inglés) y las
      letras Inter/JetBrains Mono van dentro de la app (`android/preparar.py` las copia al compilar).
- [ ] **Lector de códigos de barras de Google (ML Kit)** en lugar del lector de JavaScript: la página sigue
      usando `BarcodeDetector`; el adaptador (`android/web/jat-android.js`) manda la imagen a ML Kit.
- [ ] **Respaldo que sobrevive** (regla fija 3): los archivos `.hat` automáticos y todas las descargas (PDF, CSV,
      Excel) se guardan en **Descargas › JAT Control Suite** con MediaStore, que no se borra al desinstalar. Además
      la app permite la copia automática de Android (`allowBackup`). Para recuperar: Inicio › ＋ › Importar / abrir archivo.
- [ ] **Botón "Guardar y salir"** (27 nov 2026): en el verificador de Personal reemplaza a "Inicio" (dorado y grande).
      Escribe el egreso en la carpeta (APK: Descargas › JAT Control Suite → OneSync → OneDrive) y vuelve a Inicio;
      el egreso queda para "Continuar". Avisa si no pudo escribir en la carpeta. También en PC (junto a la ×); Venta ya lo tenía.
- [ ] **Egresos a la nube con OneSync** (27 nov 2026): la APK guarda sola cada egreso como archivo en
      **Descargas › JAT Control Suite** con subcarpetas Egresos (`.hat` y `.json`), Backups (`.bak`), Reportes (`.csv`) y
      Config (`HAT_EGRESOS_RESPALDO.json`, todos los egresos). Siempre el mismo archivo por egreso (se reemplaza, sin `.tmp`).
      Se guarda en "Guardar como", con cada cambio y al abrir la app. La app gratis OneSync sube esa carpeta a OneDrive
      (cuenta personal) › BODEGA RICAURTE › REVISION DIGITAL › **CELULAR** (no directo a REVISION DIGITAL, para no pisar
      los archivos de la PC, que usan los mismos nombres). "Guardar como" ya no dice "carpeta seleccionada" si no hay carpeta.
- [ ] **Imprimir en A3 vertical**: "Imprimir PDF revisado" abre la impresión de Android con el PDF (hoja A3);
      el reporte HTML de respaldo también sale en A3 vertical.
- [ ] **Compartir** (WhatsApp, Drive, OneDrive, correo) con la hoja de compartir de Android.
- [ ] **Voz y dictado nativos**: la voz del teléfono (TextToSpeech) reemplaza a la de Chrome y el dictado usa el
      reconocedor de Google del teléfono.
- [ ] **Escáner USB/Bluetooth (NETUM)** y gatillo siguen igual (son teclado; el WebView los recibe).
- [ ] **Cámara** pedida al abrir; pantalla siempre encendida; pantalla completa según la opción de la app; botón
      Atrás cierra ventanas y para salir hay que tocarlo dos veces.
- [ ] **Actualización dentro de la app**: avisa cuando hay versión nueva en Releases (Menú › Buscar actualización
      para revisar a mano). Los datos se conservan al actualizar.
- [ ] Regla 1 (Venta): la APK es solo de la versión personal; si se pide la de venta se arma igual con
      `JAT_Control_Suite_Venta.html`.

## Versión de PC (`JAT_Control_Suite_PC.html`, antes VERIFICADOR_DE_EGRESOS_VOZ_3_3)

Programa de escritorio (menú lateral, escáner de pistola USB, atajos de teclado). Las mejoras del
celular que sirven en PC están en dos bloques al final del archivo: `<style id="jat-verif-extras">`
(compartido con Venta) y `<style id="jat-pc-extras">`. No cambian IDs ni funciones: solo envuelven.

- [ ] **Filtros Pendientes / Revisados / Todos con contador** (en "Ver tabla").
- [ ] **Buscar escribiendo**: al escribir un nombre o parte del código sale la lista de coincidencias;
      con clic se elige, ENTER suma. Las flechas ← → siguen navegando y marcan la fila de la lista.
      Un código completo de pistola no abre lista.
- [ ] **Dictado por voz** 🎤 en el buscador del verificador (también con **F8**), en "Filtrar tabla" y
      en "Buscar egresos". Necesita internet (Chrome o Edge).
- [ ] **Pantalla clara / oscura**: botón en la barra de abajo y en Ajustes; se recuerda (`jat_pc_tema`).
      Las cartas y actas siguen en blanco para imprimir.
- [ ] **Egreso en curso**: en la barra lateral, anillo de avance, unidades, siguiente pendiente y botón
      "Continuar revisión". En Nuevo egreso, tarjeta "En curso" con el último egreso sin terminar.
- [ ] **Respaldo (regla 3)**: archivo `JAT_PC_respaldo_auto_FECHA.hat` con todos los egresos, cartas
      de constancia y actas UCACUE. Va a la carpeta de trabajo › Backups si está conectada; si no, a
      Descargas. Cuándo: egreso nuevo, egreso completo, cada 4 h con cambios, primera vez con datos.
      "Respaldar ahora" en Archivo, en Ajustes y en la barra de abajo ("Último respaldo: …", en rojo si
      tiene más de 24 h). Archivo → **Recuperar respaldo** trae todos los egresos que falten sin pisar
      los que ya están. `navigator.storage.persist`.
- [ ] **Guardado automático sin trabarse** (24 nov 2026): la carpeta de trabajo es **REVISION DIGITAL**
      (OneDrive › BODEGA RICAURTE) con Egresos, Backups, Reportes, Imprimir y Config. Al abrir el programa,
      si ya hay carpeta, el guardado se activa con el primer clic o tecla (Chrome/Edge solo dejan pedir el
      permiso tras un toque; antes se quedaba en "Reconectar carpeta" y no guardaba). Si nunca se eligió
      carpeta, el aviso para elegirla sale al abrir. Los `.tmp` se borran después de cada guardado.
      También en Venta y Personal (permiso con el primer toque y sin `.tmp`; sin el aviso al abrir).
- [ ] **Aplicación de escritorio para Windows** (24 nov 2026, carpeta `pc/`): instalador
      `JAT_Control_Suite_PC_Instalador.exe` en GitHub Releases (etiqueta `pc-v1.0.N`, nunca "latest",
      para no cruzarse con el APK). Es la misma `JAT_Control_Suite_PC.html` (cada cambio en ella arma un
      instalador nuevo) con las librerías dentro (sin internet) y `pc/adaptador.js`, que guarda directo en
      OneDrive › BODEGA RICAURTE › REVISION DIGITAL sin pedir permisos (la encuentra sola en cualquier PC;
      si no, la pregunta una vez). Acceso directo en el escritorio, Ctrl + / Ctrl − para agrandar la letra.
      Respaldo: los egresos quedan en la carpeta de OneDrive; desinstalar no borra los datos de la app.
- [ ] **Revisiones: reporte, línea de tiempo y buscar producto** (24 nov 2026, PC, Venta y Personal):
      menú "📋 Revisiones (reporte e imprimir)" (en Personal y Venta también en el botón ＋). Dice "el último
      producto que disparaste fue X, el 23/11 a las 11:30"; línea de tiempo con cada disparo, desmarcado y
      repetido; buscar un producto en todos los egresos (si se marcó y a qué hora). Lee los egresos del
      programa y los `.hat` de la carpeta Egresos. Imprime cualquier revisión aunque no esté al 100 %
      (reporte A4). "🖨️ Imprimir revisión": en PC, botón en la cabecera del verificador; en Personal y Venta,
      en el botón ＋ (24 nov 2026: en la cabecera del celular aplastaba el nombre del egreso; se quitó).
      En la carpeta, los reportes y PDF revisados se guardan por mes: `Imprimir/2026-11/…`.
- [ ] App de PC: "Abrir egreso guardado" ya no falla y los PDF revisados se ven para imprimir.
- [ ] **Abrir siempre la versión más nueva del egreso** (7 dic 2026, PC y Venta): el mismo egreso queda con
      el mismo nombre en REVISION DIGITAL › Egresos (PC) y en REVISIONES POR LOCAL › Egresos o CELULAR › Egresos
      (lo sube OneSync desde el celular). Al abrirlo desde la lista o con "Abrir egreso guardado", el programa
      busca en todas las carpetas `Egresos` de la carpeta de trabajo (no en Backups, Reportes, Imprimir ni Config)
      y abre la que tiene el **último avance real** (última marca, desmarcado o cierre; abrir no cuenta).
      Avisa "Se abrió la versión más nueva…" con cuántos van revisados, no duplica el egreso y deja la copia de
      la PC al día. Si la PC tiene un avance más nuevo, se queda con el de la PC. Sin carpeta, abre como antes.
- [ ] **Botón de actualización en la app de PC** (7 dic 2026, solo la app de Windows): Ajustes › "🔄 Buscar
      actualización" con la versión instalada. Busca en GitHub Releases la última `pc-v1.0.N` con el
      instalador, guarda el trabajo, la descarga con barra de avance y la instala sola (silenciosa) y el
      programa se vuelve a abrir. Al abrir el programa revisa sola y, si hay versión nueva, muestra un aviso
      abajo a la derecha (sin internet no molesta). Letra grande, negrita y colores fuertes.
- [ ] Ya tenía y se conserva: hora de marcado, aviso de repetido, voz por caso, conteo rápido
      (F4/F9/Insert, CÓDIGO*cantidad), deshacer, cierre seguro, guardado en carpeta OneDrive, OneView,
      cartas de constancia y actas UCACUE.
- No aplica en PC: gatillo, cámara, OCR, teclado del celular, botón ＋. Kardex, ubicaciones y
  categorías de bodega quedan en el celular (Sacar).

## Versiones

- [ ] La versión de venta no lleva datos de Tecnodigi, UCACUE, OneView ni cartas de constancia.
- [ ] Las cartas de constancia solo van en la versión personal.
- [ ] Revisión de Mercadería: kardex solo con código y producto, sin cantidades.

## Pendiente de pasar a la versión de venta

Mejoras de la versión personal que todavía no están en `JAT_Control_Suite_Venta.html`:

- [ ] Filtros Pendientes / **Sacados** / Todos en Salida (Venta solo tiene Pendientes y Todos).

Ya pasadas: categorías grandes de bodega en Salida (11 nov 2026). En el verificador de Venta
(11 nov 2026, junto con la versión de PC): Pendientes / Revisados / Todos con contador, hora de
marcado en cada producto contado y buscar escribiendo con lista para elegir con el dedo
(bloque `jat-verif-extras`, el mismo de PC).

## Series de productos al revisar (PENDIENTE, pedido de Jorge 12 dic 2026)
- [ ] **Sacar las series mientras se revisa el egreso.** Al disparar al producto se marca la línea como hoy; el otro
      código de la misma etiqueta que no es producto se guarda como **serie** de esa línea (con la pistola NETUM:
      producto y luego serie). Ejemplos: TP-Link (etiqueta con código, S/N y a veces MAC) y teclados Yamaha
      (serie = 4 letras + 5 números, ej. JYMO01234; en la caja: modelo, serie y UPC).
- [ ] Pide tantas series como cantidad tenga la línea ("3 de 5"); avisa si una serie se repite o es de otra caja.
- [ ] Si la serie no tiene código de barras, leerla con OCR (Tesseract, ya está en la app) y que Jorge la confirme.
- [ ] **Vincular con la base de series de Yamaha** que tiene Jorge: al escanear, buscar la serie y anotar en qué
      egreso salió, a qué local fue, fecha y hora. Avisar si la serie no está en la base, si ya salió en otro egreso
      o si es de otro modelo. Falta saber el formato de esa base (Excel, CSV o reporte de OneView).
- [ ] Las series salen en el reporte de revisión (pantalla, impresión y PDF).
- [ ] Respaldo (regla 3): cada registro de serie también en archivo en OneDrive › REVISION DIGITAL.
- [ ] Por definir: ¿serie solo para marcas elegidas (TP-Link, Yamaha) o para todos los productos?
- [ ] Probar antes con 2 o 3 cajas reales de TP-Link y Yamaha para ver cómo vienen las etiquetas.
- [ ] Regla 1: también en la versión de venta.

## OneView dentro de la APK: inicio de sesión (12 dic 2026)
Jorge ponía usuario y clave en la ventana OneView de la APK y no lo dejaba entrar; en Chrome sí entra (mismo sitio,
`oneview.lavictoria.ec:8080`).
- [ ] La ventana OneView **abre siempre en el Inicio** de OneView (antes reabría la última dirección, que trae datos de
      una sesión vencida, `cbck=wrReq…`), y se presenta **como Chrome** (sin la marca "wv" de las apps).
- [ ] Si una página no carga, **muestra el error** en grande (antes se quedaba en blanco).
- [ ] **Guarda usuario y clave** (pedido de Jorge): al entrar bien por primera vez pregunta "¿Guardar…?"; desde ahí los
      escribe y toca Ingresar solo. Si OneView no los acepta, avisa y pregunta de nuevo con los nuevos. Cifrados con el
      Android Keystore (`Clave.kt`), solo en el teléfono. **Excepción a la regla 3:** la clave NO va a OneDrive ni a
      respaldos (si se reinstala la app, se escribe una vez de nuevo). Se borran en **Más › Borrar usuario y clave**.
- [ ] **Ventana propia "Entrar a OneView"** (13 dic 2026): con la v1.0.28 OneView respondía "El usuario y/o la
      contraseña están incorrectos" (en Chrome sí entra). Al salir la pantalla de clave, la app pide usuario y clave en su
      propia ventana (letra grande, sin mayúsculas ni sugerencias del teclado, **Mostrar clave**, "Guardar en este
      teléfono" marcado), quita espacios, los escribe en OneView reemplazando lo que hubiera y toca **Iniciar sesión**.
      Si OneView no los acepta, vuelve a abrirse con el aviso en rojo. "Escribir en la página" deja hacerlo a mano.
- [ ] **Va directo a la lista de egresos** (`ListaEgresosTransferencia.do?sp=lpage98&orig=I559F6G`) al entrar, y
      botón **Egresos** arriba. "Inicio de OneView" quedó en **Más**.
- [ ] Prueba del lector de la pantalla de clave: `node android/pruebas/oneview_login.test.js` (con jsdom), 16 casos.

## OneView dentro de la APK: buscar egreso por número (13 dic 2026)
Pedido de Jorge: que buscar el egreso sea directo, como la ventana de la clave, sin tocar muchos botones.
- [ ] Ventana **"Buscar egreso"** (letra grande, teclado de números): se abre sola al llegar a la lista de egresos y con
      el botón dorado **🔍 Egreso** de arriba. Se busca con BUSCAR, con Enter del teclado o leyendo con la pistola NETUM.
- [ ] La app busca la fila con ese número en la lista (también dentro de marcos; vale escribir solo el final, p. ej.
      1234 para EGR-001-002-000001234; no confunde fechas, horas ni montos) y toca su enlace. Si no está a la vista,
      lo escribe en la casilla de búsqueda de OneView (no en las de fecha) y toca Buscar.
- [ ] **Nunca toca** Anular, Eliminar, Imprimir, Exportar ni Descargar. Si hay dos egresos con el mismo número,
      pregunta cuál. Si OneView pide la clave, espera a que entre.
- [ ] Al abrirse el egreso muestra sola la pregunta **"¿Importar este egreso a JAT?"** (aviso en rojo si el egreso
      abierto no es el número buscado). Recuerda el último número buscado. "Lista de egresos" quedó en **Más**.
- [ ] Prueba del buscador: `node android/pruebas/oneview_buscar.test.js` (con jsdom), 16 casos.
- [ ] Falta probar con la lista real de OneView (desde aquí no se puede entrar). Si no encuentra el egreso, pedir a
      Jorge captura de la lista de egresos.

## OneView dentro de la APK: 📦 Traer todos los LISTO (13 dic 2026)
Pedido de Jorge: descargar en paquete solo los egresos que dicen **LISTO** (los "PASA A INGRESO DE TRANSFERENCIA" ya
los revisan los locales). Lista real (capturas de Jorge): Secuencial, Fecha de comprobante, Bodega origen, Bodega
destino, Guía de remisión, Concepto, Evento y enlaces Editar · Eliminar · **Detalles** · Imprimir · Contabilizacion.
"Detalles" abre una ventanita solo para ver, con la tabla de productos y No. artículos.
- [ ] Botón **📦 TRAER TODOS LOS LISTO** (abajo, junto a IMPORTAR ESTE EGRESO). Recorre la lista (mínimo 2 páginas;
      sigue mientras la página traiga algún LISTO; máximo 6), abre **solo Detalles** de cada LISTO, lee sus
      productos, cierra la ventanita y pasa al siguiente. Nunca toca Editar, Eliminar, Imprimir ni Contabilizacion.
- [ ] Ventana de avance ("Leyendo 3: EGR-… MONAY SHOPPING → RICAURTE") con **DETENER**. Al final, lista con casillas
      (todas marcadas; en rojo si no cuadra "No. artículos" o si no se pudo abrir) y **IMPORTAR**.
- [ ] Origen, destino, fecha y secuencial salen de la **fila de la lista** (la ventanita solo trae concepto y productos).
- [ ] Si OneView dice "La sesión ha caducado", entra de nuevo solo (clave guardada) y sigue sin repetir los ya leídos.
- [ ] JAT (Personal y Venta) recibe el paquete (`jatOneViewLote`): guarda cada egreso como siempre (conserva el avance
      si ya existía, no duplica) y vuelve a Inicio. **Candado:** un egreso con número fuera del formato
      `EGR-000-000-000-000000000` no se guarda (dos egresos podrían juntarse en uno) y se avisa cuál no entró.
- [ ] **Buscar egreso por número** ahora busca primero en la columna Secuencial (hasta 3 páginas) y abre su Detalles
      con los datos de la fila (antes podía tomar el primer secuencial de la página como número del egreso). Si no
      está, lo escribe en la casilla de búsqueda de OneView sin tocar filas.
- [ ] Pruebas: `android/pruebas/oneview_lote.test.js` (25 casos con copia de la lista real) y
      `android/pruebas/jat_recibir_lote.test.js` (Personal y Venta guardan el paquete, no duplican, candado).
- [ ] Falta probar con OneView real: cómo cierra la ventanita (✖) y cómo cambia de página "siguiente".
- [ ] **Cada egreso del paquete se guarda en la carpeta de OneDrive** (pedido de Jorge, 13 dic): Descargas › JAT Control
      Suite › Egresos/…hat (+ Backups, Reportes y Config/HAT_EGRESOS_RESPALDO.json), que OneSync sube a OneDrive ›
      BODEGA RICAURTE › REVISION DIGITAL › REVISIONES POR LOCAL. Antes solo quedaba el archivo del último egreso del
      paquete (el guardado en carpeta guarda el egreso abierto). Regla del respaldo: cumplida para el paquete.
      Prueba: `jat_recibir_lote.test.js` revisa los 3 archivos .hat, Backups, Reportes y el respaldo, en Personal y Venta.
- [ ] **Arreglos tras la prueba real (13 dic, captura de Jorge):** encontró 12+ LISTO, pero ninguno se leyó ("No se abrió
      la ventanita de Detalles") y no dejaba marcar nada; ventanas gris oscuro con letra roja/negra, ilegibles.
      - Detalles se lee con **las filas visibles de toda la página** (no tabla por tabla: OneView puede poner encabezado
        y productos en tablas distintas) y, si no hay tabla, con el texto visible. Si falla, el aviso dice qué vio
        (p. ej. "1 página(s): 25 filas") para corregirlo.
      - Resumen **sin casillas**: lista grande y botones **IMPORTAR TODOS (n)** y **REINTENTAR (n)** (vuelve a leer solo
        los que fallaron, desde la página 1, y junta el resultado).
      - **Todas** las ventanas de OneView en blanco con letra oscura y botones grandes azul marino.
      - El paquete siempre empieza en la página 1 y arranca cuando la lista terminó de cargar.
- [ ] **Fechas de la Búsqueda (13 dic, captura de Jorge "No encontré la lista"):** al abrir la lista desde cero, OneView
      pone "Fecha de comprobante desde/hasta" = hoy y la lista sale vacía (domingo). Ahora el paquete y la búsqueda por
      número ponen **los últimos 15 días** (`LoteOneView.DIAS_ATRAS`), vacían "Buscar" y tocan **Buscar** (nunca
      Limpiar) antes de leer; también después de volver a entrar por sesión caducada. Si en esos días no hay ninguno
      LISTO, lo dice así. La 2.ª vuelta de la búsqueda por número no borra el número escrito en "Buscar".
      - v1.0.35: seguía "No encontré la lista" (captura 10:41): las casillas de fecha se buscaban solo por <label>.
        Ahora por el texto que va antes de cada casilla (label, span, div o celda) y, si no, por su contenido
        (dd/mm/aaaa). Si aun así no se pueden poner, el aviso lo dice y muestra la versión de la app.
- [ ] **v1.0.36 — Imprimir en vez de Detalles (13 dic, capturas 18:51 y 19:06):** con las fechas ya funcionó (10 LISTO
      encontrados), pero Detalles no se abre dentro de la app ("1 página(s): 14 filas" = solo la lista).
      - **Filtro de Jorge:** primero Evento = LISTO, luego Bodega origen = RICAURTE (antes entraban Centro → Ricaurte).
        La lista real trae además "No. comprobante" y casillas al inicio; filas "EN PROCESO" sin secuencial se saltan.
      - Por cada egreso toca **Imprimir** (idea de Jorge). `OneViewImprimir.kt` atrapa lo que abra: ventana nueva,
        descarga o la misma ventana. Si es **PDF**: se descarga con la sesión de OneView, se guarda en
        **Descargas › JAT Control Suite › PDF Egresos/<secuencial>.pdf** (OneDrive) y JAT lo lee con el mismo lector del
        PDF de WhatsApp (`textoDePDF`, separado de `leerPDFSeleccionado` sin cambiarlo). Si es una **página de impresión**:
        se lee con jat-oneview.js. Número, fecha, origen y destino siempre de la fila de la lista.
      - Si el PDF trae otro número que la fila, lo avisa. Si Imprimir no entrega nada, el aviso muestra el código del
        botón Imprimir para corregirlo.
      - Se quitó todo lo de Detalles (ABRIR, CERRAR, JATOneViewDetalle): código más corto.
      - Pruebas: `oneview_lote.test.js` (27) y `jat_recibir_lote.test.js` (14, con 2 PDF de prueba reales en
        `android/pruebas/pdf/` leídos con pdf.js), en Personal y Venta.
- [ ] **v1.0.37 (13 dic, capturas 19:21-19:22):** Imprimir de OneView abre una **página** (miu284.do) con el egreso
      completo (Información general + Detalle + No. artículos) y lanza la impresora; en Chrome, al quitar la impresora,
      se ve el egreso. La app llegaba a esa página pero no la leía ("página sin egreso"). Ahora la lee varias veces
      durante unos segundos (la página puede terminar de armarse después de cargar) y, si aun así no puede, el aviso
      dice qué se veía (título, filas, marcos y el comienzo del texto) para corregirlo a la primera.
- [ ] **v1.0.39 (13 dic, captura 19:58 "Session Expired"):** OneView rechaza Imprimir cuando no viene de la **última
      lista que mostró** (y en una ventana aparte). Ahora el paquete va en dos pasos: 1) junta las filas LISTO de RICAURTE
      (con su **No. comprobante**); 2) por cada una abre la lista desde cero, escribe su No. comprobante en la Búsqueda,
      toca Buscar y luego **Imprimir en la misma ventana**, y lee la página del egreso. Se quitó la ventana aparte
      (onCreateWindow): código más corto. Prueba con una copia de la página de Imprimir real (Camper Navaja Victorinox).
- [ ] **v1.0.40 (13 dic, capturas 20:38 y 20:41): seguía "Session Expired"** con la lista desde cero. El botón real es
      `<a title="Imprimir" id="lln634" href="/OneView/Inventario/miu284.do?sp=lpage91&link=lln634&orig=I559F6G&…">` (un
      enlace normal), y el clic hecho con código no sirvió ni en la misma ventana ni en una aparte. Ahora:
      - La app **ubica** el Imprimir de la fila sin tocarlo (UBICAR) y prueba dos maneras, de la que no mueve la ventana
        a la que sí; la que funcione se **recuerda** para los siguientes egresos:
        1. **Por internet:** pide la página con la misma sesión, presentándose como Chrome, **sin la marca de app**
           (X-Requested-With) y con la lista como página de origen; si llega el egreso, lo muestra y lo lee.
        2. **Toque de dedo real** (MotionEvent) en el centro del botón, como cuando Jorge lo toca.
      - "Session Expired" se detecta **al instante** (antes esperaba ~8 s leyendo) y pasa a la otra manera.
      - Si ninguna funciona, el aviso dice qué respondió cada manera y muestra el **enlace completo** del botón.
      - Pruebas: `oneview_lote.test.js` (36), con el botón tal como es en OneView.
- [ ] **v1.0.41 (13 dic, capturas 21:38-21:40):** Jorge tocó Imprimir a mano: OneView muestra **"Procesando"**, abre
      una **ventana nueva en blanco (about:blank)** y ahí carga el egreso (en Chrome se ve completo). La app mandaba esa
      ventana en blanco a Chrome (solo dejaba http/https dentro) y por eso se perdía; y pedir el enlace directo da
      "Session Expired" porque se salta "Procesando".
      - Ahora la ventana nueva de Imprimir se abre **dentro de la app**, encima de OneView (onCreateWindow). En el
        paquete se lee y se cierra sola; si Jorge toca Imprimir a mano, la ve y la cierra con **Atrás**.
      - about:, blob:, data: se quedan dentro; solo lo demás (whatsapp, mailto…) se abre afuera.
      - Maneras de tocar Imprimir: 1) toque de dedo real, 2) clic por código. Se quitó "por internet" (siempre
        "Session Expired"). Espera hasta 30 s por "Procesando".
      - Pruebas: `oneview_lote.test.js` (37).

- [x] **v1.0.44 (14 dic, capturas 19:26–19:29) — receta de Jorge por el MENÚ:** abrir la lista con su dirección
      directa deja a OneView con una página que no reconoce y al tocar Imprimir responde "Session Expired". Ahora,
      cada vez que hay que ir a la lista (al entrar, en el paquete, antes de cada egreso, tras un Session Expired, en
      Buscar egreso y en "Ver lista"), la app hace lo que hace Jorge (`OneViewMenu.kt`):
      menú → **Cambiar grupo** → "Session Expired" → **Back to Home** → menú → **Transferencias de Mercadería** →
      **Egreso por transferencia**, y luego pone las fechas de los **últimos 15 días**. Si el menú no responde en 60 s,
      usa la dirección directa como antes. Nunca toca "Cerrar sesion" ni las migas de pan.
      - **Clave:** se guarda al tocar ENTRAR (con "Guardar" marcado), ya no se espera a ver si entró (se perdía).
        El aviso rojo "incorrectos" solo sale si OneView lo escribe en la página.
      - Pruebas: `oneview_menu.test.js` (12) + `oneview_login.test.js` (3 nuevas) + las de lote, buscar e imprimir.
      - Pendiente de confirmar con Jorge en el teléfono: que Imprimir ya no dé "Session Expired" llegando por el menú.

## Historial de esta lista

- 2026-11-09: creada. Se agregaron los filtros y el gatillo en Sacar, la lista con filtros
  debajo de la cámara en Revisar, y el arreglo del menú "Más" de la cámara que se cortaba.
  Después se agregó la hora de marcado en las tarjetas de Revisar y de Sacar (faltaba).
  Rediseño industrial con tema claro y oscuro, también dentro de Sacar.
  Búsqueda escrita con lista para elegir, sin trabarse y sin que el teclado tape los resultados.

- 2026-11-10: Sacar clasificado por categorías grandes de bodega (cables, guitarras, cuerdas…),
  con chips para filtrar y opción de corregir la categoría de cada producto.
- 2026-11-11: regla fija: toda mejora va también a la versión de venta y nada puede dañar lo que
  ya funciona. Las categorías de bodega de Sacar se pasaron a "Salida por ubicación" de Venta
  (chips por categoría, vista por categoría o por ubicación, categoría editable por producto;
  usa la categoría del kardex del cliente, no la de Tecnodigi).
- 2026-11-11: regla fija 3: todo tiene que tener respaldo (también en proyectos futuros). Respaldo
  automático a Descargas en Personal y Venta, con botón "Respaldar ahora". Diseño Marino (azul marino y
  dorado) en todas las ventanas de Personal y en Venta, con pantalla clara y oscura.
- 2026-11-11: dictado por voz en todos los buscadores y teclado que no tapa la pantalla, en Personal
  (incluido Sacar) y en Venta.
- 2026-11-11: Kardex agrupado por categorías grandes de bodega, con chips, en Personal y Venta.
- 2026-11-12: fecha y hora de escaneo en pantalla y en reportes (PDF, CSV/Excel, imprimir) en los cinco
  programas; Venta ahora guarda la fecha y hora en que se sacó cada producto en Salida por ubicación.
- 2026-11-12: Revisar (Personal y Venta): gatillo arriba junto a la cámara; conteo "1 de 3… Producto
  completo / Producto excedido"; cantidad escrita solo para más de 10 y botón "Escribir cantidad"; arreglo
  del campo de escribir que se trababa.
- 2026-11-11: versión de PC subida al repositorio (`JAT_Control_Suite_PC.html`, PC 3.4) con las mejoras
  del celular que sirven en PC: filtros con contador, buscar escribiendo, dictado (F8), pantalla
  oscura, egreso en curso y respaldo automático. Por la regla 1, el verificador de Venta recibió
  filtros con contador, hora de marcado y buscar escribiendo.
- 2026-11-12: PDF revisado automático al terminar de revisar un egreso, guardado en carpeta › Imprimir o Descargas y en la lista "Para imprimir" (Personal, Venta y PC).
- 2026-11-16: escáner solo con gatillo y lectura de todos los códigos alrededor, eligiendo el del egreso
  (Revisar y Sacar en Personal, Revisar y Salida por ubicación en Venta).
- 2026-11-16: arreglo de "No se pudo guardar localmente (almacenamiento lleno)": egresos al almacén grande
  del teléfono (IndexedDB) en Personal y Venta; Sacar los lee de ahí.
- 2026-11-16: bienvenida "Dónde se guardan tus datos" y línea de último respaldo con lugar (rojo si > 24 h) en
  Personal, Venta y Revisión de Mercadería; Revisión de Mercadería recibe respaldo automático y "Recuperar respaldo".
- 2026-11-16: bip de escáner real al leer con el gatillo y láser apagado (Personal, Venta y Revisión de Mercadería).
- 2026-11-19: gatillo "mantener apretado": busca entre todos los códigos (SAP, EAN, UPC, serie) el del egreso, y al
  soltar sin encontrarlo dice "Producto no encontrado. Verifique." (Personal, Venta, Sacar y Revisión de Mercadería,
  que ahora también lee todos los códigos alrededor). LEER de Venta se mantiene apretado.
- 2026-11-20: categorías en la lista de Revisar (Personal) y en la tabla de PC; producto en negrita grande en todos los
  programas; tabla del celular como tarjetas con texto oscuro legible.
- 2026-11-20: nombre del egreso completo (sin "…"), en negrita y más grande en todas las listas del celular.
- 2026-11-20: ventanas blancas (Buscar egresos, etc.) con texto oscuro nítido, nombre completo y porcentajes en colores fuertes.
- 2026-11-20: escáner USB/Bluetooth (NETUM): recupera el foco solo y no pierde códigos (Personal, Venta, Revisión y Sacar).
- 2026-11-20: impresión del egreso en una sola hoja A3 vertical, con letra que se ajusta sola (Personal, Venta y PC).
- 2026-11-20: icono violeta con logo JAT y manifiesto propio para la versión de PC (acceso directo en el escritorio).
- 2026-11-24: app de Android (APK) de la versión personal: sin internet, lector ML Kit, respaldo en Descargas › JAT Control Suite, impresión A3, voz y dictado nativos, actualización dentro de la app.
- 2026-11-24: guardado automático en la carpeta de trabajo: se activa con el primer toque tras abrir el navegador, aviso de elegir carpeta al abrir (PC, carpeta REVISION DIGITAL) y sin archivos `.tmp` sobrantes (PC, Venta y Personal).
- 2026-11-24: aplicación de escritorio para Windows de la versión de PC (instalador .exe en GitHub Releases, guarda directo en REVISION DIGITAL).
- 2026-11-24: Revisiones (reporte con último disparo y hora, línea de tiempo, buscar producto, imprimir cualquier revisión), Imprimir por mes; arreglos de la app de PC (abrir egreso, visor PDF).
- 2026-11-24: recibir el egreso compartido desde WhatsApp en la APK (y en Personal/Venta instaladas como página).
- 2026-11-24: importar egreso desde OneView: ventana OneView dentro de la APK con botón IMPORTAR, favorito "JAT" para Chrome (abrir en la app, en la página web o descargar respaldo); Personal y Venta leen códigos con letras al final.
- 2026-11-24: se quitó "Imprimir revisión" de la cabecera del verificador en el celular (aplastaba el nombre); ahora está en el ＋.
- 2026-11-25: nueva hoja A3 del egreso (botón Imprimir y PDF): cabecera de una línea, columnas Verificado/Fecha/Hora, sin pie, 65 productos en la hoja 1 con letra normal y el resto en la hoja 2 con letra ajustada (mínimo 12 px) (Personal, Venta y PC).
- 2026-11-27: APK: egresos guardados solos en Descargas › JAT Control Suite (Egresos, Backups, Reportes, Config) para que OneSync los suba a OneDrive › REVISION DIGITAL › CELULAR; "Guardar como" ya no dice "carpeta seleccionada" cuando no hay carpeta (Personal, Venta y PC).
- 2026-11-27: botón "Guardar y salir" en el verificador (Personal y PC; Venta ya lo tenía).
- 2026-11-30: pedido de Jorge: firma de autor **JanOceans** (olas verdes, "Jan" en verde) con "JAT – Jorge Andrés Toledo · Cuenca, Ecuador · mes y año de desarrollo" al pie de la pantalla. Personal (Jul 2026), PC, Venta, Revisión, Sacar mercadería y Guía (Nov 2026). En Personal, Venta y PC va al final del menú lateral; en las demás, al final de la página.
- 2026-11-30: pedido de Jorge: la firma JanOceans va dentro de una tarjeta blanca (letra oscura, "Jan" en verde), también en las apps de fondo oscuro.
- 2026-12-01: kardex actualizado con el Excel de inventario del 27-11-2026: 29.341 códigos (164 nuevos, 8 que ya no están), 57 nombres corregidos y las MacBook M5 juntas en LAPTOP (Revisar, Sacar, Revisión de Mercadería, Kardex y APK).
- 2026-12-07: PC y Venta abren siempre la versión más nueva del egreso entre las carpetas Egresos de la carpeta de trabajo (PC y celular/OneSync); app de PC con botón "Buscar actualización" y aviso de versión nueva.
- 2026-12-08: pedido de Jorge: **forma de impresión** al tocar Imprimir (o Ctrl + P) en PC, Personal y Venta (también en la APK):
  ventana "¿Cómo quieres imprimir?" con **vista previa** y contador de hojas; Lista o **Etiquetas** (para cajas o pasillos, con código
  de barras Code 128 de cada producto); hoja A3, A4, Carta u Oficio, vertical u horizontal; letra pequeña, normal, grande o muy
  grande; todos, solo verificados o solo pendientes; columnas a elegir; **firmas al final** (Sacado por, Revisado por, Fecha);
  **código de barras del egreso** en la cabecera (con la pistola en "Buscar egresos" se encuentra el egreso); **ahorro de tinta**;
  "Como antes (A3)". Recuerda la elección (respaldo en Config/forma_impresion.json). **Registro de impresiones** (qué egreso,
  cuándo, cómo y en qué impresora; respaldo en Reportes/registro_impresiones.json); también registra "Para imprimir" y Revisiones.
  App de PC: **impresora recordada** (imprime directo sin la ventana de Windows; si falla, abre la ventana). APK: la hoja elegida
  pasa a la ventana de impresión de Android. Arreglo: el rótulo "hoja X de Y" ya no tapa la última fila.
- 2026-12-08: PC: Cartas de constancia y Actas UCACUE pasaron a `modulos/pc-documentos.js` y se cargan solo al abrirlas
  (el programa bajó de 870 KB a 367 KB y abre más rápido). La app de PC las lleva dentro (sin internet).
- 2026-12-08: pedido de Jorge: **etiquetas térmicas** para la **Zebra ZD220 (rollo 50 × 25 mm)** y la **TSC TE200 (rollo 100 × 100 mm)**,
  con el código de barras (Code 128) de cada producto del egreso, en la forma de impresión (PC, Personal, Venta y APK). Una por
  producto (por defecto) o una por unidad; todos, solo verificados o solo pendientes; vista previa con contador de etiquetas;
  impresora recordada por rollo en la app de PC (Zebra para 50 × 25, TSC para 100 × 100), sin márgenes. Barras en puntos enteros
  de 203 dpi para que la pistola las lea. Productos sin código salen con "SIN CÓDIGO". Aviso antes de imprimir más de 300.
- 2026-12-08: pedido de Jorge: en la **TSC 100 × 100 mm** salen **varios sellos por etiqueta para cortar** (líneas punteadas):
  8 sellos de 5 × 2,5 cm (por defecto), 4 de 5 × 5 cm o 1 etiqueta grande; la vista previa cuenta sellos y etiquetas.
  Las **etiquetas térmicas (Zebra y TSC) se imprimen con la configuración de la impresora**: el programa ya no fuerza tamaño
  ni márgenes (ni en la app de PC, ni en la ventana de impresión, ni en la APK).
- 2026-12-08: pedido de Jorge (imprimió en su Epson y salía letra muy grande y faltaban columnas): nueva hoja
  **"Según la impresora"**, que queda **por defecto**: no se fuerza tamaño de hoja ni márgenes; la tabla ocupa el ancho del
  papel que se elige en la ventana de la impresora (A3, A4, Carta…), letra más chica (como la guía de remisión de OneView),
  todas las columnas entran y la cabecera de columnas se repite en cada hoja. Las elecciones guardadas antes (A3 fijo) pasan
  una vez a esta. El botón "Como antes (A3)" ahora es "Por defecto". Probado con los 120 productos de la guía real en A4,
  A4 horizontal, A3 y Carta con las 4 letras.
- 2026-12-08: pedido de Jorge: **plantillas de etiquetas** ("quisiera ser yo quien ponga qué quiero imprimir"). Editor:
  nombre, tamaño de la etiqueta del rollo (Zebra 50 × 25, TSC 100 × 100, 100 × 50, 58 × 40, 40 × 30 o a mano), sellos por
  etiqueta (columnas × filas) con líneas para cortar, y qué lleva cada sello en orden y con tamaño P/M/G/XG: nombre del
  producto, código de barras, número del código, cantidad, unidad (1 de 3), N.º de línea, nombre del egreso, origen → destino,
  fecha, series y texto libre (ej. "FRÁGIL"). Si algo no entra, el sello se achica solo. 4 plantillas listas (Zebra 50 × 25,
  TSC 8 sellos, TSC 4 sellos, TSC grande) que se pueden copiar y cambiar. Impresora recordada por plantilla (app de PC).
  Respaldo en Config/plantillas_etiquetas.json. Arreglo: en Venta el nombre JAT_CAMPOS chocaba (se renombró JAT_ETQ_CAMPOS).
- 2026-12-08: pedido de Jorge: las plantillas TSC quedan en **4 × 4 pulgadas (101,6 × 101,6 mm)**, el tamaño que él elige
  al imprimir en la TSC (8 sellos de 50,8 × 25,4 mm, 4 sellos de 50,8 × 50,8 mm o 1 grande). En el editor el botón
  "TSC 4 × 4 pulgadas" pone 101,6 × 101,6 mm y las medidas aceptan decimales.
- 2026-12-08: idea de Jorge: **etiquetas de cajas numeradas** ("la guía dice 50 cajas local Centro → CENTRO 1/50, 2/50…").
  En Etiquetas térmicas › "Cajas numeradas": destino (por defecto el destino del egreso), total de cajas, imprimir de la caja X
  a la Y (para reimprimir una dañada) y si lleva N.º del egreso, fecha y código de barras del egreso. Usa el tamaño y los
  sellos de la plantilla elegida (Zebra 50 × 25, TSC 4 × 4 con 8, 4 o 1). Destino y total se recuerdan por egreso
  (respaldo en Config/cajas_por_egreso.json). Probado: 50 cajas = 7 etiquetas TSC de 8 sellos; nada se corta; el código
  de barras del egreso se lee.
- 2026-12-08: pedido de Jorge (la letra impresa era "muy negra, muy ancha, falta de estética"): en "Según la impresora" la
  revisión usa una **letra fina (Inter, licencia libre) guardada dentro del programa**, **sin negrita** (opción B que eligió),
  líneas delgadas, y la letra **Normal del mismo tamaño que la de su celular** (mayúscula de 1,7 mm). Espacio entre líneas
  ajustado para que entren **57 productos en la primera hoja A4**, igual que su guía de remisión. Pequeña = unos 72,
  Grande = unos 40, Muy grande = unos 26.
- 2026-12-08: pedido de Jorge: en el reporte de revisión, la lista "Productos que faltan" (que sale al principio, para tener
  presente qué falta sacar o corregir en el egreso) lleva el **N.º de línea del egreso** de cada producto. También en la
  lista de pendientes de la ventana de cierre.
- 2026-12-08: pedido de Jorge: las **firmas (Sacado por / Revisado por / Fecha) salen por defecto** al final de la
  impresión de la revisión (las elecciones guardadas antes pasan una vez a "con firmas"; se pueden quitar en Extras),
  y también al final del reporte de revisión.
- 2026-12-11: **escáner instantáneo y guardado al instante** en PC, Personal (Móvil/APK) y Venta. Antes buscaba y guardaba todo
  en CADA letra de la pistola (PC 1,25 s → 0,11 s; Personal 0,70 s → 0,23 s por lectura). Cada marcación va al instante a un
  diario pequeño (jat_diario_<id>; en Venta jatv_diario_<id>); el guardado completo va diferido (1,5 s, máx. 6 s) y el
  respaldo total cada 60 s. Anti mala marcación: con pistola solo marca código exacto; un select() diferido borraba los primeros
  dígitos del siguiente código. Recupera marcaciones tras cierre inesperado. Revisión y Salida no tenían el fallo (sin cambios).
- 2026-12-11: PC — **ya no se sale solo**: registro de fallas en Config/registro_fallas.txt; si la página se cae se vuelve a abrir
  sola; si se congela 15 s se recarga; un enlace/PDF ya no reemplaza al programa; al cerrar con la X guarda lo pendiente.
  OneDrive bloqueando archivos: lectura/escritura con reintentos y temporal único (antes fallaba guardar/abrir).
- 2026-12-11: PC, Personal y Venta — **abrir guardados**: prueba .hat, .json y Backups/.bak y abre la copia con más avance; si el
  programa ya tiene ese egreso más avanzado que el archivo, pregunta antes de pisarlo; recupera el diario al abrir.
- 2026-12-11: PC, Personal y Venta — **PDF de revisión**: botón "📄 Descargar PDF" (en PC también "📄 PDF revisión" en la pantalla
  de revisión) que guarda en REVISION DIGITAL › Reportes › <mes> y lo abre; faltantes ARRIBA con su N.º de línea exacto
  (lineaEgreso guardado al leer el egreso), también en la hoja impresa "Según la impresora".
- 2026-12-11: **arreglo: abrir un egreso congelaba la pantalla** (caso EGR-…25047 RICAURTE A CCI QUITO). El egreso guardó un texto
  en "Filtrar tabla" (0190485444474) que ocultaba el producto elegido (X2 PRO); al abrir, resaltar ↔ dibujar tabla se llamaban
  sin fin hasta reventar (≈5 s congelado y la revisión no se abría). Ahora quita también el texto del filtro y no entra dos
  veces. PC, Personal y Venta. Probado con el archivo real: abre en <1 s con 1060/1263.
- 2026-12-11: pedido de Jorge ("usa demasiadas hojas", con su guía de remisión de OneView como modelo): **📄 Ahorro de papel**
  (activado por defecto, se puede quitar en Extras). Fecha y hora en una sola columna "Marcado" (dd/mm hh:mm), estado corto
  (✔ / FALTA), letra fina y filas juntas: el producto entra en una línea. Egreso 25047 (214 líneas): Según la impresora
  4 → 3 hojas; A4 fijo 8 → 3 hojas (~73 líneas por hoja, OneView pone 66). La vista previa en "Según la impresora" ahora
  dice cuántas hojas A4 salen y marca con línea roja dónde corta cada hoja. PC, Personal y Venta.
- 2026-12-12: **APK — la revisión salía CORTADA** en la Epson L1250 (la app forzaba hoja A3 y esa impresora no imprime A3).
  Ahora, en la APK, la hoja fija (A3, A4, Carta, Oficio) **se achica sola al papel elegido** en la ventana de impresión del
  teléfono (zoom automático; con papel igual o más grande no cambia) y el teléfono **ya no fuerza A3**: el papel lo elige
  Jorge en la impresora. Probado con la revisión real de 150 productos en A3/A4/Oficio sobre papel A4, Carta y Legal:
  todas las columnas completas, mismo número de hojas. Venta y PC imprimen desde el navegador: sin cambios.
- 2026-12-12: pedido de Jorge (pendiente): **series al revisar** (TP-Link, teclados Yamaha) y vínculo con su base de
  series de Yamaha (egreso y local de cada serie). Reportó que la ventana OneView de la APK no le deja iniciar sesión.
- 2026-12-12: **APK — OneView**: abre siempre en el Inicio (ya no en un enlace de sesión vencida), se presenta como Chrome,
  muestra el error si no carga, **guarda usuario y clave cifrados** y entra solo, y **va directo a la lista de egresos**
  (botón Egresos; Inicio pasó a Más). Lector de la pantalla de clave probado con 13 casos (formulario, sin formulario,
  dentro de marco, clave con símbolos, no pisa lo escrito). Venta y PC no tienen esta ventana: sin cambios.
- 2026-12-13: **APK — ventana "Entrar a OneView"**: OneView decía "usuario y/o contraseña incorrectos" escribiendo en la
  página dentro de la app. Ahora la app pide usuario y clave en su ventana (letra grande, Mostrar clave, sin cambios del
  teclado), los pone en OneView y toca Iniciar sesión; los guarda cifrados si se marca. 16 pruebas del lector, todas bien.
- 2026-12-13: **APK — ventana "Buscar egreso"**: escribe el número (o Enter / pistola NETUM) y la app abre el egreso
  en OneView y pregunta si lo importa. Nunca toca Anular/Eliminar/Imprimir. 16 pruebas del buscador, todas bien.
  Venta y PC no tienen ventana OneView: sin cambios.
- 2026-12-13: **APK — 📦 Traer todos los LISTO**: recorre la lista de egresos, abre solo "Detalles" de los LISTO, los
  lee y los importa juntos (casillas para elegir). Buscar por número usa la fila de la lista. JAT Personal y Venta
  reciben el paquete, con candado contra números no reconocidos. 25 + 4 pruebas nuevas, todas bien.
- 2026-12-13: **Paquete LISTO → carpeta de OneDrive**: cada egreso del paquete escribe su .hat, Backup y Reporte en
  Descargas › JAT Control Suite (OneSync lo sube a OneDrive), más el respaldo total. Personal y Venta, 10 pruebas cada una.
- 2026-12-13: **Paquete LISTO, tras prueba real**: Detalles se lee por filas visibles (tablas partidas), resumen con
  IMPORTAR TODOS y REINTENTAR (sin casillas), ventanas blancas legibles, arranca en la página 1. 28 pruebas bien.
- 2026-12-13: **Paquete LISTO — fechas**: pone los últimos 15 días en la Búsqueda de OneView antes de leer (OneView
  abría con solo el día de hoy y la lista salía vacía). 33 pruebas bien.
- 2026-12-13: **Paquete LISTO v1.0.36**: filtro LISTO + origen RICAURTE; cada egreso por **Imprimir** (PDF guardado en
  OneDrive › PDF Egresos y leído por JAT, o página de impresión); se quitó Detalles. 27 + 14 pruebas bien.

- 2026-12-14: **APK — Imprimir = ventana de impresión** (idea de Jorge, captura 09:22 con "Session Expired" en los 6):
  Imprimir de OneView no abre el documento directo, abre la ventana de impresión (window.print), que dentro de la app
  no hacía nada. Ahora la app atrapa ese pedido desde que empieza la página: **a mano** abre la ventana de impresión del
  teléfono (Guardar como PDF o la impresora); **en el paquete LISTO** ese pedido es la señal de que el egreso está listo:
  lo lee y guarda el PDF solo en PDF Egresos. Un "Session Expired" de paso en la ventana nueva ya no corta: espera 12 s
  por la página buena. 8 pruebas nuevas + las del paquete y buscador, todas bien. Venta y PC no tienen OneView: sin cambios.

- 2026-12-14: **APK — al imprimir OneView se sale de sesión** (Jorge, captura 09:42): la ventana de OneView cae en
  "Session Expired" al tocar Imprimir y hay que actualizar. Ahora ese "Session Expired" ya no corta la lectura (se espera
  la ventana del egreso 15 s), la lista reconoce "Session Expired" en inglés y la app actualiza y vuelve a entrar sola
  con la clave guardada, en cada egreso del paquete (antes se acababan los reingresos a los 3). 12 pruebas bien.

- 2026-12-14: **APK — a la lista de OneView por el menú** (receta de Jorge, capturas 19:26–19:29): Cambiar grupo →
  Back to Home → Transferencias de Mercadería → Egreso por transferencia → últimos 15 días, en vez de la dirección
  directa (que dejaba Imprimir en "Session Expired"). La clave se guarda al tocar ENTRAR y el aviso "incorrectos"
  solo sale si OneView lo dice. 12 + 3 pruebas nuevas, todas bien. Venta y PC no tienen OneView: sin cambios.

- 2026-12-14: **Nombre de los archivos de cada egreso = "LOCAL - número corto"** (pedido de Jorge), ej.
  `CCI QUITO - 25091`: .hat, .json, Backup (.bak), Reporte (.csv), PDF del reporte (`… Reporte.pdf`), revisado
  (`… Revisado <fecha>.pdf`), revisión (`… Revision`) y el PDF de OneView en PDF Egresos. Si otro egreso guardado
  antes tiene el mismo local y número corto (otra serie), se agrega `serie 001-001-102` para no pisarlo. Sin local o
  sin número, el nombre de antes. Los archivos ya guardados conservan su nombre viejo (no se borra nada).
  Personal, Venta y PC (en PC, "Eliminar" de la carpeta reconoce los dos nombres). 30 pruebas nuevas + recibir
  paquete (Personal y Venta) con los archivos nuevos, todas bien.

## Herramientas de Claude: ECC (Everything Claude Code), piloto 12 dic 2026
- [x] ECC 2.2.3 instalado en `.claude/` (perfil mínimo, **sin hooks**, pedido de Jorge): 72 agentes,
  54 skills, 99 comandos y reglas solo de common, Kotlin, Java, web, TypeScript y Python.
- `.claude/` no toca la app: no entra en el instalador de PC, la APK ni dispara compilaciones.
- [ ] Probarlo en los próximos cambios; si funciona bien, pasarlo a los demás repos de Jorge.
- Para quitarlo: borrar la carpeta `.claude/`.
