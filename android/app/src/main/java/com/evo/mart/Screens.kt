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

class Isian(val label: String, awal: String = "", val opsi: List<String> = emptyList()) {
    val teks = TextFieldState(awal)
}
class Form(val judul: String, val isian: List<Isian>, val ok: (List<String>) -> Boolean)

internal fun hariIni() = LocalDate.now().toString()
internal fun String.angka() = trim().toLongOrNull() ?: -1L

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
        Login(vm)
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
                    IconButton(onClick = vm::logout) { Icon(Icons.Rounded.Close, "Logout") }
                })
            },
            bottomBar = {
                ShortNavigationBar {
                    tabs.forEach { t ->
                        val ikon = when (t) {
                            "Kasir" -> Icons.Rounded.ShoppingCart
                            "Barang" -> Icons.Rounded.Inventory2
                            "Gudang" -> Icons.Rounded.Warehouse
                            "Laporan" -> Icons.Rounded.DateRange
                            else -> Icons.Rounded.Person
                        }
                        val n = if (t == "Kasir") data.barang.sumOf { cart[it.kode] ?: 0L } else 0L
                        ShortNavigationBarItem(
                            selected = tab == t,
                            onClick = { tab = t },
                            icon = { BadgedBox(badge = { if (n > 0) Badge { Text("$n") } }) { Icon(ikon, null) } },
                            label = { Text(t) },
                        )
                    }
                }
            },
        ) { pad ->
            Box(Modifier.padding(pad).fillMaxSize()) {
                val buka: (Form) -> Unit = { form = it }
                when (tab) {
                    "Kasir" -> Kasir(vm, data.barang, cart, buka)
                    "Barang" -> LayarBarang(vm, data.barang, user.role == "Admin", buka)
                    "Gudang" -> LayarGudang(vm, data.riwayat, buka)
                    "Laporan" -> LayarLaporan(vm, data.barang)
                    else -> LayarAkun(vm, data.pengguna, buka)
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
        AlertDialog(onDismissRequest = vm::tutupPesan, text = { Text(rapikanRupiah(it)) }, confirmButton = { TextButton(onClick = vm::tutupPesan) { Text("Tutup") } })
    }
}

private fun isianBarang(b: Barang?) = listOf(
    Isian("Nama", b?.nama ?: ""), Isian("Kategori", b?.kategori ?: ""),
    Isian("Harga beli", b?.hargaBeli?.toString() ?: ""), Isian("Harga jual", b?.hargaJual?.toString() ?: ""),
    Isian("Stok", b?.stok?.toString() ?: ""), Isian("Stok minimum", b?.stokMin?.toString() ?: ""),
)
private fun barangDari(kode: String, v: List<String>) = Barang(kode, v[0], v[1], v[2].angka(), v[3].angka(), v[4].angka(), v[5].angka())

internal fun formBarang(vm: AppViewModel, b: Barang?) = Form(b?.kode ?: "Barang baru", isianBarang(b)) {
    vm.jalankan(Aksi.SimpanBarang(barangDari(b?.kode ?: "", it)))
}
internal fun formMasuk(vm: AppViewModel) = Form("Barang masuk", listOf(
    Isian("Kode (kosong = barang baru)"), Isian("Jumlah (barang lama)"), Isian("Tanggal", hariIni()),
    Isian("Supplier"), Isian("Keterangan"),
) + isianBarang(null).map { Isian("Baru: ${it.label}") }) { v ->
    val b = if (v[0].isEmpty()) barangDari("", v.drop(5)) else Barang(v[0], "", "", 0, 0, 0, 0)
    vm.jalankan(Aksi.Masuk(b, v[1].angka(), v[2], v[3], v[4]))
}
internal fun formKeluar(vm: AppViewModel) = Form("Barang keluar", listOf(
    Isian("Kode"), Isian("Jumlah"), Isian("Jenis", "Rusak", listOf("Rusak", "Retur", "Lainnya")),
    Isian("Tanggal", hariIni()), Isian("Keterangan"),
)) { v -> vm.jalankan(Aksi.Keluar(v[0], v[1].angka(), v[2], v[3], v[4])) }

internal fun formAkun(vm: AppViewModel, a: Pengguna?) = Form(a?.username ?: "Akun baru", listOfNotNull(
    Isian("Username", a?.username ?: ""), Isian("Password" + if (a != null) " (kosong = tetap)" else ""),
    Isian("Nama", a?.nama ?: ""),
    if (a == null) Isian("Role", "Kasir", listOf("Admin", "Kasir", "Gudang")) else null,
)) { v -> vm.jalankan(Aksi.SimpanPengguna(a?.username ?: "", v[0], v[1], v[2], a?.role ?: v[3])) }
