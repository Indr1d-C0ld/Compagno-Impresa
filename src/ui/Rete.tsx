import { Component, type ReactNode } from "react";
import { annulla, chiudi, esporta } from "../deposito/negozio.ts";
import { Tasto } from "./pezzi.tsx";

/** Se una schermata si rompe la partita è salva: si torna indietro di un passo invece di restare al buio. */
export class Rete extends Component<{ passo: unknown; children: ReactNode }, { errore: string | null; passo: unknown }> {
  state = { errore: null as string | null, passo: this.props.passo };
  static getDerivedStateFromError(e: unknown) { return { errore: e instanceof Error ? e.message : String(e) }; }
  static getDerivedStateFromProps(p: { passo: unknown }, s: { errore: string | null; passo: unknown }) { return p.passo !== s.passo ? { errore: null, passo: p.passo } : null; }
  render() {
    if (!this.state.errore) return this.props.children;
    return (
      <section className="carta pila" role="alert">
        <h1>Qualcosa si è inceppato</h1>
        <p>La partita è salvata fino all'ultimo passo. Tornate indietro di uno e riprovate per un'altra strada.</p>
        <Tasto tono="oro" icona="annulla" largo onClick={annulla}>Annulla l'ultimo passo</Tasto>
        <div className="azioni"><Tasto onClick={() => location.reload()}>Ricarica l'app</Tasto><Tasto onClick={() => void esporta()}>Esporta la partita</Tasto><Tasto onClick={chiudi}>Alla soglia</Tasto></div>
        <small>{this.state.errore}</small>
      </section>
    );
  }
}
