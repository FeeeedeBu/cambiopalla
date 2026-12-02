# Cambio Palla

App Android per lo scouting delle partite di pallavolo della propria squadra: si registrano le azioni in diretta dal telefono (giocatore → fondamentale → valutazione) e a fine set e fine gara si ottengono report in PDF da condividere su WhatsApp o qualsiasi altra app.

> Progetto in fase di sviluppo: l'app non è ancora disponibile.

## Funzioni principali

- Rosa della stagione, con numeri di maglia scelti partita per partita
- Stagioni, competizioni, gironi e amichevoli
- Scouting live di battuta, ricezione, attacco, muro, difesa e alzata, con punteggio e rotazioni automatici
- Report di fine set, fine gara, giocatore, girone e stagione
- Condivisione dei PDF con il menu Condividi di Android
- Funziona senza rete: i dati restano sul telefono

## Scaricare e installare

Quando sarà pronta, ogni versione sarà nella pagina [Releases](../../releases):

1. Apri la release più recente dal telefono e scarica il file `.apk`.
2. Aprilo: Android chiederà di consentire l'installazione da questa fonte (browser o file manager). Consenti e installa.
3. Per aggiornare, scarica e installa l'APK della nuova versione: i dati restano.

Requisiti: Android 8.0 o successivo.

## Sviluppo

App nativa Android in Kotlin con Jetpack Compose. Gli APK si compilano con GitHub Actions; per pubblicare una versione vedi [docs/RILASCIO.md](docs/RILASCIO.md).
