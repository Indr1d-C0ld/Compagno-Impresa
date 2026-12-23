// Apre l'app in un Chromium senza finestra e recita sempre la stessa partita. La usano scatta.mjs e controlla.mjs.
import { spawn } from "node:child_process";
import { createServer } from "node:http";
import { mkdtemp, readFile, rm } from "node:fs/promises";
import { tmpdir } from "node:os";
import { dirname, extname, join, normalize } from "node:path";
import { fileURLToPath } from "node:url";

export const qui = dirname(fileURLToPath(import.meta.url));
export const attesa = (ms) => new Promise((r) => setTimeout(r, ms));
// Dadi finti: le immagini non cambiano da sole.
const DADI = "{let s=20261222;const g=()=>{s=(Math.imul(s,1664525)+1013904223)>>>0;return s};crypto.getRandomValues=(a)=>{for(let i=0;i<a.length;i++)a[i]=a.BYTES_PER_ELEMENT===1?(g()>>>13)%252:g();return a}}addEventListener('securitypolicyviolation',(e)=>(window.vietati??=[]).push(e.violatedDirective+' '+e.blockedURI));";

const TIPI = { ".html": "text/html; charset=utf-8", ".js": "text/javascript", ".css": "text/css", ".json": "application/json", ".webmanifest": "application/manifest+json", ".png": "image/png", ".svg": "image/svg+xml", ".woff": "font/woff", ".woff2": "font/woff2" };

/** Serve dist/ come farà Apache, con le stesse regole di sicurezza: si leggono dal suo file, così le prove non se ne discostano. */
async function servi(porta) {
  const regole = (await readFile(join(qui, "../deploy/apache-compagno.conf"), "utf8")).match(/Content-Security-Policy "([^"]+)"/)[1];
  const server = createServer(async (q, a) => {
    const via = normalize(decodeURIComponent(new URL(q.url, "http://x").pathname)).replace(/\/$/, "/index.html");
    const corpo = await readFile(join(qui, "../dist", via)).catch(() => null);
    a.writeHead(corpo ? 200 : 404, { "Content-Type": TIPI[extname(via)] ?? "application/octet-stream", "Content-Security-Policy": regole, "X-Content-Type-Options": "nosniff", "Cache-Control": "no-cache" }).end(corpo ?? "");
  });
  await new Promise((ok, no) => server.once("error", no).listen(porta, "127.0.0.1", ok));
  return () => { server.close(); server.closeAllConnections(); };
}

/**
 * Dà a `lavoro` una funzione che apre schermi separati, ognuno con i suoi salvataggi; alla fine chiude tutto.
 * Con la variabile SITO si prova un sito già pubblicato invece della build locale.
 * Ogni densità ha il suo Chromium: quella emulata impagina in pixel CSS, un telefono vero in pixel fisici, e qui i mezzi pixel contano.
 */
export async function regia(lavoro, porta = 5197, spia = 9377) {
  const profilo = await mkdtemp(join(tmpdir(), "foto-"));
  const sito = process.env.SITO ?? `http://127.0.0.1:${porta}/`;
  const spegni = process.env.SITO ? () => {} : await servi(porta);
  const processi = [];
  const browser = new Map(), prese = [];

  async function apri(dpr) {
    const p = spia + browser.size;
    processi.push(spawn(process.env.CHROMIUM ?? "chromium", ["--headless=new", "--no-first-run", "--hide-scrollbars", `--force-device-scale-factor=${dpr}`, `--remote-debugging-port=${p}`, `--user-data-dir=${join(profilo, String(p))}`, "about:blank"], { stdio: "ignore", detached: true }));
    let v;
    for (let k = 0; k < 100 && !v; k++) { await attesa(300); v = await fetch(`http://127.0.0.1:${p}/json/version`).then((r) => r.json()).catch(() => null); }
    if (!v) throw new Error("Chromium non risponde");
    const ws = new WebSocket(v.webSocketDebuggerUrl);
    await new Promise((r) => ws.addEventListener("open", r, { once: true }));
    prese.push(ws);
    let n = 0;
    const attese = new Map(), guai = new Map();
    ws.addEventListener("message", (m) => {
      const d = JSON.parse(m.data);
      if (attese.has(d.id)) { attese.get(d.id)(d); attese.delete(d.id); }
      if (d.method === "Runtime.exceptionThrown") guai.get(d.sessionId)?.push(d.params.exceptionDetails.exception?.description ?? d.params.exceptionDetails.text);
    });
    return { guai, manda: (method, params = {}, sessionId) => new Promise((ok, no) => { const id = ++n; attese.set(id, (d) => (d.error ? no(new Error(`${method}: ${d.error.message}`)) : ok(d.result))); ws.send(JSON.stringify({ id, method, params, sessionId })); }) };
  }

  const schermo = async (width, height, dpr, mobile = false) => {
    if (!browser.has(dpr)) browser.set(dpr, apri(dpr));
    const { manda, guai } = await browser.get(dpr);
    const { browserContextId } = await manda("Target.createBrowserContext");
    const { targetId } = await manda("Target.createTarget", { url: "about:blank", browserContextId });
    const { sessionId } = await manda("Target.attachToTarget", { targetId, flatten: true });
    const errori = [];
    guai.set(sessionId, errori);
    const cdp = (m, p) => manda(m, p, sessionId);
    const js = async (expression) => { const r = await cdp("Runtime.evaluate", { expression, awaitPromise: true, returnByValue: true }); if (r.exceptionDetails) throw new Error(r.exceptionDetails.exception?.description ?? expression); return r.result.value; };
    const misura = (w, h, m = false) => cdp("Emulation.setDeviceMetricsOverride", { width: w, height: h, deviceScaleFactor: 0, mobile: m });
    const foto = async () => Buffer.from((await cdp("Page.captureScreenshot", { format: "png" })).data, "base64");
    const tocca = async (...testi) => { for (const t of testi) { const ok = await js(`(async()=>{const R=[...document.querySelectorAll('dialog[open]')].at(-1)||document;const b=[...R.querySelectorAll('button')].find(b=>!b.disabled&&(b.textContent+' '+b.title+' '+(b.getAttribute('aria-label')||'')).includes(${JSON.stringify(t)}));if(!b)return false;b.click();await new Promise(r=>setTimeout(r,650));return true})()`); if (!ok) throw new Error(`Bottone assente: ${t}`); } };
    const scrivi = (testi) => js(`(async()=>{const T=${JSON.stringify(testi)};for(const [nome,v] of T){const el=[...document.querySelectorAll('.campo')].find(c=>c.innerText.trim()===nome&&!c.dataset.fatto)?.querySelector('input,textarea');if(!el)throw Error('campo '+nome);el.closest('.campo').dataset.fatto=1;const p=el.tagName==='TEXTAREA'?HTMLTextAreaElement.prototype:HTMLInputElement.prototype;Object.getOwnPropertyDescriptor(p,'value').set.call(el,v);el.dispatchEvent(new Event('input',{bubbles:true}));await new Promise(r=>setTimeout(r,60));el.dispatchEvent(new FocusEvent('focusout',{bubbles:true}));await new Promise(r=>setTimeout(r,60));}})()`);
    await cdp("Page.enable");
    await cdp("Runtime.enable");
    await cdp("Page.addScriptToEvaluateOnNewDocument", { source: DADI });
    await misura(width, height, mobile);
    let pronta = false;
    await cdp("Page.navigate", { url: sito });
    // Fino a un minuto: se il computer è carico ci vuole pazienza, se è libero si parte subito.
    for (let k = 0; k < 200 && !pronta; k++) {
      await attesa(300);
      pronta = await js("!!document.querySelector('.soglia .tasto') && document.fonts.status === 'loaded'").catch(() => false);
    }
    if (!pronta) throw new Error("L'app non parte");
    await attesa(400);
    return { cdp, js, misura, foto, tocca, scrivi, errori };
  };

  try {
    return await lavoro(schermo, spegni);
  } finally {
    spegni();
    for (const ws of prese) ws.close();
    for (const p of processi) try { process.kill(-p.pid); } catch { /* già chiuso */ }
    await attesa(500);
    await rm(profilo, { recursive: true, force: true });
  }
}

/** Una campagna dall'inizio alla città. `quando(nome)` è chiamata a ogni schermata; `stretto` dice se adesso si vede la guida da telefono. */
export async function recita({ js, tocca, scrivi }, quando, stretto = () => false) {
  await quando("soglia");
  await tocca("Nuova campagna", "Compagnia");
  await quando("compagnia");
  await tocca("Campagna", "Tira 2 dadi", "Tira un dado");
  await scrivi([["Nome", "Karvax il Livido"]]);
  await quando("signore");
  await js("document.querySelectorAll('.tappe button')[3].click()");
  await attesa(400);
  await scrivi([["Titolo", "La corona di Karvax"], ["Obiettivo", "Ritrovare la corona nella sala centrale e tornare alle scale."], ["Ricompensa", "300 monete a testa"], ["Titolo", "Il fabbro scomparso"]]);
  await quando("impresa");
  await tocca("Avanti: Mazzo", "Quante in più", "Sala centrale", "Prima stanza", "Seconda stanza");
  await quando("mazzo");
  await tocca("Avanti: Tabellone", "Distribuisci tu");
  await quando("tabellone");

  await tocca("Si entra");
  await quando("inizio");
  await tocca("Muove di", "Togli 3", "Apre una stanza");
  await quando("porta");
  await js("document.querySelector('.guida-colonna .tabellone button.si').click()");
  await attesa(500);
  await tocca("Mostri", "Orco");
  await tocca("Mostri", "Goblin");
  await tocca("Mobili", "Forziere");
  await quando("stanza");
  await tocca("Corridoio", "Fatto, si riprende");
  await quando("turno");
  await tocca("Attacca", "Orco");
  await quando("sfida");
  await tocca("tira 3 dadi", "difesa");
  await quando("duello");
  await tocca("tinua", "Fine turno");
  await quando("mostri");
  await js("(async()=>{for(let k=0;k<8;k++){const b=[...document.querySelectorAll('.guida-colonna button')].find(b=>/Passa oltre|Avanti/.test(b.textContent));if(!b)break;b.click();await new Promise(r=>setTimeout(r,500))}})()");
  await quando("nano");
  await tocca("Regole e carte", "Mobili");
  await js("document.querySelector('dialog[open] details summary').click()");
  await quando("regole");
  await tocca("Chiudi", "Opzioni");
  await quando("opzioni");
  await tocca("Chiudi");
  if (stretto()) { await tocca("Mappa"); await quando("mappa"); await tocca("Diario"); await quando("diario"); await tocca("Guida"); }
  await js("document.querySelector('.compagnia .eroe').click()");
  await attesa(300);
  await quando("scheda");
  await tocca("Chiudi", "Impresa finita", "Compiuta");
  await js("(async()=>{const el=document.querySelector('.quanto');Object.getOwnPropertyDescriptor(HTMLInputElement.prototype,'value').set.call(el,'300');el.dispatchEvent(new Event('input',{bubbles:true}));await new Promise(r=>setTimeout(r,100))})()");
  await quando("vittoria");
  await tocca("300 a testa", "Si torna in città");
  await quando("bottega");
  await tocca("Abilità");
  await quando("citta");
}
