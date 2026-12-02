package io.github.feeeedebu.cambiopalla.ui.comuni

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import java.util.Locale

private val ITALIANO = Locale.ITALIAN
private val GIORNO_BREVE = DateTimeFormatter.ofPattern("EEE d MMM", ITALIANO)
private val GIORNO_LUNGO = DateTimeFormatter.ofPattern("EEEE d MMMM yyyy", ITALIANO)
private val ORA = DateTimeFormatter.ofPattern("HH:mm", ITALIANO)

fun Long.comeDataOra(): LocalDateTime = LocalDateTime.ofInstant(Instant.ofEpochMilli(this), ZoneId.systemDefault())

fun LocalDateTime.comeMillis(): Long = atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

/** "sab 12 ott · 20:30" */
fun Long.dataOraBreve(): String = comeDataOra().let { "${GIORNO_BREVE.format(it)} · ${ORA.format(it)}" }

/** "sabato 12 ottobre 2026" */
fun LocalDate.lunga(): String = GIORNO_LUNGO.format(this)

fun LocalTime.breve(): String = ORA.format(this)

/** Il DatePicker di Material lavora in millisecondi UTC a mezzanotte. */
fun LocalDate.millisUtc(): Long = atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli()

fun Long.dataDaMillisUtc(): LocalDate = Instant.ofEpochMilli(this).atZone(ZoneOffset.UTC).toLocalDate()

/** Proposta per una nuova partita: il prossimo sabato alle 18:00. */
fun prossimoSabato(oggi: LocalDate = LocalDate.now()): LocalDateTime =
    oggi.with(TemporalAdjusters.next(DayOfWeek.SATURDAY)).atTime(18, 0)
