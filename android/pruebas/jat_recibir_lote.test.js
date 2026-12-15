// Prueba: JAT (Personal o Venta) recibe el paquete de egresos LISTO de OneView, los guarda sin duplicar
// y escribe el archivo de CADA egreso en la carpeta que OneSync sube a OneDrive (Egresos/…hat).
// Uso: NODE_PATH=<jsdom>/node_modules node android/pruebas/jat_recibir_lote.test.js JAT_Control_Suite_Movil.html
//      (Venta: JAT_Control_Suite_Venta.html)
const fs=require('fs'),{JSDOM,VirtualConsole}=require('jsdom');
const p=process.argv[2], clave=/Venta/.test(p)?'jatv_oneliv_egresos':'oneliv_egresos';
const dom=new JSDOM(fs.readFileSync(p,'utf8'),{runScripts:'dangerously',pretendToBeVisual:true,url:'https://x.test/',virtualConsole:new VirtualConsole(),
  beforeParse(w){ w.__bajados=[]; w.URL.createObjectURL=()=>'blob:x'; w.URL.revokeObjectURL=()=>{}; w.__carpeta={}; w.HatAndroid={ guardarArchivo:(r,c)=>{ w.__carpeta[r]=c; return 'OK:Descargas › JAT Control Suite › '+r; } }; }});
const w=dom.window;
let fallas=0; const ok=(c,m)=>{console.log((c?'OK   ':'FALLA')+' '+m); if(!c) fallas++;};
const esperar=ms=>new Promise(r=>setTimeout(r,ms));
const eg=(sec,o,d,prods)=>({jatOneView:1,meta:{secuencial:sec,fechaComprobante:'12/12/2026',bodegaOrigen:o,bodegaDestino:d,totalDocumento:prods.reduce((s,x)=>s+x[2],0)},productos:prods.map(x=>({codigo:x[0],producto:x[1],unidad:'UNIDAD',bodega:o,cantidad:x[2]})),totalLeido:0});
const lote={jatOneViewLote:1,egresos:[
  eg('EGR-005-001-101-000008327','MONAY SHOPPING','RICAURTE',[['059320241123','CAO15D3 PARLANTE AMPLIFICADO',1]]),
  eg('EGR-007-001-101-000007503','MUSICALES','RICAURTE',[['7501234567890','GUITARRA ACUSTICA NEGRA',2],['2025122409004GD','CABLE PLUG 3M',5]]),
  eg('EGR-001-001-101-000025085','RICAURTE','BATAN SHOPPING',[['222222222222','MICROFONO',3]]),
  eg('EGR-9-12345','X','Y',[['888888888888','RARO',1]])]};
const guardados=()=>JSON.parse(w.localStorage.getItem(clave)||'[]').filter(e=>/0000(08327|07503|25085)/.test(e.secuencial||''));
(async()=>{
  await esperar(2500);
  const avisos=[]; w.showAlert=(m,t)=>avisos.push(t+': '+m);
  ok(w.JATOneView.recibir(JSON.stringify(lote))===true,'recibe el paquete');
  for(let i=0;i<40 && !w.__jatUltimoLote;i++) await esperar(250);
  await esperar(1200);
  const g=guardados();
  ok(g.length===3,'guarda los 3 egresos buenos en el teléfono ('+g.length+')');
  ok(g.find(e=>/07503/.test(e.secuencial)).productos.map(p=>p.barcode+'x'+p.expectedQty).join()==='7501234567890x2,2025122409004GDx5','productos y cantidades correctos');
  const hats=Object.keys(w.__carpeta).filter(r=>/^Egresos\/.*\.hat$/.test(r));
  ok(hats.length===3,'escribe en la carpeta de OneDrive un archivo .hat por CADA egreso: '+hats.join(' | '));
  ok(['08327','07503','25085'].every(n=>hats.some(h=>Object.keys(w.__carpeta).length && JSON.parse(w.__carpeta[h]).secuencial.endsWith(n))),'cada archivo trae su propio egreso');
  ok(Object.keys(w.__carpeta).some(r=>r==='Config/HAT_EGRESOS_RESPALDO.json') && JSON.parse(w.__carpeta['Config/HAT_EGRESOS_RESPALDO.json']).egresos.length>=3,'escribe el respaldo con todos los egresos');
  ok(Object.keys(w.__carpeta).filter(r=>/^Backups\//.test(r)).length===3 && Object.keys(w.__carpeta).filter(r=>/^Reportes\//.test(r)).length===3,'también Backups y Reportes de cada uno');
  ok(!Object.keys(w.__carpeta).some(r=>/12345/.test(r)),'el de número raro no se escribe');
  ok(/en la carpeta de OneDrive/.test(avisos[avisos.length-1]||'') && /No entraron: EGR-9-12345/.test(avisos[avisos.length-1]),'aviso final: '+avisos[avisos.length-1]);
  w.__jatUltimoLote=null; w.JATOneView.recibir(JSON.stringify(lote));
  for(let i=0;i<40 && !w.__jatUltimoLote;i++) await esperar(250);
  await esperar(1200);
  ok(guardados().length===3 && Object.keys(w.__carpeta).filter(r=>/^Egresos\/.*\.hat$/.test(r)).length===3,'reimportar el mismo paquete no duplica (ni en el teléfono ni en la carpeta)');
  // ---- PDF de "Imprimir" (13 dic): JAT los lee con el mismo lector del PDF de WhatsApp
  // pdf.js de verdad (pdfjs-dist), con el mismo armado de líneas que textoDePDF; la lectura y el guardado son los de JAT
  const dir = process.env.PDFS || require('path').join(__dirname, 'pdf'); // PDF de prueba con el formato de egreso
  if (fs.existsSync(dir + '/a.pdf')) {
    const pdfjs = require('pdfjs-dist/legacy/build/pdf.js');
    w.pdfjsLib = {};
    w.textoDePDF = async (data) => {
      const pdf = await pdfjs.getDocument({ data: new Uint8Array(data) }).promise; let texto = '';
      for (let n = 1; n <= pdf.numPages; n++) {
        const items = (await (await pdf.getPage(n)).getTextContent()).items.map(it => ({ str: it.str, x: it.transform[4], y: Math.round(it.transform[5]) })).sort((a, b) => b.y - a.y || a.x - b.x);
        let lastY = null, line = '';
        for (const it of items) { if (lastY === null || Math.abs(it.y - lastY) <= 2) line += (line ? ' ' : '') + it.str; else { texto += line + '\n'; line = it.str; } lastY = it.y; }
        if (line) texto += line + '\n';
      }
      return { texto, paginas: pdf.numPages };
    };
    w.fetch = async u => ({ arrayBuffer: async () => { const b = fs.readFileSync(dir + '/' + u.split('/').pop()); return b.buffer.slice(b.byteOffset, b.byteOffset + b.length); } });
    w.__jatUltimoLote = null; avisos.length = 0;
    w.JATOneView.recibir(JSON.stringify({ jatOneViewLote: 1, egresos: [], pdfs: [
      { url: 'x/a.pdf', nombre: 'EGR-001-001-101-000025078.pdf', sec: 'EGR-001-001-101-000025078' },
      { url: 'x/b.pdf', nombre: 'EGR-001-001-101-000025079.pdf', sec: 'EGR-001-001-101-000025079' },
      { url: 'x/a.pdf', nombre: 'otro.pdf', sec: 'EGR-001-001-101-000099999' }] }));
    for (let i = 0; i < 60 && !w.__jatUltimoLote; i++) await esperar(250);
    await esperar(1200);
    const g = JSON.parse(w.localStorage.getItem(clave) || '[]');
    const a = g.find(e => e.secuencial === 'EGR-001-001-101-000025078'), b = g.find(e => e.secuencial === 'EGR-001-001-101-000025079');
    ok(a && a.productos.map(p => p.barcode + 'x' + p.expectedQty).join() === '059320241123x2,7501234567890x1', 'PDF 1 leído y guardado: ' + (a ? a.productos.map(p => p.barcode + 'x' + p.expectedQty).join() : 'no está'));
    ok(b && b.productos.map(p => p.barcode + 'x' + p.expectedQty).join() === '2025122409004GDx5', 'PDF 2 leído y guardado (código con letras)');
    console.log('   archivos:', Object.keys(w.__carpeta).filter(r => /^Egresos\//.test(r)).join(' | '));
    ok(Object.keys(w.__carpeta).some(r => /^Egresos\/(EGR-001-001-101-000025079|.+ - 25079)\.hat$/.test(r)), 'cada PDF leído también queda en la carpeta de OneDrive (LOCAL - número)');
    const fin = avisos.find(x => /egreso\(s\) de OneView/.test(x)) || '';
    ok(/el PDF trae otro número/.test(fin), 'si un PDF trae otro número, avisa: ' + fin);
  } else console.log('(sin PDFs de prueba en ' + dir + ': se salta la parte de PDF)');
  console.log(fallas?`\n${fallas} FALLAS`:'\nTodas bien'); process.exit(fallas?1:0);
})();
