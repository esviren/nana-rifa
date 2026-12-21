/* =========================================================
   RIFAPP · Puente nativo Android (Capacitor)
   Se carga después del script principal. Si la app corre en
   el navegador normal, este archivo no cambia nada.
   ========================================================= */
(function () {
  const Cap = window.Capacitor;
  const NATIVE = !!(Cap && Cap.isNativePlatform && Cap.isNativePlatform());
  if (!NATIVE) return;
  document.documentElement.classList.add('native');

  const P = Cap.Plugins || {};
  const NN = P.NanaNative;
  if (!NN) { console.error('Plugin NanaNative no disponible'); return; }

  const toB64 = blob => new Promise((res, rej) => {
    const r = new FileReader();
    r.onload = () => res(String(r.result).split(',')[1] || '');
    r.onerror = rej;
    r.readAsDataURL(blob);
  });
  const canvasB64 = c => c.toDataURL('image/png').split(',')[1];

  /* ---------- Guardar archivos: galería (imágenes) o Descargas (CSV / respaldos) ---------- */
  window.download = async function (blob, name) {
    try {
      const mime = blob.type || 'application/octet-stream';
      const base64 = await toB64(blob);
      const isImg = mime.startsWith('image/');
      const r = await (isImg ? NN.saveImage({ base64, filename: name, mime }) : NN.saveFile({ base64, filename: name, mime }));
      if (r && r.saved) toast(`✅ Guardado en ${r.folder}`);
    } catch (e) {
      toast('No se pudo guardar el archivo', 'err');
      console.error(e);
    }
  };

  /* ---------- WhatsApp solo texto: directo al chat del número ---------- */
  window.openWa = async function (phone, msg) {
    const n = waNumber(phone);
    if (!n) { toast('Esta persona no tiene WhatsApp registrado', 'err'); return; }
    try {
      const r = await NN.sendWhatsApp({ phone: n, text: msg });
      if (r && r.app === 'url') toast('WhatsApp no está instalado: se abrió el enlace');
    } catch (e) { toast('No se pudo abrir WhatsApp', 'err'); }
  };

  /* ---------- Boleta: directo al chat del número CON la imagen adjunta ---------- */
  window.sendDirect = async function (phone, msg) {
    if (!blCanvas) return;
    const n = waNumber(phone);
    if (!n) { toast('Número de WhatsApp no válido', 'err'); return; }
    toast('📲 Abriendo el chat de WhatsApp…');
    try {
      const r = await NN.sendWhatsApp({ phone: n, text: msg, base64: canvasB64(blCanvas), filename: blName() });
      if (r && r.app === 'url') toast('WhatsApp no está instalado en este celular', 'err');
    } catch (e) {
      toast('No se pudo abrir WhatsApp', 'err');
      console.error(e);
    }
  };

  /* ---------- Imagen + texto directo al chat de un número (ganador, boletas) ---------- */
  window.sendImageWa = async function (phone, msg, canvas, filename) {
    const n = waNumber(phone);
    if (!n) { toast('Número de WhatsApp no válido', 'err'); return; }
    toast('📲 Abriendo el chat de WhatsApp…');
    try {
      const r = await NN.sendWhatsApp({ phone: n, text: msg, base64: canvasB64(canvas), filename });
      if (r && r.app === 'url') toast('WhatsApp no está instalado en este celular', 'err');
    } catch (e) { toast('No se pudo abrir WhatsApp', 'err'); console.error(e); }
  };
  window.shareCanvas = (canvas, filename, text) =>
    NN.share({ base64: canvasB64(canvas), filename, mime: 'image/png', message: text || '', title: 'Compartir' })
      .catch(() => toast('No se pudo compartir', 'err'));

  const nativeShare = (canvas, filename, message, title) =>
    NN.share({ base64: canvasB64(canvas), filename, mime: 'image/png', message: message || '', title: title || 'Compartir' })
      .catch(() => toast('No se pudo compartir', 'err'));

  // Hoja de la boleta: textos y botones para la versión nativa
  const origOpenBoleta = window.openBoleta;
  window.openBoleta = function (n) {
    const p = origOpenBoleta(n);
    const t = current && current.tickets[n];
    if (t && validWa(t.phone)) $('#blSendSub').textContent = `Chat directo con la boleta adjunta · termina en ${lastDigits(t.phone)}`;
    $('#blShare').classList.remove('hidden');
    $('#blNote').textContent = 'Se abre WhatsApp directo en el chat de la persona con la boleta ya adjunta: solo toca Enviar.';
    return p;
  };
  $('#blShare').onclick = () => { if (blCanvas) nativeShare(blCanvas, blName(), boletaMsg(current, blNum), 'Enviar boleta'); };
  $('#blSave').onclick = async () => { if (!blCanvas) return; download(await blFile(), blName()); };

  // Imagen para el estado
  $('#imgShare').onclick = () => { if (imgCanvas) nativeShare(imgCanvas, imgName(), '', 'Compartir imagen'); };

  /* ---------- Barras del sistema según el tema ---------- */
  const SB = P.SystemBars;
  const origApply = window.applyTheme;
  window.applyTheme = function (t) {
    origApply(t);
    try { SB && SB.setStyle({ style: document.documentElement.dataset.theme === 'light' ? 'LIGHT' : 'DARK' }); } catch (e) {}
  };
  try { SB && SB.setStyle({ style: document.documentElement.dataset.theme === 'light' ? 'LIGHT' : 'DARK' }); } catch (e) {}

  /* ---------- Botón "atrás" de Android ---------- */
  const App = P.App;
  if (App && App.addListener) {
    App.addListener('backButton', () => {
      const open = [...document.querySelectorAll('.sheet.open')].pop();
      if (open) {
        if (open.id === 'sheetConfirm') { const c = open.querySelector('[data-cancel]'); c && c.click(); }
        else closeSheet(open.id);
        return;
      }
      if (!$('#view-board').classList.contains('hidden')) { goHome(); return; }
      App.minimizeApp ? App.minimizeApp() : App.exitApp();
    });
  }
})();
