@file:OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalMaterial3Api::class)
package com.evo.mart

import android.content.Context
import android.widget.Toast
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.evo.mart.core.*
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning
import java.text.NumberFormat
import java.util.Locale

fun rp(n: Long): String = "Rp" + NumberFormat.getIntegerInstance(Locale.forLanguageTag("id-ID")).format(n)

/** Memformat angka pada teks buatan Rust (struk, laporan, pesan) tanpa mengubah core. */
fun rapikanRupiah(teks: String) = Regex("Rp(\\d+)").replace(teks) { rp(it.groupValues[1].toLong()) }

private fun ikon(b: Barang) = when {
    b.nama.contains("roti", true) -> Icons.Rounded.BakeryDining
    b.kategori.equals("Makanan", true) -> Icons.Rounded.RamenDining
    b.kategori.equals("Minuman", true) -> Icons.Rounded.LocalDrink
    b.kategori.equals("ATK", true) -> Icons.Rounded.Edit
    else -> Icons.Rounded.Inventory2
}

@Composable
fun Kasir(vm: AppViewModel, barang: List<Barang>, cart: MutableMap<String, Long>, buka: (Form) -> Unit) {
    val ctx = LocalContext.current
    val cari = rememberTextFieldState()
    var kategori by remember { mutableStateOf("Semua") }
    val daftarKategori = listOf("Semua") + barang.map { it.kategori }.distinct()
    if (kategori !in daftarKategori) kategori = "Semua"
    val q = cari.text.toString().trim()
    val tampil = barang.filter {
        (kategori == "Semua" || it.kategori == kategori) && (it.nama.contains(q, true) || it.kode.contains(q, true))
    }
    val jumlah = barang.sumOf { cart[it.kode] ?: 0L }
    val total = barang.sumOf { (cart[it.kode] ?: 0L) * it.hargaJual }
    val warna = MaterialTheme.colorScheme

    Column(Modifier.fillMaxSize()) {
        OutlinedTextField(
            state = cari,
            placeholder = { Text("Cari barang atau scan...") },
            leadingIcon = { Icon(Icons.Rounded.Search, null) },
            trailingIcon = {
                IconButton(onClick = {
                    GmsBarcodeScanning.getClient(ctx).startScan()
                        .addOnSuccessListener { hasil -> hasil.rawValue?.let { cari.setTextAndPlaceCursorAtEnd(it) } }
                        .addOnFailureListener { Toast.makeText(ctx, "Scanner tidak tersedia", Toast.LENGTH_SHORT).show() }
                }) { Icon(Icons.Rounded.QrCodeScanner, "Scan barcode") }
            },
            lineLimits = TextFieldLineLimits.SingleLine,
            shape = CircleShape,
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = warna.surfaceContainerHigh,
                unfocusedContainerColor = warna.surfaceContainerHigh,
            ),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        )
        Row(Modifier.horizontalScroll(rememberScrollState()).padding(16.dp, 8.dp), Arrangement.spacedBy(8.dp)) {
            daftarKategori.forEach { k ->
                FilterChip(
                    selected = k == kategori,
                    onClick = { kategori = k },
                    label = { Text(k) },
                    leadingIcon = if (k == kategori) ({ Icon(Icons.Rounded.Check, null, Modifier.size(18.dp)) }) else null,
                    shape = CircleShape,
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = warna.primary,
                        selectedLabelColor = warna.onPrimary,
                        selectedLeadingIconColor = warna.onPrimary,
                    ),
                )
            }
        }
        Box(Modifier.weight(1f)) {
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 104.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(tampil, key = { it.kode }) { b ->
                    val n = cart[b.kode] ?: 0L
                    Produk(b, n) {
                        Stepper(b, n) { baru -> if (baru <= 0) cart.remove(b.kode) else cart[b.kode] = baru }
                    }
                }
            }
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = warna.surfaceContainerHigh,
                tonalElevation = 2.dp,
                shadowElevation = 6.dp,
                modifier = Modifier.align(Alignment.BottomCenter).padding(12.dp).fillMaxWidth(),
            ) {
                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.ShoppingCart, null, Modifier.size(20.dp))
                    Text("$jumlah item · Total ${rp(total)}", Modifier.weight(1f).padding(horizontal = 8.dp), style = MaterialTheme.typography.labelLarge)
                    Bayar(vm, ctx, barang, cart, total, buka)
                }
            }
        }
    }
}

@Composable
fun Produk(b: Barang, n: Long, aksi: @Composable () -> Unit) {
    val warna = MaterialTheme.colorScheme
    val tipis = b.stok <= b.stokMin
    val efek = MaterialTheme.motionScheme.defaultEffectsSpec<androidx.compose.ui.graphics.Color>()
    val latar by animateColorAsState(if (n > 0) lerp(warna.surfaceContainerLow, warna.primaryContainer, 0.3f) else warna.surfaceContainerLow, efek, label = "latar")
    val garis by animateColorAsState(if (n > 0) warna.primary else warna.outlineVariant, efek, label = "garis")
    Surface(shape = RoundedCornerShape(20.dp), color = latar, contentColor = warna.onSurface, border = BorderStroke(1.dp, garis), modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Surface(shape = RoundedCornerShape(14.dp), color = warna.surfaceContainerHighest) {
                Icon(ikon(b), null, Modifier.padding(12.dp).size(28.dp), tint = warna.primary)
            }
            Column(Modifier.weight(1f).padding(horizontal = 12.dp), Arrangement.spacedBy(2.dp)) {
                Text("${b.kode} · ${b.nama}", style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("${b.kategori} · Stok ${b.stok}", style = MaterialTheme.typography.bodySmall, color = warna.onSurfaceVariant)
                    if (tipis) Surface(shape = CircleShape, color = warna.errorContainer, contentColor = warna.onErrorContainer) {
                        Text("MENIPIS", Modifier.padding(6.dp, 2.dp), style = MaterialTheme.typography.labelSmall)
                    }
                }
                Text(rp(b.hargaJual), style = MaterialTheme.typography.labelLarge, color = warna.primary)
                if (tipis) LinearWavyProgressIndicator(
                    progress = { (b.stok.toFloat() / b.stokMin.coerceAtLeast(1)).coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            aksi()
        }
    }
}

@Composable
private fun Bayar(vm: AppViewModel, ctx: Context, barang: List<Barang>, cart: MutableMap<String, Long>, total: Long, buka: (Form) -> Unit) {
    var menu by remember { mutableStateOf(false) }
    val draft = remember { ctx.getSharedPreferences("draft", Context.MODE_PRIVATE) }
    fun bayar(qris: Boolean) {
        val isian = listOfNotNull(
            Isian("Tanggal", hariIni()),
            if (qris) null else Isian("Uang dibayar"),
        )
        buka(Form((if (qris) "QRIS " else "Tunai ") + rp(total), isian) { v ->
            val item = barang.mapNotNull { b -> cart[b.kode]?.let { Item(b.kode, it) } }
            vm.jalankan(Aksi.Jual(v[0], item, if (qris) total else v[1].angka())).also { if (it) cart.clear() }
        })
    }
    SplitButtonLayout(
        leadingButton = {
            SplitButtonDefaults.LeadingButton(onClick = { bayar(false) }, enabled = total > 0) { Text("Bayar ${rp(total)}", maxLines = 1) }
        },
        trailingButton = {
            Box {
                SplitButtonDefaults.TrailingButton(checked = menu, onCheckedChange = { menu = it }) {
                    Icon(Icons.Rounded.KeyboardArrowDown, "Opsi pembayaran")
                }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    @Composable
                    fun opsi(nama: String, aktif: Boolean, aksi: () -> Unit) =
                        DropdownMenuItem(text = { Text(nama) }, enabled = aktif, onClick = { menu = false; aksi() })
                    opsi("Tunai", total > 0) { bayar(false) }
                    opsi("QRIS", total > 0) { bayar(true) }
                    opsi("Simpan Draft", total > 0) {
                        draft.edit().putString("isi", cart.entries.joinToString(";") { "${it.key}:${it.value}" }).apply()
                        cart.clear()
                    }
                    opsi("Muat Draft", draft.contains("isi")) {
                        cart.clear()
                        draft.getString("isi", "").orEmpty().split(";").forEach { baris ->
                            val kode = baris.substringBefore(":")
                            val stok = barang.find { it.kode == kode }?.stok ?: 0L
                            val n = minOf(baris.substringAfter(":").toLongOrNull() ?: 0L, stok)
                            if (n > 0) cart[kode] = n
                        }
                        draft.edit().remove("isi").apply()
                    }
                }
            }
        },
    )
}

@Composable
private fun Stepper(b: Barang, n: Long, ubah: (Long) -> Unit) {
    val warna = MaterialTheme.colorScheme
            Surface(shape = RoundedCornerShape(50), color = warna.surfaceContainerHighest) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { ubah(n - 1) }, enabled = n > 0) { Icon(Icons.Rounded.Remove, "Kurangi") }
                    Text("$n", style = MaterialTheme.typography.titleSmall)
                    IconButton(onClick = { ubah(n + 1) }, enabled = n < b.stok) { Icon(Icons.Rounded.Add, "Tambah") }
                }
            }
}
