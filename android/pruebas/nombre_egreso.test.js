// Prueba del nombre de archivo de los egresos "LOCAL - número corto" (14 dic 2026).
// Toma nombreArchivoEgreso() de cada página (Personal, Venta y PC) y verifica que las tres den lo mismo.
// Uso: node android/pruebas/nombre_egreso.test.js
const fs = require('fs'), path = require('path');
let fallas = 0;
function ok(c, m) { console.log((c ? 'OK   ' : 'FALLA') + ' ' + m); if (!c) fallas++; }

function cargar(archivo) {
  const html = fs.readFileSync(path.join(__dirname, '../..', archivo), 'utf8');
  const tomar = (inicio) => {
    const i = html.indexOf(inicio); if (i < 0) throw new Error(archivo + ': falta ' + inicio);
    const j = html.indexOf('\n    }\n', i); return html.slice(i, j + 6);
  };
  const codigo = tomar('    function safeFileName(nombre) {') + tomar('    function nombreArchivoEgreso(e) {') +
    '; return { nombreArchivoEgreso, setLista: l => { egresosGuardados = l; } };';
  return new Function('let egresosGuardados = [];\n' + codigo)();
}

const E = (sec, destino, id, extra) => Object.assign({ id, secuencial: sec, bodegaDestino: destino, nombre: sec + '_RICAURTE_A_' + destino }, extra || {});
for (const archivo of ['JAT_Control_Suite_Movil.html', 'JAT_Control_Suite_Venta.html', 'JAT_Control_Suite_PC.html']) {
  console.log('\n== ' + archivo);
  const p = cargar(archivo);
  const a = E('EGR-001-001-101-000025091', 'CCI QUITO', 1);
  ok(p.nombreArchivoEgreso(a) === 'CCI QUITO - 25091', 'EGR-001-001-101-000025091 a CCI QUITO → "CCI QUITO - 25091"');
  ok(p.nombreArchivoEgreso(E('EGR-001-001-101-000025089', 'GUAYAQUIL', 2)) === 'GUAYAQUIL - 25089', 'a GUAYAQUIL → "GUAYAQUIL - 25089"');
  ok(p.nombreArchivoEgreso(E('EGR-001-001-101-000025089', 'Almacén Cuenca/Centro', 3)) === 'ALMACEN CUENCA CENTRO - 25089', 'tildes y "/" se limpian, en mayúsculas');
  ok(p.nombreArchivoEgreso(E('EGR-001-001-101-000025089', '', 4)) === 'EGR-001-001-101-000025089_RICAURTE_A_', 'sin local → el nombre de antes');
  ok(p.nombreArchivoEgreso(E('', 'CCI QUITO', 5, { nombre: 'Mi egreso' })) === 'Mi_egreso', 'sin número → el nombre de antes');
  ok(p.nombreArchivoEgreso(null) === 'Egreso', 'sin egreso → "Egreso"');
  // choque: mismo local y número corto, otra serie
  const viejo = E('EGR-001-001-101-000025091', 'CCI QUITO', 10), nuevo = E('EGR-001-001-102-000025091', 'CCI QUITO', 11);
  p.setLista([viejo, nuevo]);
  ok(p.nombreArchivoEgreso(viejo) === 'CCI QUITO - 25091', 'choque: el primero se queda con "CCI QUITO - 25091"');
  ok(p.nombreArchivoEgreso(nuevo) === 'CCI QUITO - 25091 serie 001-001-102', 'choque: el segundo lleva la serie y no pisa al primero');
  const mismo = E('EGR-001-001-101-000025091', 'CCI QUITO', 12);
  ok(p.nombreArchivoEgreso(mismo) === 'CCI QUITO - 25091', 'mismo número completo (el mismo egreso): mismo nombre, sin serie');
  p.setLista([E('EGR-001-001-101-000025091', 'GUAYAQUIL', 20)]);
  ok(p.nombreArchivoEgreso(E('EGR-001-001-101-000025091', 'CCI QUITO', 21)) === 'CCI QUITO - 25091', 'mismo número a otro local: no hay choque');
  p.setLista([]);
}
console.log(fallas ? `\n${fallas} FALLA(S)` : '\nTodas bien');
process.exit(fallas ? 1 : 0);
