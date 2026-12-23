import { useSyncExternalStore } from "react";

// La versione nuova già scaricata, in attesa del consenso. È un valore e non un evento: può arrivare prima che l'app sia disegnata.
let pronta: ServiceWorker | null = null;
const lettori = new Set<() => void>();

export function annuncia(w: ServiceWorker) { pronta = w; lettori.forEach((f) => f()); }
export const useVersioneNuova = () => useSyncExternalStore((f) => { lettori.add(f); return () => { lettori.delete(f); }; }, () => pronta);
