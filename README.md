# Cambio Palla

App Android per lo scouting delle partite di pallavolo della propria squadra: si registrano le azioni in diretta dal telefono (giocatore → fondamentale → valutazione) e a fine set e fine gara si ottengono report in PDF da condividere su WhatsApp o qualsiasi altra app.

**[Manuale d'uso](docs/MANUALE.md)**: come si usa, schermata per schermata.

## Funzioni principali

- Rosa della stagione, con numeri di maglia scelti partita per partita
- Stagioni, competizioni, gironi e amichevoli
- Import del calendario da CSV o Excel, anche quello di tutto il girone (si tengono solo le nostre partite)
- Scouting live di battuta, ricezione, attacco, muro, difesa e alzata, con punteggio e rotazioni automatici
- Vibrazione quando un'azione è stata salvata, con un ritmo diverso per punto nostro, punto loro e annullamento
- Libero automatico al posto del centrale in seconda linea, con la possibilità di dire che stavolta non entra
- Come è nato il punto (errore o fallo loro, attacco, ace, muro…) con un tocco dopo "Punto noi" / "Punto loro"
- Rotazione avversaria: si indica dove parte il loro palleggiatore e l'app la segue da sola
- Pannello dei numeri per il time-out: rotazione critica, chi sta regalando punti, ultimi scambi
- Cambi controllati secondo il regolamento: 6 per set, la riserva entra una volta e rientra solo il titolare che ha sostituito (quelli eccezionali si registrano lo stesso, con un avviso)
- Correzioni anche a partita finita: si modifica o elimina qualsiasi azione e si allinea il punteggio al referto
- Report di fine gara (e tra un set e l'altro): tabellino per giocatore, side-out, break-point, resa per rotazione,
  attacco in cambio palla e contrattacco, distribuzione dell'alzata, rotazione avversaria
- Statistiche di stagione: totali, partita dopo partita, filtri per competizione, avversario e giocatore, confronto tra due partite
- Condivisione con il menu Condividi di Android: report in PDF, tabelle in Excel, immagine del risultato
- Tre grafiche tra cui scegliere nelle impostazioni: Giovanile, Campo e Referto, tutte in chiaro e in scuro
- Funziona senza rete: i dati restano sul telefono
- Backup completo su file (telefono, Drive, email) e ripristino

## Scaricare e installare

Ogni versione è nella pagina [Releases](../../releases):

1. Apri la release più recente dal telefono e scarica il file `.apk`.
2. Aprilo: Android chiederà di consentire l'installazione da questa fonte (browser o file manager). Consenti e installa.
3. Per aggiornare, scarica e installa l'APK della nuova versione: i dati restano.

Poi, per i primi passi (stagione, rosa, calendario e la prima partita), segui il [manuale](docs/MANUALE.md).

Requisiti: Android 8.0 o successivo.

## I tuoi dati

Tutto resta sul telefono: niente account, niente invio a terzi. Per non perdere nulla se cambi o rompi il telefono, usa **Backup** (in alto nella schermata principale) dopo le partite e tieni il file su Drive o sul computer. Il backup contiene i dati dei giocatori: condividilo solo con lo staff.

## Sviluppo

App nativa Android in Kotlin con Jetpack Compose. Gli APK si compilano con GitHub Actions; per pubblicare una versione vedi [docs/RILASCIO.md](docs/RILASCIO.md).
