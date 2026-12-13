package io.github.feeeedebu.cambiopalla.ui.report

import io.github.feeeedebu.cambiopalla.data.Tema

// I colori dei grafici a schermo negli altri temi. Il PDF e l'immagine da condividere usano sempre [ColoriChiari].

/** Campo: giallo noi, arancio loro, su schede petrolio di giorno e di notte. */
private val ColoriCampo = ColoriGrafici(
    toni = mapOf(
        Tono.NOI to 0xFFFFD84A.toInt(),
        Tono.NOI_TENUE to 0xFFB79A35.toInt(),
        Tono.GIALLO to 0xFF8FD3E0.toInt(),
        Tono.NEUTRO to 0xFF2C6E7D.toInt(),
        Tono.LORO_TENUE to 0xFFB5673A.toInt(),
        Tono.LORO to 0xFFEC8240.toInt(),
    ),
    suToni = mapOf(
        Tono.NOI to 0xFF07333D.toInt(),
        Tono.NOI_TENUE to 0xFF07333D.toInt(),
        Tono.GIALLO to 0xFF07333D.toInt(),
        Tono.NEUTRO to 0xFFFFFFFF.toInt(),
        Tono.LORO_TENUE to 0xFFFFFFFF.toInt(),
        Tono.LORO to 0xFF2B1003.toInt(),
    ),
    testo = 0xFFFFFFFF.toInt(),
    tenue = 0xFFD3E6EA.toInt(),
    griglia = 0xFF2C6E7D.toInt(),
    fondo = 0xFF0B4957.toInt(),
)

/** Referto: penna blu noi, rossa loro. */
private val ColoriRefertoChiari = ColoriGrafici(
    toni = mapOf(
        Tono.NOI to 0xFF17357F.toInt(),
        Tono.NOI_TENUE to 0xFF8FA3D6.toInt(),
        Tono.GIALLO to 0xFFF2C84B.toInt(),
        Tono.NEUTRO to 0xFFC9D4EE.toInt(),
        Tono.LORO_TENUE to 0xFFE3A3A8.toInt(),
        Tono.LORO to 0xFFB3202A.toInt(),
    ),
    suToni = mapOf(
        Tono.NOI to 0xFFFFFFFF.toInt(),
        Tono.NOI_TENUE to 0xFF101A33.toInt(),
        Tono.GIALLO to 0xFF101A33.toInt(),
        Tono.NEUTRO to 0xFF101A33.toInt(),
        Tono.LORO_TENUE to 0xFF101A33.toInt(),
        Tono.LORO to 0xFFFFFFFF.toInt(),
    ),
    testo = 0xFF101A33.toInt(),
    tenue = 0xFF3C4A70.toInt(),
    griglia = 0xFFC9D4EE.toInt(),
    fondo = 0xFFE7ECF8.toInt(),
)

private val ColoriRefertoScuri = ColoriGrafici(
    toni = mapOf(
        Tono.NOI to 0xFF9DB4F2.toInt(),
        Tono.NOI_TENUE to 0xFF5468A8.toInt(),
        Tono.GIALLO to 0xFFF2C84B.toInt(),
        Tono.NEUTRO to 0xFF3A4670.toInt(),
        Tono.LORO_TENUE to 0xFF9C4A52.toInt(),
        Tono.LORO to 0xFFE5727A.toInt(),
    ),
    suToni = mapOf(
        Tono.NOI to 0xFF0C1B45.toInt(),
        Tono.NOI_TENUE to 0xFFFFFFFF.toInt(),
        Tono.GIALLO to 0xFF101A33.toInt(),
        Tono.NEUTRO to 0xFFE6EBF8.toInt(),
        Tono.LORO_TENUE to 0xFFFFFFFF.toInt(),
        Tono.LORO to 0xFF2E0508.toInt(),
    ),
    testo = 0xFFE6EBF8.toInt(),
    tenue = 0xFFB8C3E2.toInt(),
    griglia = 0xFF36426A.toInt(),
    fondo = 0xFF1A2138.toInt(),
)

fun coloriGrafici(tema: Tema, scuro: Boolean): ColoriGrafici = when (tema) {
    Tema.GIOVANILE -> if (scuro) ColoriScuri else ColoriChiari
    Tema.CAMPO -> ColoriCampo
    Tema.REFERTO -> if (scuro) ColoriRefertoScuri else ColoriRefertoChiari
}
