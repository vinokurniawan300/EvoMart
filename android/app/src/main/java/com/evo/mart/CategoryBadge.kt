package com.evo.mart

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlin.math.abs

// Urutan menentukan prioritas. "=" berarti harus satu kata utuh ("air" tidak cocok dengan "cair"),
// selain itu cukup awalan kata ("minum" cocok dengan "minuman").
private val petaIkon: List<Pair<String, ImageVector>> by lazy {
    listOf(
        "minum =air aqua kopi =teh susu =jus" to Icons.Rounded.LocalDrink,
        "roti kue biskuit" to Icons.Rounded.BakeryDining,
        "makan =mie indomie snack" to Icons.Rounded.Fastfood,
        "=atk pulpen pensil buku tulis kertas spidol" to Icons.Rounded.Edit,
        "pokok sembako beras gula minyak garam telur dapur bumbu" to Icons.Rounded.RiceBowl,
        "mandi sikat pasta sabun shampoo deterjen =tis tisu tissue kebersihan" to Icons.Rounded.Soap,
        "peralatan alat perkakas sapu ember" to Icons.Rounded.HomeRepairService,
        "elektronik lampu kabel baterai charger =hp" to Icons.Rounded.Lightbulb,
        "obat kesehatan vitamin masker p3k" to Icons.Rounded.Medication,
        "plastik kantong kemasan =cup" to Icons.Rounded.TakeoutDining,
    )
}

private val pemisah = Regex("[^\\p{L}\\p{N}]+")

private fun cariIkon(teks: String): ImageVector? {
    val kata = teks.lowercase().split(pemisah)
    return petaIkon.firstOrNull { (kunci, _) ->
        kunci.split(' ').any { k ->
            if (k.startsWith("=")) k.drop(1) in kata else kata.any { it.startsWith(k) }
        }
    }?.second
}

private fun inisial(kategori: String): String {
    val kata = kategori.split(pemisah).filter { it.isNotEmpty() }
    val huruf = if (kata.size > 1) "${kata[0].first()}${kata[1].first()}" else kata.firstOrNull()?.take(2) ?: "?"
    return huruf.uppercase()
}

@Composable
fun CategoryBadge(kategori: String, namaBarang: String) {
    val warna = MaterialTheme.colorScheme
    val ikon = cariIkon("$kategori $namaBarang")
    val (latar, isi) = if (ikon != null) {
        warna.surfaceContainerHighest to warna.primary
    } else {
        when (abs(kategori.lowercase().hashCode() % 3)) {
            0 -> warna.primaryContainer to warna.onPrimaryContainer
            1 -> warna.secondaryContainer to warna.onSecondaryContainer
            else -> warna.tertiaryContainer to warna.onTertiaryContainer
        }
    }
    Surface(Modifier.size(52.dp), shape = RoundedCornerShape(14.dp), color = latar, contentColor = isi) {
        Box(contentAlignment = Alignment.Center) {
            if (ikon != null) Icon(ikon, null, Modifier.size(28.dp))
            else Text(inisial(kategori), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        }
    }
}
