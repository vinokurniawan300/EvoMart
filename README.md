<div align="center">

<img src="docs/icon.svg" width="128" alt="Ikon EvoMart">

<h1>EvoMart</h1>

<p><b>Kelola toko lebih cepat.</b><br>Aplikasi kasir dan stok Android yang berjalan sepenuhnya offline.</p>

![Android](https://img.shields.io/badge/Android-8.0%2B-3DDC84?logo=android&logoColor=white)
![Rust](https://img.shields.io/badge/Core-Rust-000000?logo=rust&logoColor=white)
![Compose](https://img.shields.io/badge/UI-Jetpack%20Compose-4285F4?logo=jetpackcompose&logoColor=white)
![Material 3](https://img.shields.io/badge/Material%203-Expressive-6750A4?logo=materialdesign&logoColor=white)

[**⬇️ Unduh rilis terbaru**](../../releases/latest)

</div>

---

## ✨ Fitur

| Menu | Yang bisa dilakukan |
|---|---|
| 🛒 **Kasir** | Cari atau scan barang, filter kategori, keranjang, bayar Tunai/QRIS, simpan draft |
| 📦 **Barang** | Tambah, ubah, hapus, dan pantau stok menipis |
| 🏬 **Gudang** | Catat barang masuk dan keluar beserta riwayatnya |
| 📊 **Laporan** | Omzet bersih, jumlah transaksi, tren penjualan, produk terlaris |
| 👤 **Akun** | Kelola pengguna dan peran |

Tampilan mengikuti warna wallpaper (Material You, Android 12+), mendukung mode terang dan gelap.

> **Catatan:** QRIS hanya mencatat pembayaran sejumlah total, tanpa verifikasi. Scan barcode mencocokkan **kode barang** dan membutuhkan Google Play services.

## 🔐 Peran & akun awal

| Peran | Akses | Username | Password |
|---|---|---|---|
| Admin | Semua menu | `admin` | `admin123` |
| Kasir | Kasir, Barang (lihat) | `kasir1` | `kasir123` |
| Gudang | Gudang, Barang (lihat), Laporan stok | `gudang1` | `gudang123` |

⚠️ **Segera ganti password bawaan** lewat menu **Akun** sebelum dipakai sungguhan.

## 🧱 Arsitektur

```mermaid
flowchart LR
    UI["Jetpack Compose<br/>(Kotlin)"] <-->|UniFFI| Core["Logika bisnis<br/>(Rust)"]
    Core <--> Data[("evomart.json<br/>di perangkat")]
```

```text
EvoMart/
├── rust/                 # logika bisnis dan test
├── android/              # aplikasi Compose
├── .github/workflows/    # build APK dan rilis otomatis
└── build.sh              # build lengkap
```

## 🚀 Build

**Lewat GitHub Actions:** push ke `main`, lalu unduh artifact `EvoMart-debug` dari tab **Actions**.

**Di komputer:** butuh Rust, JDK 17, Gradle 9.3.1, Android SDK 37, dan NDK 28.

```bash
rustup target add aarch64-linux-android x86_64-linux-android
cargo install cargo-ndk
./build.sh            # APK debug
```

## 📦 Rilis

Isi secret `KEYSTORE_BASE64` dan `KEYSTORE_PASSWORD` (alias kunci: `evomart`), lalu push tag:

```bash
git tag v1.0.0
git push origin v1.0.0
```

APK bertanda tangan akan muncul di halaman **Releases**. Jangan pernah meng-commit file keystore.
