# Manuale di Cambio Palla

Cambio Palla serve a fare lo scouting delle partite della tua squadra dal telefono, in panchina o in tribuna. Per ogni tocco registri chi lo ha fatto e come è andato. Punteggio, rotazioni e statistiche li calcola l'app, e a fine set o a fine partita hai un report da condividere con lo staff.

Le schermate di questo manuale vengono da una squadra di prova: nomi e numeri sono inventati. Quasi tutte usano la grafica di partenza, Giovanile; le altre due sono nel [capitolo 11](#11-impostazioni).

**Indice**

1. [Installare e aggiornare](#1-installare-e-aggiornare)
2. [La schermata principale](#2-la-schermata-principale)
3. [Stagione e rosa](#3-stagione-e-rosa)
4. [Competizioni e calendario](#4-competizioni-e-calendario)
5. [Prima della partita: i convocati](#5-prima-della-partita-i-convocati)
6. [Lo scouting live](#6-lo-scouting-live)
7. [Correggere](#7-correggere)
8. [Fine partita e report](#8-fine-partita-e-report)
9. [Statistiche di stagione](#9-statistiche-di-stagione)
10. [Backup e ripristino](#10-backup-e-ripristino)
11. [Impostazioni](#11-impostazioni)
12. [I simboli di valutazione](#12-i-simboli-di-valutazione)
13. [Parole e numeri del report](#13-parole-e-numeri-del-report)

## 1. Installare e aggiornare

Cambio Palla non è sul Play Store: si scarica dalla pagina [Releases](https://github.com/FeeeedeBu/cambiopalla/releases) del progetto.

1. Dal telefono apri la release più recente e scarica il file `CambioPalla-x.y.z.apk`.
2. Aprilo. La prima volta Android chiede di consentire l'installazione di app dal browser o dal file manager: consenti e installa.
3. Per aggiornare scarica l'APK della versione nuova e installalo sopra quella vecchia. I dati restano.

Serve Android 8.0 o successivo. L'app funziona senza rete e i dati restano sul telefono: niente account, niente invio a terzi.

## 2. La schermata principale

<img src="img/home.png" width="260" alt="Schermata principale">

Da qui arrivi a tutto:

- **Stagione**: la stagione in uso. Toccala per cambiarla o crearne una nuova.
- **Rosa**: i giocatori della stagione.
- **Prossima partita**: la prima da giocare. Toccala per aprire il calendario.
- **Statistiche**: la stagione in numeri (vedi [capitolo 9](#9-statistiche-di-stagione)).
- **Inizia scouting** o **Riprendi scouting**: porta dritto alla partita di oggi o a quella in corso.
- In alto **Backup** (vedi [capitolo 10](#10-backup-e-ripristino)) e l'ingranaggio delle **Impostazioni**.

## 3. Stagione e rosa

Ogni stagione ha la sua rosa e il suo calendario: a settembre crei la stagione nuova e ricominci da zero, senza perdere le vecchie. Dalla schermata **Stagioni** puoi crearne una, sceglierla come corrente, rinominarla o eliminarla.

<img src="img/rosa.png" width="260" alt="Rosa"> <img src="img/giocatore.png" width="260" alt="Scheda giocatore">

Nella **Rosa** aggiungi i giocatori con **Aggiungi**. Per ognuno servono almeno cognome e ruolo (palleggiatore, opposto, schiacciatore, centrale, libero). Il **numero abituale** viene proposto nelle convocazioni, ma lo puoi cambiare partita per partita. Lo **stato** (disponibile, infortunio, fuori squadra) decide chi viene proposto tra i convocati.

Se un giocatore lascia la squadra, mettilo **Fuori squadra** invece di eliminarlo: le sue statistiche restano. Due giocatori possono avere lo stesso numero abituale; in partita però i numeri devono essere diversi.

## 4. Competizioni e calendario

Ogni partita appartiene a una competizione: prima crei il campionato (e le coppe, i tornei, le amichevoli), poi le partite.

<img src="img/competizione.png" width="260" alt="Competizione">

Nella scheda della **Competizione** scegli:

- **Tipo**: campionato, coppa, torneo o amichevoli.
- **Partite ufficiali**: se lo spegni (per esempio per le amichevoli), nelle statistiche puoi escluderle con il filtro "Solo ufficiali".
- **Formato delle partite**: al meglio dei 5, al meglio dei 3 o set fissi, con i punti del set e del tie-break. Si può cambiare sulla singola partita.
- **Convocati**: il massimo del regolamento e quanti liberi. L'app li controlla quando prepari la lista.
- **Fasi o gironi**: per esempio Andata e Ritorno, Girone A, Play-off.

<img src="img/calendario.png" width="260" alt="Calendario"> <img src="img/partita.png" width="260" alt="Scheda partita">

Nel **Calendario** le partite sono divise in "Da giocare" e "Giocate", con il risultato. Con **Partita** ne aggiungi una: competizione e fase, avversario, data e ora, casa o trasferta, palestra, giornata. Lo **stato** (da giocare, rinviata, giocata) si aggiorna da solo quando fai lo scouting: in corso dal primo set, giocata a fine partita.

### Importare il calendario da un file

Se hai il calendario in un file CSV o Excel (`.xlsx`), per esempio quello del girone pubblicato dalla federazione, tocca **Importa** in alto nel calendario e scegli il file.

<img src="img/importa.png" width="260" alt="Anteprima dell'import">

Il file deve avere una riga d'intestazione e una riga per partita, con almeno la data e le squadre: "Squadra casa" e "Ospite", oppure "Avversario". Ora, palestra e giornata, se ci sono, vengono riconosciute da sole. Le ore possono essere scritte 18:30, 18.30 o come orario di Excel.

Prima di importare vedi l'anteprima:

- **La nostra squadra**: se il file è di tutto il girone, l'app indovina qual è la tua (il nome che compare in più partite). Se sbaglia, toccalo e scegli quello giusto: le partite delle altre squadre restano fuori.
- **Dove metterle**: la competizione e la fase in cui finiscono le partite.
- Le partite **già in calendario** (stessa data e stesso avversario) non sono selezionate, per non averle doppie.
- Quelle con un **problema** (data che non esiste, squadra mancante) non si possono importare; l'avviso dice quale riga del file guardare.
- Quelle con un **avviso** (per esempio l'ora mancante) si importano, ma poi vanno sistemate a mano: una partita senza ora entra alle 00:00.

Tocca **Importa N partite** e le ritrovi nel calendario.

## 5. Prima della partita: i convocati

<img src="img/convocazioni.png" width="260" alt="Convocati">

Dalla scheda della partita tocca **Prepara** (o **Modifica** accanto a "Convocati"). L'app propone i convocati e i numeri della partita più vicina, oppure tutti i disponibili con il numero abituale: controlla e salva.

- Spunta chi è convocato e correggi il **numero di maglia** di questa partita.
- Segna con **Libero** chi gioca da libero oggi.
- In alto vedi quanti ne hai convocati rispetto al massimo del regolamento.
- **Tutti i disponibili** e **Nessuno** selezionano o tolgono tutti in un colpo.

Senza convocati con il numero di maglia lo scouting non parte.

## 6. Lo scouting live

### La formazione di partenza

<img src="img/formazione.png" width="260" alt="Formazione di partenza">

Tocca **Inizia scouting** nella scheda della partita. Per ogni set:

1. Tocca ogni zona e scegli chi parte lì. In zona 1 c'è chi batte.
2. Scegli il **libero** (se ne hai due convocati).
3. **Rotazione avversaria**, facoltativa: in che zona parte il loro palleggiatore. Se non lo sai, lascia "Non so": puoi indicarlo anche durante il set.
4. **Primo servizio**: battiamo noi o battono loro.
5. Tocca **Inizia**.

Dal secondo set l'app propone la formazione di partenza del set prima: basta cambiare le zone che servono.

### La schermata live

<img src="img/live.png" width="260" alt="Scouting live">

Dall'alto in basso (con le grafiche Campo e Referto cambiano tabellone e campo, ma i comandi sono gli stessi e negli stessi posti):

- Il **tabellone**: il pallino indica chi batte.
- La riga della rotazione: **P3 al servizio** è la nostra rotazione (P1–P6 è la zona del palleggiatore) e se battiamo o riceviamo. A destra **Avv P…** è la loro rotazione.
- Il **campo**: i giocatori nelle loro zone, con la rete in alto. Chi batte è in giallo. Sotto ci sono i giocatori in panchina e la casella del libero.
- I **fondamentali**: Batt, Ric, Att, Muro, Dif, Alz.
- Le **valutazioni**, con il significato di ogni simbolo per il fondamentale scelto.
- **Ultima**: l'ultima azione registrata, per controllare al volo.
- **Cambio**, **Timeout**, **Numeri** e **Correzioni**.
- **Annulla**, **Punto noi** e **Punto loro**, in basso dove arriva il pollice.

### Registrare un'azione

Tocca un giocatore, poi la valutazione. Il fondamentale è già proposto in base al momento dello scambio: battuta a inizio scambio se battiamo noi, ricezione se battono loro, attacco dopo una ricezione, una difesa o un'alzata, difesa dopo una battuta, un attacco o un muro. Se è un altro, toccalo prima della valutazione. Quando battiamo noi chi batte è già selezionato: basta la valutazione.

Alcune valutazioni chiudono lo scambio da sole, e il punto va a chi spetta:

- **#** in battuta (ace), in attacco o a muro: **punto nostro**;
- **=** (errore) in qualsiasi fondamentale, **/** in attacco (murato) e **/** a muro (invasione): **punto loro**.

Per tutto il resto lo scambio continua: registri il tocco successivo, oppure chiudi con **Punto noi** o **Punto loro** quando il punto nasce da qualcosa che non hai registrato (un errore loro, un pallonetto non visto…). Punteggio, servizio e rotazioni avanzano da soli.

I significati di tutti i simboli sono nel [capitolo 12](#12-i-simboli-di-valutazione).

### La vibrazione

Quando un'azione è stata salvata il telefono vibra, così sai che il tocco ha avuto effetto senza guardare lo schermo:

| Che cosa è successo | Vibrazione |
| --- | --- |
| Azione con lo scambio che continua, cambio, time-out, libero | un colpo breve |
| Punto nostro | due colpi |
| Punto loro | un colpo lungo |
| **Annulla** | tre colpi rapidi |

Il punto vibra allo stesso modo se lo segni con **Punto noi** e **Punto loro** o se arriva da una valutazione, per esempio un ace. Scegliere un giocatore o un fondamentale non fa vibrare: non è ancora registrato niente. Nelle [impostazioni](#11-impostazioni) puoi provare i ritmi e spegnere la vibrazione.

### Come è nato il punto

<img src="img/causa.png" width="260" alt="Come è nato il punto">

Dopo **Punto noi** o **Punto loro** compare la riga **Come è nato il punto?** con le sole cause possibili in quel momento: errore in battuta o in attacco, fallo, attacco, ace, muro. Un tocco e il report saprà distinguere i punti regalati da quelli guadagnati. Se non lo sai tocca **Salta**: la riga sparisce da sola dopo 10 secondi.

### Il libero

Il libero entra da solo al posto del centrale quando va in seconda linea, tranne quando il centrale è al servizio. La casella in basso a destra del campo dice **Libero: entra** o **Libero: fuori**.

Ci sono casi in cui il libero non entra. Tocca la casella: scegli quale libero entra per i centrali, oppure **Il libero non entra** e i centrali restano in campo. La scelta vale da quel momento finché non la cambi, si vede nella lista delle azioni e si annulla come le altre.

### Cambi e time-out

- **Cambio** (con il conteggio, per esempio "Cambio 2/6"): scegli chi esce e chi entra. L'app segue il regolamento: 6 cambi per set, la riserva entra una volta e il titolare rientra solo al suo posto. Un cambio fuori regola (un infortunio, un campionato con regole diverse) lo puoi registrare lo stesso con **Registra comunque**.
- **Timeout** (con il conteggio "noi–loro"; in Campo e Referto il conteggio è nelle lucine del tabellone): scegli se è nostro o loro. Dopo il time-out si apre da solo il pannello dei numeri.

### I numeri per il time-out

<img src="img/numeri.png" width="260" alt="Pannello dei numeri">

**Numeri** apre un riepilogo da leggere in 30 secondi, del set o della partita:

- **Punti fatti** (da attacco, muro, ace) e **punti regalati** (nostri errori);
- **Ultimi punti**: la sequenza degli ultimi 10, N nostro e L loro;
- **Side-out** e **break-point**;
- **Rotazioni**: side-out, break e saldo di ogni rotazione, con evidenziata quella che rende meno;
- **Attenzione**: chi sta regalando più punti, e con quale fondamentale.

### La rotazione avversaria

Tocca **Avv ?** (o **Avv P…**) per dire in che zona è adesso il loro palleggiatore. Da lì l'app lo segue da sola a ogni loro cambio palla. Il report incrocia poi la nostra rotazione con la loro.

### Annullare e chiudere il set

**Annulla** toglie l'ultima azione o l'ultimo punto, e punteggio e rotazioni tornano indietro. Per errori più vecchi usa le **Correzioni** (capitolo 7).

Quando un set arriva alla fine l'app chiede se chiuderlo (**Chiudi set**) o se l'ultimo punto era sbagliato (**Annulla ultimo punto**), poi passa alla formazione del set dopo. A fine partita arrivi alla schermata del risultato (capitolo 8). Puoi uscire dallo scouting quando vuoi con la freccia indietro e riprenderlo dalla schermata principale.

## 7. Correggere

<img src="img/correzioni.png" width="260" alt="Correzioni">

**Correzioni** (nello scouting live) e **Correggi** accanto a ogni set (a partita finita) aprono tutte le azioni del set, dalla più recente.

- Tocca un'azione per **modificarla** (giocatore, fondamentale, valutazione) o **eliminarla**. Punteggio, rotazioni e statistiche si ricalcolano.
- Su un punto senza azione puoi indicare la causa, o spostarlo all'altra squadra con **Era loro: dai a loro** / **Era nostro: dai a noi**.
- **Correggi punteggio**, in alto, serve ad allinearti al referto quando il punteggio non torna. Se hai solo dimenticato uno scambio, usa invece Punto noi o Punto loro: servizio e rotazione seguono da soli.

## 8. Fine partita e report

<img src="img/finita.png" width="260" alt="Partita finita">

A fine partita vedi il risultato con i parziali. **Correggi** accanto a un set apre le sue azioni; **Report e condivisione** apre il report. Lo trovi anche più tardi dalla scheda della partita con **Risultato dello scouting**.

<img src="img/report.png" width="260" alt="Report partita"> <img src="img/report-giocatori.png" width="260" alt="Tabellino giocatori">

Il report contiene:

- **Andamento dei set**: lo scarto punto per punto. Sopra la linea siamo avanti noi, sotto gli avversari; le fasce colorate sono la serie di punti di fila più lunga di ogni squadra, la T è un time-out.
- **Parziali** e **Squadra**: side-out, break-point, ricezione, attacco, battuta, muri.
- **Da dove arrivano i punti**: attacco, muro, ace, errori loro e nostri errori.
- **Attacco per situazione**: efficienza in cambio palla e in contrattacco, per qualità della ricezione e dell'alzata, in prima e seconda linea.
- **Distribuzione dell'alzata**: a chi va la palla nelle varie situazioni e con che efficienza.
- **Per rotazione** e, se l'hai indicata, **rotazione avversaria** incrociata con la nostra.
- **Giocatori**: il tabellino con cognome e nome, set giocati, punti, errori e i numeri di ogni fondamentale. Se è più largo dello schermo scorre di lato.

Il report si può aprire anche tra un set e l'altro, durante la partita.

### Condividere

<img src="img/condividi.png" width="260" alt="Menu Condividi"> <img src="img/immagine-risultato.png" width="260" alt="Immagine del risultato">

**Condividi** in alto propone tre formati, poi apre il menu Condividi di Android (WhatsApp, Telegram, email, Drive…):

- **Report PDF**: il report completo, da leggere o stampare.
- **Tabelle Excel**: tutti i numeri, un foglio per sezione, per rifare conti e grafici.
- **Immagine del risultato**: risultato e parziali in un quadrato, per il gruppo della squadra o i social.

### Report in orizzontale

<img src="img/orizzontale.png" width="540" alt="Statistiche in orizzontale">

Report e statistiche si leggono anche con il telefono girato: le tabelle mostrano tutte le colonne e i grafici sono più larghi. Il resto dell'app, scouting live compreso, resta sempre in verticale. Se sul telefono la rotazione automatica è bloccata, resta bloccata anche qui.

La barra in alto si nasconde quando scorri verso il basso e torna appena scorri verso l'alto.

## 9. Statistiche di stagione

<img src="img/statistiche.png" width="260" alt="Statistiche di stagione"> <img src="img/confronto.png" width="260" alt="Confronto tra due partite">

**Statistiche** nella schermata principale mette insieme tutte le partite con lo scouting:

- **Stagione**: vinte e perse, la tabella e il grafico **Partita dopo partita** (side-out, break-point, ricezione positiva, attacco), i totali di squadra e dei giocatori.
- Filtri: **competizione** (tutte, solo ufficiali o una sola), **avversario** (i precedenti contro una squadra) e **andamento di un giocatore**.
- **Confronto**: scegli due partite (A e B) e le vedi una accanto all'altra, numero per numero.

Con **Condividi** le esporti in PDF o in Excel.

## 10. Backup e ripristino

<img src="img/backup.png" width="260" alt="Backup">

I dati restano solo sul telefono: se si rompe o lo cambi, senza un backup li perdi. Fanne uno dopo ogni partita.

- **Salva backup su file**: un file con stagioni, rosa, partite e scouting.
- **Invia backup (Drive, email…)**: lo stesso file, mandato con il menu Condividi.
- **Ripristina**: sostituisce tutti i dati con quelli di un file di backup e riavvia l'app. Prima viene salvata una copia dei dati di adesso nella memoria dell'app.

Il file contiene i dati dei giocatori, spesso minorenni: tienilo per te o condividilo solo con lo staff.

## 11. Impostazioni

<img src="img/impostazioni.png" width="260" alt="Impostazioni">

**Grafica**: l'aspetto di tutta l'app. Si cambia con un tocco, senza perdere niente, e segue il tema chiaro o scuro del telefono.

- **Giovanile**: viola e giallo, forme morbide. È quella di partenza.
- **Campo**: nello scouting live i giocatori stanno su un campo visto dall'alto, con la rete in cima e il pallone accanto a chi batte; il libero ha il cerchio scuro.
- **Referto**: carta e inchiostro, noi in blu e loro in rosso, con le zone in numeri romani. Sugli schermi alti ci sono anche i punti da sbarrare.

<img src="img/live-campo.png" width="260" alt="Scouting live con la grafica Campo"> <img src="img/live-referto.png" width="260" alt="Scouting live con la grafica Referto">

In Campo e Referto i set vinti e i time-out sono lucine sul tabellone, accanto o sotto al punteggio: piene quelle fatte, vuote quelle che restano. I PDF e le immagini da condividere sono uguali con ogni grafica.

**Vibrazione**: nello scouting live il telefono vibra quando un'azione è stata salvata. È accesa di partenza; i pulsanti sotto fanno sentire i quattro ritmi, spiegati nel [capitolo 6](#la-vibrazione). Con il risparmio energetico, o se la vibrazione è spenta nelle impostazioni di Android, il telefono può non vibrare. Quasi tutti i tablet non possono farlo.

**Giocatori nei posti di gioco**: di solito nel campo dello scouting live i giocatori stanno nelle zone della rotazione, come sul referto. Accendendo l'opzione ogni giocatore sta invece nel posto del suo ruolo (schiacciatore in 4, centrale in 3, opposto o palleggiatore in 2; dietro palleggiatore o opposto in 1, schiacciatore in 6, centrale o libero in 5; in P1 in ricezione lo schiacciatore resta in posto 2). Gli schemi sotto mostrano la P1 al servizio e in ricezione.

## 12. I simboli di valutazione

Sei simboli, come nella scala usata dagli scoutman. Il significato dipende dal fondamentale; nell'app lo leggi sotto ogni simbolo.

| Simbolo | Battuta | Ricezione | Attacco | Muro | Difesa | Alzata |
| :---: | --- | --- | --- | --- | --- | --- |
| **#** | Ace (punto) | Perfetta | Punto | Punto | Perfetta | Perfetta |
| **+** | Ricezione loro scarsa | Buona | Loro in difficoltà | Ripreso da noi | Buona | Buona |
| **!** | | No primo tempo | Rigiocato | | | |
| **-** | Ricezione loro buona | Palla alta | Difeso | Ripreso da loro | Scarsa | Scarsa |
| **/** | Free ball | Rimandata di là | Murato (punto loro) | Invasione (punto loro) | Rimandata di là | |
| **=** | Errore (punto loro) | Errore (punto loro) | Errore (punto loro) | Mani-out (punto loro) | Errore (punto loro) | Errore (punto loro) |

## 13. Parole e numeri del report

| Voce | Che cosa vuol dire |
| --- | --- |
| Side-out (cambio palla) | Scambi vinti quando battono loro, sul totale delle loro battute |
| Break-point | Scambi vinti quando battiamo noi, sul totale delle nostre battute |
| P1–P6 | La rotazione, indicata dalla zona in cui si trova il palleggiatore |
| Ricezione positiva | Ricezioni # e + sul totale |
| Efficienza in attacco | (# − = − /) sul totale degli attacchi |
| Efficienza in battuta | (# + + − =) sul totale delle battute |
| Punti regalati | Punti loro nati da un nostro errore |
| Rotazione critica | La rotazione con il saldo peggiore tra punti fatti e subiti |
