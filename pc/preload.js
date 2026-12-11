// Puente seguro entre el programa (página) y la carpeta de trabajo en el disco.
const { contextBridge, ipcRenderer } = require('electron');

contextBridge.exposeInMainWorld('jatPC', {
  version: () => process.versions.electron,
  carpetaInfo: () => ipcRenderer.invoke('carpeta:info'),
  elegirCarpeta: () => ipcRenderer.invoke('carpeta:elegir'),
  abrirCarpeta: () => ipcRenderer.invoke('carpeta:abrir'),
  tipo: (rel) => ipcRenderer.invoke('fs:tipo', rel),
  mkdir: (rel) => ipcRenderer.invoke('fs:mkdir', rel),
  listar: (rel) => ipcRenderer.invoke('fs:listar', rel),
  leer: (rel) => ipcRenderer.invoke('fs:leer', rel),
  escribir: (rel, datos) => ipcRenderer.invoke('fs:escribir', rel, datos),
  borrar: (rel, recursivo) => ipcRenderer.invoke('fs:borrar', rel, recursivo),
  // Impresoras (8 dic 2026): lista e imprimir directo en la impresora elegida
  impresoras: () => ipcRenderer.invoke('imp:lista'),
  imprimirDirecto: (html, o) => ipcRenderer.invoke('imp:imprimir', html, o),
  // PDF de la revisión (11 dic 2026)
  guardarPDF: (html, nombre) => ipcRenderer.invoke('pdf:guardar', html, nombre),
  // Registro de fallas (11 dic 2026)
  registrarFalla: (origen, detalle) => ipcRenderer.send('app:registrarFalla', String(origen || ''), String(detalle || '')),
  // Actualización (7 dic 2026)
  versionApp: () => ipcRenderer.invoke('app:version'),
  buscarActualizacion: () => ipcRenderer.invoke('app:buscarActualizacion'),
  instalarActualizacion: () => ipcRenderer.invoke('app:instalarActualizacion'),
  alProgresoActualizacion: (fn) => {
    ipcRenderer.removeAllListeners('app:progresoActualizacion');
    ipcRenderer.on('app:progresoActualizacion', (_e, datos) => fn(datos));
  }
});
