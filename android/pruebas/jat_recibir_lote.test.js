// Prueba: JAT (Personal o Venta) recibe el paquete de egresos LISTO de OneView y los guarda sin duplicar.
// Uso: NODE_PATH=<jsdom>/node_modules node android/pruebas/jat_recibir_lote.test.js JAT_Control_Suite_Movil.html  (Venta: cambiar la clave a jatv_oneliv_egresos)
const fs=require('fs'),{JSDOM,VirtualConsole}=require('jsdom');
const p=process.argv[2];
const vc=new VirtualConsole();
const dom=new JSDOM(fs.readFileSync(p,'utf8'),{runScripts:'dangerously',pretendToBeVisual:true,url:'https://x.test/',virtualConsole:vc});
const w=dom.window;
const esperar=ms=>new Promise(r=>setTimeout(r,ms));
const eg=(sec,o,d,prods)=>({jatOneView:1,meta:{secuencial:sec,fechaComprobante:'12/12/2026',bodegaOrigen:o,bodegaDestino:d,totalDocumento:prods.reduce((s,x)=>s+x[2],0)},productos:prods.map(x=>({codigo:x[0],producto:x[1],unidad:'UNIDAD',bodega:o,cantidad:x[2]})),totalLeido:0});
const lote={jatOneViewLote:1,egresos:[eg('EGR-005-001-101-000008327','MONAY SHOPPING','RICAURTE',[['059320241123','CAO15D3 PARLANTE AMPLIFICADO',1]]),
  eg('EGR-007-001-101-000007503','MUSICALES','RICAURTE',[['7501234567890','GUITARRA ACUSTICA NEGRA',2],['2025122409004GD','CABLE PLUG 3M',5]]),eg('EGR-9-12345','X','Y',[['888888888888','RARO',1]])]};
const leer=()=>JSON.parse(w.localStorage.getItem('oneliv_egresos')||'[]').filter(e=>/008327|007503/.test(e.secuencial||''));
(async()=>{
  await esperar(2500);
  const alerts=[]; const sa=w.showAlert; w.showAlert=(m,t)=>{alerts.push(t+': '+m);};
  console.log('recibir =', w.JATOneView.recibir(JSON.stringify(lote)));
  await esperar(1500);
  let g=leer();
  console.log('guardados:',g.length,'|',g.map(e=>e.secuencial+' '+e.bodegaOrigen+'→'+e.bodegaDestino+' '+e.productos.map(p=>p.barcode+'x'+p.expectedQty).join(',')).join(' ;; '));
  console.log('en pantalla Inicio:', /008327/.test(w.document.body.textContent), /007503/.test(w.document.body.textContent), 'snapshot:', w.localStorage.getItem('hat_last_local_snapshot'));console.log('aviso:',alerts[alerts.length-1]);
  w.JATOneView.recibir(JSON.stringify(lote)); await esperar(1500);
  console.log('reimportar: siguen',leer().length,'(no se duplican)');
  process.exit(0);
})();
