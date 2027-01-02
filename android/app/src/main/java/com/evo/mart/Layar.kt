@file:OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalMaterial3Api::class)
package com.evo.mart

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.TextObfuscationMode
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material.icons.rounded.*
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.evo.mart.core.*
import java.time.LocalDate

private val bulat = RoundedCornerShape(18.dp)

@Composable
private fun Kartu(modifier: Modifier = Modifier.fillMaxWidth(), isi: @Composable ColumnScope.() -> Unit) {
    Surface(modifier, shape = bulat, color = MaterialTheme.colorScheme.surfaceContainerLow) {
        Column(Modifier.padding(14.dp), Arrangement.spacedBy(6.dp), content = isi)
    }
}

@Composable
private fun Pil(teks: String, warna: Color = MaterialTheme.colorScheme.surfaceContainerHigh) {
    Surface(shape = CircleShape, color = warna, contentColor = contentColorFor(warna)) {
        Text(teks, Modifier.padding(10.dp, 4.dp), style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
private fun Cari(state: TextFieldState, hint: String, akhir: (@Composable () -> Unit)? = null) {
    OutlinedTextField(
        state = state, placeholder = { Text(hint) }, leadingIcon = { Icon(Icons.Rounded.Search, null) }, trailingIcon = akhir,
        lineLimits = TextFieldLineLimits.SingleLine, shape = CircleShape, modifier = Modifier.fillMaxWidth(),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        ),
    )
}

@Composable
private fun BoxScope.Tambah(teks: String, klik: () -> Unit) {
    ExtendedFloatingActionButton(onClick = klik, modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp)) {
        Icon(Icons.Rounded.Add, null)
        Text(teks, Modifier.padding(start = 8.dp))
    }
}

@Composable
private fun Aksinya(edit: () -> Unit, hapus: () -> Unit) {
    Row {
        IconButton(onClick = edit) { Icon(Icons.Rounded.Edit, "Edit") }
        IconButton(onClick = hapus) { Icon(Icons.Rounded.Delete, "Hapus", tint = MaterialTheme.colorScheme.error) }
    }
}

private val tepi = PaddingValues(start = 16.dp, end = 16.dp, bottom = 96.dp)

@Composable
fun Login(vm: AppViewModel) {
    val u = rememberTextFieldState()
    val p = rememberTextFieldState()
    var lihat by remember { mutableStateOf(false) }
    val warna = MaterialTheme.colorScheme
    Surface(Modifier.fillMaxSize()) {
        Column(
            Modifier.safeDrawingPadding().imePadding().verticalScroll(rememberScrollState()).padding(24.dp),
            Arrangement.spacedBy(12.dp), Alignment.CenterHorizontally,
        ) {
            Surface(shape = RoundedCornerShape(22.dp), color = warna.surfaceContainerHigh) {
                Icon(painterResource(R.drawable.ic_evomart_monochrome), "Logo EvoMart", Modifier.size(96.dp), tint = warna.primary)
            }
            Text("EvoMart", style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold)
            Text("Kelola toko lebih cepat", color = warna.onSurfaceVariant)
            Surface(shape = RoundedCornerShape(24.dp), color = warna.surfaceContainerLow) {
                Column(Modifier.padding(16.dp), Arrangement.spacedBy(12.dp), Alignment.CenterHorizontally) {
                    OutlinedTextField(
                        state = u, label = { Text("Username") }, leadingIcon = { Icon(Icons.Rounded.Person, null) },
                        lineLimits = TextFieldLineLimits.SingleLine, modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedSecureTextField(
                        state = p, label = { Text("Password") }, leadingIcon = { Icon(Icons.Rounded.Lock, null) },
                        textObfuscationMode = if (lihat) TextObfuscationMode.Visible else TextObfuscationMode.Hidden,
                        trailingIcon = {
                            IconButton(onClick = { lihat = !lihat }) {
                                Icon(if (lihat) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility, "Tampilkan password")
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Button(onClick = { vm.login(u.text.toString(), p.text.toString()) }, Modifier.fillMaxWidth()) { Text("Masuk") }
                    Pil("Mode offline siap")
                }
            }
        }
    }
}

@Composable
fun LayarBarang(vm: AppViewModel, barang: List<Barang>, admin: Boolean, buka: (Form) -> Unit) {
    val cari = rememberTextFieldState()
    var menu by remember { mutableStateOf(false) }
    var filter by remember { mutableStateOf("Semua") }
    val q = cari.text.toString().trim()
    val menipis = barang.count { it.stok <= it.stokMin }
    val tampil = barang.filter {
        (it.nama.contains(q, true) || it.kode.contains(q, true)) &&
            (filter == "Semua" || it.kategori == filter || (filter == "Perlu restok" && it.stok <= it.stokMin))
    }
    Box(Modifier.fillMaxSize()) {
        LazyColumn(contentPadding = tepi, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                Cari(cari, "Cari produk...") {
                    Box {
                        IconButton(onClick = { menu = true }) { Icon(Icons.Rounded.Tune, "Filter") }
                        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                            (listOf("Semua", "Perlu restok") + barang.map { it.kategori }.distinct()).forEach { f ->
                                DropdownMenuItem(text = { Text(f) }, onClick = { filter = f; menu = false })
                            }
                        }
                    }
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Pil("${barang.size} produk")
                    if (menipis > 0) Pil("$menipis perlu restok", MaterialTheme.colorScheme.errorContainer)
                }
            }
            items(tampil, key = { it.kode }) { b ->
                Produk(b, 0) {
                    if (admin) Aksinya({ buka(formBarang(vm, b)) }) {
                        buka(Form("Hapus ${b.nama}?", emptyList()) { vm.jalankan(Aksi.HapusBarang(b.kode)) })
                    }
                }
            }
        }
        if (admin) Tambah("Tambah") { buka(formBarang(vm, null)) }
    }
}

@Composable
fun LayarGudang(vm: AppViewModel, barang: List<Barang>, riwayat: List<String>, buka: (Form) -> Unit) {
    var masuk by remember { mutableStateOf(true) }
    var lembar by remember { mutableStateOf(false) }
    val warna = MaterialTheme.colorScheme
    // Format dari core: "MSK tanggal · nama +n · supplier · petugas ket"
    val log = riwayat.map { it.split(" · ") }
    fun hariItu(jenis: String) = log.filter { it[0] == "$jenis ${hariIni()}" }.sumOf { it[1].drop(it[1].lastIndexOf(' ') + 2).angka() }
    Box(Modifier.fillMaxSize()) {
        LazyColumn(contentPadding = tepi, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)) {
                    ToggleButton(masuk, { masuk = true }, Modifier.weight(1f), shapes = ButtonGroupDefaults.connectedLeadingButtonShapes()) { Text("Barang masuk") }
                    ToggleButton(!masuk, { masuk = false }, Modifier.weight(1f), shapes = ButtonGroupDefaults.connectedTrailingButtonShapes()) { Text("Barang keluar") }
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Kartu(Modifier.weight(1f)) { Text("Masuk hari ini"); Text("+${hariItu("MSK")}", style = MaterialTheme.typography.headlineSmall, color = warna.tertiary) }
                    Kartu(Modifier.weight(1f)) { Text("Keluar hari ini"); Text("-${hariItu("KLR")}", style = MaterialTheme.typography.headlineSmall, color = warna.error) }
                }
            }
            item { Text("Riwayat mutasi", style = MaterialTheme.typography.titleMedium) }
            items(log) { l ->
                val m = l[0].startsWith("MSK")
                val isi = l.getOrElse(1) { "" }
                val latar = if (m) warna.tertiaryContainer else warna.errorContainer
                Kartu {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(shape = CircleShape, color = latar) {
                            Icon(if (m) Icons.Rounded.ArrowDownward else Icons.Rounded.ArrowUpward, null, Modifier.padding(8.dp))
                        }
                        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                            Text(isi.substringBeforeLast(' '), style = MaterialTheme.typography.titleSmall)
                            Text((listOf(l[0]) + l.drop(2)).joinToString(" · "), style = MaterialTheme.typography.bodySmall, color = warna.onSurfaceVariant)
                        }
                        Pil(isi.substringAfterLast(' '), latar)
                    }
                }
            }
        }
        Tambah(if (masuk) "Catat masuk" else "Catat keluar") { if (masuk) lembar = true else buka(formKeluar(vm)) }
        if (lembar) LembarMasuk(vm, barang) { lembar = false }
    }
}

@Composable
fun LayarLaporan(vm: AppViewModel, barang: List<Barang>) {
    val hari = LocalDate.now()
    val dari = rememberTextFieldState(hari.toString())
    val sampai = rememberTextFieldState(hari.toString())
    var rentang by remember { mutableStateOf("Hari ini") }
    var laporan by remember { mutableStateOf<Laporan?>(null) }
    fun muat() { laporan = vm.laporan(dari.text.toString().trim(), sampai.text.toString().trim()) }
    LaunchedEffect(Unit) { muat() }
    val warna = MaterialTheme.colorScheme
    val hasil = laporan?.teks.orEmpty()
    // Dibaca dari teks laporan core: (tanggal, total) dan (nama, jumlah)
    val trx = Regex("(?m)^TRX\\d+ (\\S+) .* item · Rp(\\d+)$").findAll(hasil).map { it.groupValues[1] to it.groupValues[2].toLong() }.toList()
    val laris = Regex("(?m)^\\d+\\. (.+): (\\d+)$").findAll(hasil).map { it.groupValues[1] to it.groupValues[2].toLong() }.toList()
    val omzet = trx.sumOf { it.second }
    val tren = trx.groupBy { it.first }.toSortedMap().mapValues { e -> e.value.sumOf { it.second } }
    Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp), Arrangement.spacedBy(10.dp)) {
        Row(Modifier.horizontalScroll(rememberScrollState()), Arrangement.spacedBy(8.dp)) {
            listOf("Hari ini", "7 hari", "Bulan ini", "Custom").forEach { r ->
                FilterChip(selected = rentang == r, label = { Text(r) }, shape = CircleShape, onClick = {
                    rentang = r
                    if (r != "Custom") {
                        val awal = when (r) { "7 hari" -> hari.minusDays(6); "Bulan ini" -> hari.withDayOfMonth(1); else -> hari }
                        dari.setTextAndPlaceCursorAtEnd(awal.toString())
                        sampai.setTextAndPlaceCursorAtEnd(hari.toString())
                        muat()
                    }
                })
            }
        }
        Kartu {
            listOf("Dari" to dari, "Sampai" to sampai).forEach { (nama, isi) ->
                OutlinedTextField(
                    state = isi, label = { Text(nama) }, leadingIcon = { Icon(Icons.Rounded.CalendarMonth, null) },
                    lineLimits = TextFieldLineLimits.SingleLine, modifier = Modifier.fillMaxWidth(),
                )
            }
            Button(onClick = { muat() }, Modifier.align(Alignment.End)) { Text("Tampilkan") }
        }
        if ("PENJUALAN" !in hasil) Kartu { Text(hasil) } else {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Kartu(Modifier.weight(1f)) { Text("Omzet bersih"); Text(rp(laporan?.omzetBersih ?: 0), style = MaterialTheme.typography.headlineSmall)
                    Text("Penjualan ${rp(laporan?.penjualanKotor ?: 0)} · Belanja stok -${rp(laporan?.belanjaStok ?: 0)}", style = MaterialTheme.typography.bodySmall) }
                Kartu(Modifier.weight(1f)) {
                    Text("Transaksi"); Text("${trx.size}", style = MaterialTheme.typography.headlineSmall)
                    Text("Rata-rata ${rp(if (trx.isEmpty()) 0 else omzet / trx.size)}", style = MaterialTheme.typography.bodySmall)
                }
            }
            Kartu {
                Text("Tren Penjualan", style = MaterialTheme.typography.titleMedium)
                val batang = warna.primary
                val maks = tren.values.maxOrNull()?.coerceAtLeast(1) ?: 1
                Canvas(Modifier.fillMaxWidth().height(110.dp)) {
                    val lebar = size.width / tren.size.coerceAtLeast(1)
                    tren.values.forEachIndexed { i, v ->
                        val t = size.height * v / maks
                        drawRoundRect(batang, Offset(i * lebar + lebar * 0.2f, size.height - t), Size(lebar * 0.6f, t), CornerRadius(8f))
                    }
                }
                Text(if (tren.isEmpty()) "Belum ada transaksi" else "${tren.keys.first()} – ${tren.keys.last()}", style = MaterialTheme.typography.bodySmall)
            }
            Kartu {
                Text("Produk Terlaris", style = MaterialTheme.typography.titleMedium)
                laris.forEachIndexed { i, (nama, n) ->
                    Row {
                        Column(Modifier.weight(1f)) { Text("${i + 1}. $nama"); Text("$n terjual", style = MaterialTheme.typography.bodySmall) }
                        barang.find { it.nama == nama }?.let { Text("≈ ${rp(n * it.hargaJual)}") }
                    }
                }
                Text("≈ dihitung dengan harga jual saat ini", style = MaterialTheme.typography.labelSmall, color = warna.onSurfaceVariant)
            }
        }
    }
}

@Composable
fun LayarAkun(vm: AppViewModel, akun: List<Pengguna>, buka: (Form) -> Unit) {
    val cari = rememberTextFieldState()
    val q = cari.text.toString().trim()
    val warna = MaterialTheme.colorScheme
    Box(Modifier.fillMaxSize()) {
        LazyColumn(contentPadding = tepi, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item { Cari(cari, "Cari pengguna...") }
            item { Pil("${akun.size} akun aktif") }
            item { CadanganData(vm, buka) }
            items(akun.filter { it.nama.contains(q, true) || it.username.contains(q, true) }, key = { it.username }) { a ->
                val latar = when (a.role) { "Admin" -> warna.primaryContainer; "Kasir" -> warna.tertiaryContainer; else -> warna.secondaryContainer }
                Kartu {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(Modifier.size(44.dp), shape = CircleShape, color = latar) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(a.nama.split(" ").filter { it.isNotEmpty() }.take(2).joinToString("") { it.take(1).uppercase() })
                            }
                        }
                        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                            Text(a.nama, style = MaterialTheme.typography.titleSmall)
                            Text("@${a.username}", style = MaterialTheme.typography.bodySmall)
                            Pil(a.role, latar)
                        }
                        Aksinya({ buka(formAkun(vm, a)) }) {
                            buka(Form("Hapus ${a.username}?", emptyList()) { vm.jalankan(Aksi.HapusPengguna(a.username)) })
                        }
                    }
                }
            }
        }
        Tambah("Tambah") { buka(formAkun(vm, null)) }
    }
}
