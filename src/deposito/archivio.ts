/** Partite in IndexedDB. Ogni passo è un record: annullare funziona anche dopo aver chiuso il browser. */
import type { Partita } from "../motore/tipi.ts";

export type Passo = { p: Partita; cosa: string; tipo: string };
export type Scheda = { id: string; nome: string; punta: number; aggiornata: number; luogo: string; dove: string; ritratti: string[] };

let base: Promise<IDBDatabase> | null = null;
function apri() {
  return (base ??= new Promise<IDBDatabase>((si, no) => {
    const r = indexedDB.open("compagno-impresa", 1);
    r.onupgradeneeded = () => {
      r.result.createObjectStore("schede", { keyPath: "id" });
      r.result.createObjectStore("passi");
    };
    r.onsuccess = () => { r.result.onversionchange = () => { r.result.close(); base = null; }; si(r.result); };
    r.onerror = () => { base = null; no(r.error); };
    r.onblocked = () => no(new Error("Archivio occupato da un'altra scheda"));
  }));
}
const fine = (t: IDBTransaction) => new Promise<void>((si, no) => { t.oncomplete = () => si(); t.onerror = () => no(t.error); t.onabort = () => no(t.error); });
const chiedi = <T>(r: IDBRequest<T>) => new Promise<T>((si, no) => { r.onsuccess = () => si(r.result); r.onerror = () => no(r.error); });
const tutti = (id: string) => IDBKeyRange.bound([id, 0], [id, Infinity]);

export async function elenco(): Promise<Scheda[]> {
  const db = await apri();
  const s = await chiedi(db.transaction("schede").objectStore("schede").getAll() as IDBRequest<Scheda[]>);
  return s.sort((a, b) => b.aggiornata - a.aggiornata);
}

export async function carica(id: string): Promise<{ primo: number; passi: Passo[]; punta: number } | null> {
  const db = await apri();
  const t = db.transaction(["schede", "passi"]);
  const [s, chiavi, passi] = await Promise.all([
    chiedi(t.objectStore("schede").get(id) as IDBRequest<Scheda | undefined>),
    chiedi(t.objectStore("passi").getAllKeys(tutti(id)) as IDBRequest<IDBValidKey[]>),
    chiedi(t.objectStore("passi").getAll(tutti(id)) as IDBRequest<Passo[]>),
  ]);
  if (!s || !passi.length) return null;
  return { primo: (chiavi[0] as [string, number])[1], passi, punta: s.punta };
}

/** Scrive un passo e toglie, nella stessa transazione, quelli annullati e quelli troppo vecchi. */
export async function scrivi(s: Scheda, passo: Passo | null, minimo: number, massimo: number) {
  const db = await apri();
  const t = db.transaction(["schede", "passi"], "readwrite", { durability: "strict" });
  const passi = t.objectStore("passi");
  if (passo) passi.put(passo, [s.id, s.punta]);
  if (minimo > 0) passi.delete(IDBKeyRange.bound([s.id, 0], [s.id, minimo], false, true));
  passi.delete(IDBKeyRange.bound([s.id, massimo], [s.id, Infinity], true, false));
  t.objectStore("schede").put(s);
  await fine(t);
}

export async function elimina(id: string) {
  const db = await apri();
  const t = db.transaction(["schede", "passi"], "readwrite");
  t.objectStore("schede").delete(id);
  t.objectStore("passi").delete(tutti(id));
  await fine(t);
}
