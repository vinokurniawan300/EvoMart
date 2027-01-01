@file:OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalMaterial3Api::class)
package com.evo.mart

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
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

class Isian(val label: String, awal: String = "", val opsi: List<String> = emptyList()) {
    val teks = TextFieldState(awal)
}
class Form(val judul: String, val isian: List<Isian>, val ok: (List<String>) -> Boolean)

private fun hariIni() = LocalDate.now().toString()
private fun String.angka() = trim().toLongOrNull() ?: -1L

@Composable
fun Input(f: Isian) {
    if (f.opsi.isEmpty()) OutlinedTextField(state = f.teks, label = { Text(f.label) }, lineLimits = TextFieldLineLimits.SingleLine, modifier = Modifier.fillMaxWidth())
    else Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        f.opsi.forEach { o ->
            FilledTonalToggleButton(
                checked = f.teks.text.toString() == o,
                onCheckedChange = { f.teks.edit { replace(0, length, o) } },
                modifier = Modifier.weight(1f).semantics { role = Role.RadioButton },
            ) { Text(o, maxLines = 1) }
        }
    }
}

@Composable
fun App(vm: AppViewModel) {
    val s by vm.state.collectAsState()
    var form by remember { mutableStateOf<Form?>(null) }
    val user = s.user
    val data = s.data
    if (user == null || data == null) {
        form = null
        val u = remember { TextFieldState() }
        val p = remember { TextFieldState() }
        Surface(Modifier.fillMaxSize()) {
            Column(Modifier.safeDrawingPadding().padding(24.dp).verticalScroll(rememberScrollState()), Arrangement.spacedBy(16.dp)) {
                Text("EvoMart", style = MaterialTheme.typography.displayMediumEmphasized)
                OutlinedTextField(state = u, label = { Text("Username") }, modifier = Modifier.fillMaxWidth())
                OutlinedSecureTextField(state = p, label = { Text("Password") }, modifier = Modifier.fillMaxWidth())
                Button(onClick = { vm.login(u.text.toString(), p.text.toString()) }, Modifier.fillMaxWidth()) { Text("Masuk") }
            }
        }
    } else {
        val tabs = when (user.role) {
            "Admin" -> listOf("Kasir", "Barang", "Gudang", "Laporan", "Akun")
            "Kasir" -> listOf("Kasir", "Barang")
            else -> listOf("Gudang", "Barang", "Laporan")
        }
        var tab by remember(user) { mutableStateOf(tabs.first()) }
        val cart = remember(user) { mutableStateMapOf<String, Long>() }
        Scaffold(
            topBar = {
                TopAppBar(title = { Text("$tab · ${user.nama}") }, actions = {
                    IconButton(onClick = vm::logout) { Icon(Icons.Default.Close, "Logout") }
                })
            },
            bottomBar = {
                ShortNavigationBar {
                    tabs.forEach { t ->
                        val ikon = when (t) {
                            "Kasir" -> Icons.Default.ShoppingCart
                            "Gudang" -> Icons.Default.Home
                            "Laporan" -> Icons.Default.DateRange
                            "Akun" -> Icons.Default.Person
                            else -> Icons.Default.Menu
                        }
                        ShortNavigationBarItem(selected = tab == t, onClick = { tab = t }, icon = { Icon(ikon, null) }, label = { Text(t) })
                    }
                }
            },
        ) { pad ->
            Box(Modifier.padding(pad).fillMaxSize()) {
                when (tab) {
                    "Kasir" -> Kasir(vm, data.barang, cart) { form = it }
                    "Barang" -> Daftar(data.barang, if (user.role == "Admin") ({ form = formBarang(vm, null) }) else null) { b ->
                        BarisBarang(b, if (user.role == "Admin") ({ form = formBarang(vm, b) }) else null) {
                            if (user.role == "Admin") TextButton(onClick = {
                                form = Form("Hapus ${b.nama}?", emptyList()) { vm.jalankan(Aksi.HapusBarang(b.kode)) }
                            }) { Text("Hapus") }
                        }
                    }
                    "Gudang" -> Column {
                        Row(Modifier.padding(16.dp), Arrangement.spacedBy(8.dp)) {
                            Button(onClick = { form = formMasuk(vm) }) { Text("Barang masuk") }
                            FilledTonalButton(onClick = { form = formKeluar(vm) }) { Text("Barang keluar") }
                        }
                        LazyColumn { items(data.riwayat) { ListItem(headlineContent = { Text(it) }) } }
                    }
                    "Laporan" -> {
                        val dari = remember { Isian("Dari (YYYY-MM-DD, opsional)") }
                        val sampai = remember { Isian("Sampai (opsional)") }
                        var hasil by remember { mutableStateOf("") }
                        Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp), Arrangement.spacedBy(8.dp)) {
                            Input(dari); Input(sampai)
                            Button(onClick = { hasil = vm.laporan(dari.teks.text.toString(), sampai.teks.text.toString()) }) { Text("Tampilkan") }
                            Text(hasil)
                        }
                    }
                    else -> Daftar(data.pengguna, { form = formAkun(vm, null) }) { a ->
                        ListItem(
                            headlineContent = { Text(a.nama) },
                            supportingContent = { Text("${a.username} · ${a.role}") },
                            modifier = Modifier.clickable { form = formAkun(vm, a) },
                            trailingContent = {
                                TextButton(onClick = {
                                    form = Form("Hapus ${a.username}?", emptyList()) { vm.jalankan(Aksi.HapusPengguna(a.username)) }
                                }) { Text("Hapus") }
                            },
                        )
                    }
                }
            }
        }
    }
    form?.let { f ->
        AlertDialog(
            onDismissRequest = { form = null },
            title = { Text(f.judul) },
            text = { Column(Modifier.verticalScroll(rememberScrollState()), Arrangement.spacedBy(8.dp)) { f.isian.forEach { key(it) { Input(it) } } } },
            confirmButton = { Button(onClick = { if (f.ok(f.isian.map { it.teks.text.toString().trim() })) form = null }) { Text("OK") } },
            dismissButton = { TextButton(onClick = { form = null }) { Text("Batal") } },
        )
    }
    s.pesan?.let {
        AlertDialog(onDismissRequest = vm::tutupPesan, text = { Text(it) }, confirmButton = { TextButton(onClick = vm::tutupPesan) { Text("Tutup") } })
    }
}

@Composable
fun <T> Daftar(data: List<T>, tambah: (() -> Unit)?, baris: @Composable (T) -> Unit) {
    Column {
        tambah?.let { Button(onClick = it, Modifier.padding(16.dp)) { Text("Tambah") } }
        LazyColumn { items(data) { baris(it) } }
    }
}

@Composable
fun BarisBarang(b: Barang, klik: (() -> Unit)?, aksi: @Composable () -> Unit) {
    val tipis = b.stok <= b.stokMin
    ListItem(
        headlineContent = { Text("${b.kode} · ${b.nama}") },
        supportingContent = {
            Column {
                Text("${b.kategori} · Rp${b.hargaJual} · stok ${b.stok}" + if (tipis) " · MENIPIS" else "",
                    color = if (tipis) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant)
                if (tipis) LinearWavyProgressIndicator(progress = { b.stok.toFloat() / b.stokMin.coerceAtLeast(1) })
            }
        },
        trailingContent = aksi,
        modifier = if (klik != null) Modifier.clickable(onClick = klik) else Modifier,
    )
}

@Composable
fun Kasir(vm: AppViewModel, barang: List<Barang>, cart: MutableMap<String, Long>, buka: (Form) -> Unit) {
    val total = barang.sumOf { (cart[it.kode] ?: 0L) * it.hargaJual }
    Column {
        LazyColumn(Modifier.weight(1f)) {
            items(barang, key = { it.kode }) { b ->
                val n = cart[b.kode] ?: 0L
                BarisBarang(b, null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = { if (n > 1) cart[b.kode] = n - 1 else cart.remove(b.kode) }, enabled = n > 0) { Text("−") }
                        Text("$n")
                        TextButton(onClick = { cart[b.kode] = n + 1 }, enabled = n < b.stok) { Text("+") }
                    }
                }
            }
        }
        Button(
            enabled = total > 0,
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            onClick = {
                buka(Form("Total Rp$total", listOf(Isian("Tanggal", hariIni()), Isian("Uang dibayar"))) { v ->
                    val item = barang.mapNotNull { b -> cart[b.kode]?.let { Item(b.kode, it) } }
                    vm.jalankan(Aksi.Jual(v[0], item, v[1].angka())).also { if (it) cart.clear() }
                })
            },
        ) { Text("Bayar Rp$total") }
    }
}

private fun isianBarang(b: Barang?) = listOf(
    Isian("Nama", b?.nama ?: ""), Isian("Kategori", b?.kategori ?: ""),
    Isian("Harga beli", b?.hargaBeli?.toString() ?: ""), Isian("Harga jual", b?.hargaJual?.toString() ?: ""),
    Isian("Stok", b?.stok?.toString() ?: ""), Isian("Stok minimum", b?.stokMin?.toString() ?: ""),
)
private fun barangDari(kode: String, v: List<String>) = Barang(kode, v[0], v[1], v[2].angka(), v[3].angka(), v[4].angka(), v[5].angka())

private fun formBarang(vm: AppViewModel, b: Barang?) = Form(b?.kode ?: "Barang baru", isianBarang(b)) {
    vm.jalankan(Aksi.SimpanBarang(barangDari(b?.kode ?: "", it)))
}
private fun formMasuk(vm: AppViewModel) = Form("Barang masuk", listOf(
    Isian("Kode (kosong = barang baru)"), Isian("Jumlah (barang lama)"), Isian("Tanggal", hariIni()),
    Isian("Supplier"), Isian("Keterangan"),
) + isianBarang(null).map { Isian("Baru: ${it.label}") }) { v ->
    val b = if (v[0].isEmpty()) barangDari("", v.drop(5)) else Barang(v[0], "", "", 0, 0, 0, 0)
    vm.jalankan(Aksi.Masuk(b, v[1].angka(), v[2], v[3], v[4]))
}
private fun formKeluar(vm: AppViewModel) = Form("Barang keluar", listOf(
    Isian("Kode"), Isian("Jumlah"), Isian("Jenis", "Rusak", listOf("Rusak", "Retur", "Lainnya")),
    Isian("Tanggal", hariIni()), Isian("Keterangan"),
)) { v -> vm.jalankan(Aksi.Keluar(v[0], v[1].angka(), v[2], v[3], v[4])) }

private fun formAkun(vm: AppViewModel, a: Pengguna?) = Form(a?.username ?: "Akun baru", listOfNotNull(
    Isian("Username", a?.username ?: ""), Isian("Password" + if (a != null) " (kosong = tetap)" else ""),
    Isian("Nama", a?.nama ?: ""),
    if (a == null) Isian("Role", "Kasir", listOf("Admin", "Kasir", "Gudang")) else null,
)) { v -> vm.jalankan(Aksi.SimpanPengguna(a?.username ?: "", v[0], v[1], v[2], a?.role ?: v[3])) }
