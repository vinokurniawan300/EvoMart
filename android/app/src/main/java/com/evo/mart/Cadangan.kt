package com.evo.mart

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import java.time.LocalDate

@Composable
fun CadanganData(vm: AppViewModel, buka: (Form) -> Unit) {
    val resolver = LocalContext.current.contentResolver
    val simpan = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val data = vm.ekspor() ?: return@rememberLauncherForActivityResult
        val ok = runCatching { resolver.openOutputStream(uri, "wt")!!.use { it.write(data.toByteArray()) } }.isSuccess
        vm.info(if (ok) "Data berhasil diekspor" else "Gagal menulis file")
    }
    val muat = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val isi = runCatching { resolver.openInputStream(uri)!!.bufferedReader().use { it.readText() } }.getOrNull()
        if (isi == null) vm.info("Gagal membaca file")
        else buka(Form("Ganti semua data dengan isi file ini?", emptyList()) { vm.impor(isi) })
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(onClick = { simpan.launch("evomart-${LocalDate.now()}.json") }) { Text("Ekspor data") }
        OutlinedButton(onClick = { muat.launch(arrayOf("application/json", "application/octet-stream", "text/plain")) }) { Text("Impor data") }
    }
}
