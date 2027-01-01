@file:OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalMaterial3Api::class)
package com.evo.mart

import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.*
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.evo.mart.core.*
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

private val angkaSaja = InputTransformation { if (length > 12 || asCharSequence().any { it !in '0'..'9' }) revertAllChanges() }
private val rupiah = OutputTransformation {
    if (length > 0) {
        var i = length - 3
        while (i > 0) { replace(i, i, "."); i -= 3 }
        replace(0, 0, "Rp")
    }
}
private fun TextFieldState.isi() = text.toString().trim()
private fun TextFieldState.nilai() = isi().toLongOrNull() ?: 0L

@Composable
private fun Kolom(state: TextFieldState, label: String, modifier: Modifier = Modifier.fillMaxWidth(), angka: Boolean = false, uang: Boolean = false, akhir: (@Composable () -> Unit)? = null) {
    OutlinedTextField(
        state = state, label = { Text(label) }, modifier = modifier, trailingIcon = akhir,
        lineLimits = TextFieldLineLimits.SingleLine, shape = RoundedCornerShape(14.dp),
        inputTransformation = if (angka || uang) angkaSaja else null,
        outputTransformation = if (uang) rupiah else null,
        keyboardOptions = KeyboardOptions(keyboardType = if (angka || uang) KeyboardType.Number else KeyboardType.Text),
    )
}

@Composable
private fun Pilihan(label: String, terpilih: String, opsi: List<String>, pilih: (Int) -> Unit, modifier: Modifier = Modifier.fillMaxWidth(), ekstra: @Composable () -> Unit = {}) {
    var buka by remember { mutableStateOf(false) }
    val state = remember(terpilih) { TextFieldState(terpilih) }
    Box(modifier) {
        OutlinedTextField(
            state = state, readOnly = true, label = { Text(label) }, lineLimits = TextFieldLineLimits.SingleLine,
            shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth(),
            trailingIcon = {
                Row {
                    ekstra()
                    IconButton(onClick = { buka = true }) { Icon(Icons.Rounded.ArrowDropDown, label) }
                }
            },
        )
        DropdownMenu(expanded = buka, onDismissRequest = { buka = false }) {
            opsi.forEachIndexed { i, o -> DropdownMenuItem(text = { Text(o) }, onClick = { pilih(i); buka = false }) }
        }
    }
}

@Composable
private fun Dua(isi: @Composable RowScope.() -> Unit) = Row(horizontalArrangement = Arrangement.spacedBy(12.dp), content = isi)

@Composable
fun LembarMasuk(vm: AppViewModel, barang: List<Barang>, tutup: () -> Unit) {
    val ctx = LocalContext.current
    val warna = MaterialTheme.colorScheme
    var baru by remember { mutableStateOf(false) }
    var kode by remember { mutableStateOf("") }
    var kategori by remember { mutableStateOf("") }
    var kalender by remember { mutableStateOf(false) }
    val nama = rememberTextFieldState()
    val kategoriLain = rememberTextFieldState()
    val jumlah = rememberTextFieldState()
    val tanggal = rememberTextFieldState(hariIni())
    val beli = rememberTextFieldState()
    val jual = rememberTextFieldState()
    val supplier = rememberTextFieldState()
    val ket = rememberTextFieldState()
    val lama = barang.find { it.kode == kode }

    fun pilih(b: Barang) {
        kode = b.kode
        beli.setTextAndPlaceCursorAtEnd(b.hargaBeli.toString())
        jual.setTextAndPlaceCursorAtEnd(b.hargaJual.toString())
    }
    fun gantiMode(ke: Boolean) {
        if (ke == baru) return
        baru = ke
        kode = ""
        beli.clearText()
        jual.clearText()
    }

    val daftar = barang.map { it.kategori }.distinct()
    val kat = if (kategori == "Lainnya") kategoriLain.isi() else kategori
    val total = jumlah.nilai() * beli.nilai()
    val sah = jumlah.nilai() > 0 && beli.nilai() > 0 && jual.nilai() > 0 && supplier.isi().isNotEmpty() &&
        runCatching { LocalDate.parse(tanggal.isi()) }.isSuccess &&
        if (baru) nama.isi().isNotEmpty() && kat.isNotEmpty() else lama != null

    val ikonTanggal: @Composable () -> Unit = {
        IconButton(onClick = { kalender = true }) { Icon(Icons.Rounded.CalendarMonth, "Pilih tanggal") }
    }

    ModalBottomSheet(
        onDismissRequest = tutup,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(Modifier.verticalScroll(rememberScrollState()).imePadding().padding(horizontal = 16.dp).padding(bottom = 16.dp), Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Catat Barang Masuk", Modifier.weight(1f), style = MaterialTheme.typography.headlineSmall)
                IconButton(onClick = tutup) { Icon(Icons.Rounded.Close, "Tutup") }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)) {
                ToggleButton(!baru, { gantiMode(false) }, Modifier.weight(1f), shapes = ButtonGroupDefaults.connectedLeadingButtonShapes()) {
                    if (!baru) Icon(Icons.Rounded.Check, null, Modifier.padding(end = 6.dp).size(18.dp))
                    Text("Barang lama")
                }
                ToggleButton(baru, { gantiMode(true) }, Modifier.weight(1f), shapes = ButtonGroupDefaults.connectedTrailingButtonShapes()) {
                    if (baru) Icon(Icons.Rounded.Check, null, Modifier.padding(end = 6.dp).size(18.dp))
                    Text("Barang baru")
                }
            }
            if (baru) {
                Kolom(nama, "Nama barang")
                Dua {
                    Pilihan("Kategori", kategori, daftar + "Lainnya", { kategori = (daftar + "Lainnya")[it] }, Modifier.weight(1f))
                    Kolom(jumlah, "Stok awal", Modifier.weight(1f), angka = true)
                }
                if (kategori == "Lainnya") Kolom(kategoriLain, "Nama kategori")
            } else {
                Pilihan("Pilih barang", lama?.let { "${it.kode} · ${it.nama} (stok ${it.stok})" } ?: "", barang.map { "${it.kode} · ${it.nama} (stok ${it.stok})" }, { pilih(barang[it]) }) {
                    IconButton(onClick = {
                        GmsBarcodeScanning.getClient(ctx).startScan()
                            .addOnSuccessListener { hasil ->
                                val cocok = barang.find { it.kode.equals(hasil.rawValue, true) }
                                if (cocok != null) pilih(cocok) else Toast.makeText(ctx, "Kode tidak terdaftar", Toast.LENGTH_SHORT).show()
                            }
                            .addOnFailureListener { Toast.makeText(ctx, "Scanner tidak tersedia", Toast.LENGTH_SHORT).show() }
                    }) { Icon(Icons.Rounded.QrCodeScanner, "Scan barcode") }
                }
                Dua {
                    Kolom(jumlah, "Jumlah", Modifier.weight(1f), angka = true)
                    Kolom(tanggal, "Tanggal", Modifier.weight(1f), akhir = ikonTanggal)
                }
            }
            Dua {
                Kolom(beli, "Harga beli", Modifier.weight(1f), uang = true)
                Kolom(jual, "Harga jual", Modifier.weight(1f), uang = true)
            }
            Dua {
                Kolom(supplier, "Supplier", Modifier.weight(1f))
                if (baru) Kolom(tanggal, "Tanggal", Modifier.weight(1f), akhir = ikonTanggal)
                else Kolom(ket, "Keterangan (opsional)", Modifier.weight(1f))
            }
            if (baru) Kolom(ket, "Keterangan (opsional)")
            Surface(shape = RoundedCornerShape(16.dp), color = warna.errorContainer, contentColor = warna.onErrorContainer) {
                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.AccountBalanceWallet, null)
                    Column(Modifier.padding(start = 12.dp)) {
                        Row {
                            Text("Total belanja stok", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                            Text("-${rp(total)}", style = MaterialTheme.typography.titleMedium)
                        }
                        val kapan = if (tanggal.isi() == hariIni()) "hari ini" else tanggal.isi()
                        Text("Otomatis memotong omzet $kapan (${jumlah.nilai()} × ${rp(beli.nilai())})", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = tutup, Modifier.weight(1f)) { Text("Batal") }
                Button(enabled = sah, modifier = Modifier.weight(2f), onClick = {
                    val b = if (baru) Barang("", nama.isi(), kat, beli.nilai(), jual.nilai(), jumlah.nilai(), 5)
                    else Barang(kode, "", "", beli.nilai(), jual.nilai(), 0, 0)
                    if (vm.jalankan(Aksi.Masuk(b, jumlah.nilai(), tanggal.isi(), supplier.isi(), ket.isi()))) tutup()
                }) { Text("Simpan") }
            }
        }
    }

    if (kalender) {
        val pemilih = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { kalender = false },
            confirmButton = {
                TextButton(onClick = {
                    pemilih.selectedDateMillis?.let {
                        tanggal.setTextAndPlaceCursorAtEnd(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate().toString())
                    }
                    kalender = false
                }) { Text("Pilih") }
            },
        ) { DatePicker(state = pemilih) }
    }
}
