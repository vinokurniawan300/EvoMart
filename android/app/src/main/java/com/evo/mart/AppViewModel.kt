package com.evo.mart

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.evo.mart.core.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

data class UiState(val user: Pengguna? = null, val data: Snapshot? = null, val pesan: String? = null)

class AppViewModel(app: Application) : AndroidViewModel(app) {
    private val toko = Toko(app.filesDir.path)
    val state = MutableStateFlow(UiState())

    private fun coba(blok: () -> Unit): Boolean = try {
        blok(); true
    } catch (e: Galat.Pesan) {
        state.update { it.copy(pesan = e.pesan) }; false
    }

    fun login(u: String, p: String) = coba {
        val user = toko.login(u.trim(), p)
        state.value = UiState(user, toko.snapshot())
    }
    fun logout() { toko.logout(); state.value = UiState() }
    fun jalankan(a: Aksi) = coba {
        val hasil = toko.jalankan(a)
        state.update { it.copy(data = toko.snapshot(), pesan = hasil) }
    }
    fun laporan(dari: String, sampai: String): Laporan? {
        var hasil: Laporan? = null
        coba { hasil = toko.laporan(dari, sampai) }
        return hasil
    }
    fun ekspor(): String? {
        var hasil: String? = null
        coba { hasil = toko.ekspor() }
        return hasil
    }
    fun impor(json: String) = coba {
        toko.impor(json)
        state.value = UiState(pesan = "Data berhasil diimpor. Silakan login lagi.")
    }
    fun info(pesan: String) = state.update { it.copy(pesan = pesan) }
    fun tutupPesan() = state.update { it.copy(pesan = null) }
}
