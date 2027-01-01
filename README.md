&lt;div align=&quot;center&quot;&gt;
<img src="banner.png" alt="EvoMart Banner" width="100%" />


# EvoMart

**Aplikasi Kasir & Manajemen Toko berbasis Rust + Jetpack Compose Material 3 Expressive**

[Release](https://www.google.com/search?q=https%3A%2F%2Fgithub.com%2Fvinokurniawan300%2FEvoMart%2Freleases)





Kelola kasir, katalog barang, stok gudang, laporan omzet, dan akun pegawai dalam satu aplikasi Android modern dengan dukungan **Dynamic Color Palette (Material You)** dan **Themed Icon**.

[Unduh Rilis Terbaru](https://www.google.com/search?q=https%3A%2F%2Fgithub.com%2Fvinokurniawan300%2FEvoMart%2Freleases%2Flatest) · [Laporkan Bug](https://www.google.com/search?q=https%3A%2F%2Fgithub.com%2Fvinokurniawan300%2FEvoMart%2Fissues)

&lt;/div&gt;

---

## Fitur Utama

- **Kasir (POS)** — Pencarian barang & ikon scan barcode, filter kategori cepat, stepper kuantitas `- / +` interaktif, indikator stok menipis (`LinearWavyProgressIndicator`), serta *floating checkout bar* dengan `SplitButtonLayout`.
- **Manajemen Barang** — Ringkasan jumlah produk dan peringatan restok, tombol edit/hapus praktis, `ExtendedFloatingActionButton` untuk tambah produk, dan ikon kategori otomatis (`CategoryBadge` dengan *keyword mapping* + monogram inisial berwarna).
- **Gudang & Mutasi Stok** — Toggle **Barang masuk / Barang keluar**, `ModalBottomSheet` **Catat Barang Masuk** yang memisahkan mode **Barang lama** dan **Barang baru**, input harga beli & harga jual, serta kalkulasi otomatis **total belanja stok** yang memotong omzet.
- **Laporan Keuangan** — Filter rentang tanggal cepat, ringkasan KPI (**Omzet bersih**, **Penjualan kotor**, **Belanja stok**, dan **Transaksi**), grafik tren penjualan, serta daftar produk terlaris.
- **Manajemen Akun & Peran** — Kelola pengguna berdasarkan peran (**Admin**, **Kasir**, dan **Gudang**) dengan avatar monogram dan pencarian cepat.
- **Tampilan Native Material 3 Expressive** — Menggunakan `MaterialExpressiveTheme`, fisika gerak `MotionScheme.expressive()`, adaptive icon dengan layer *monochrome* (Android 13+), dan *dynamic color* otomatis (Android 12+).

---

## Arsitektur & Struktur Proyek

EvoMart menggabungkan inti logika bisnis yang cepat dan aman di **Rust** dengan antarmuka native **Jetpack Compose** di Android:

```text
EvoMart/
├── .github/workflows/    # Otomasi build APK & CI melalui GitHub Actions
├── android/              # Aplikasi Android (Kotlin + Jetpack Compose M3 Expressive)
├── rust/                 # Rust core (logika bisnis, mutasi stok, laporan)
├── build.sh              # Skrip build pustaka native Rust & APK debug
└── pasang-kunci.sh       # Skrip konfigurasi signing / kunci aplikasi
```

---

## Prasyarat

- **Rust** (`rustup` dan `cargo`)
- **cargo-ndk**
- **Android SDK 37** & **NDK 28+**
- **JDK 17+**
- **Gradle 9.3+**

---

## Cara Build

1. **Clone repositori**
   ```bash
   git clone https://github.com/vinokurniawan300/EvoMart.git
   cd EvoMart
   ```

2. **Pasang target Android Rust & `cargo-ndk`**
   ```bash
   rustup target add aarch64-linux-android x86_64-linux-android
   cargo install cargo-ndk
   ```

3. **Jalankan skrip build**
   ```bash
   chmod +x build.sh
   ./build.sh
   ```

Hasil APK debug akan tersedia di:
```text
android/app/build/outputs/apk/debug/
```

---

## Akun Awal (Default)

| Peran | Username | Password |
| :--- | :--- | :--- |
| **Administrator Toko** | `admin` | `admin123` |
| **Kasir** | `kasir1` | `kasir123` |
| **Gudang** | `gudang1` | `gudang123` |

> Pastikan segera mengganti password bawaan jika aplikasi digunakan untuk operasional toko nyata.

---

## Unduh APK

Tidak ingin build dari kode sumber? Ambil APK rilis siap pasang langsung dari halaman [GitHub Releases](https://www.google.com/search?q=https%3A%2F%2Fgithub.com%2Fvinokurniawan300%2FEvoMart%2Freleases%2Flatest) (**EvoMart 1.0.0**).

---

&lt;div align=&quot;center&quot;&gt;

Dibuat dengan **Rust** & **Jetpack Compose Material 3 Expressive** oleh [@vinokurniawan300](https://www.google.com/search?q=https%3A%2F%2Fgithub.com%2Fvinokurniawan300)

&lt;/div&gt;
