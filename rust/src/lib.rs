use serde::{Deserialize, Serialize};
use sha2::{Digest, Sha256};
use std::{collections::HashMap, fs, path::PathBuf, sync::Mutex};
uniffi::setup_scaffolding!();

#[derive(Debug, uniffi::Error)]
pub enum Galat { Pesan { pesan: String } }
impl std::fmt::Display for Galat {
    fn fmt(&self, f: &mut std::fmt::Formatter) -> std::fmt::Result {
        let Galat::Pesan { pesan } = self;
        f.write_str(pesan)
    }
}
impl std::error::Error for Galat {}
fn galat(s: &str) -> Galat { Galat::Pesan { pesan: s.into() } }
fn wajib(ok: bool, s: &str) -> Result<(), Galat> { if ok { Ok(()) } else { Err(galat(s)) } }

#[derive(Clone, Serialize, Deserialize, uniffi::Record)]
pub struct Pengguna { pub username: String, pub nama: String, pub role: String }
#[derive(Clone, Serialize, Deserialize)]
struct Akun { info: Pengguna, sandi: String }
#[derive(Clone, Serialize, Deserialize, uniffi::Record)]
pub struct Barang { pub kode: String, pub nama: String, pub kategori: String, pub harga_beli: i64, pub harga_jual: i64, pub stok: i64, pub stok_min: i64 }
#[derive(uniffi::Record)]
pub struct Item { pub kode: String, pub jumlah: i64 }
#[derive(Clone, Serialize, Deserialize)]
struct Jual { nomor: String, tanggal: String, kasir: String, total: i64, item: Vec<(String, i64)> }
#[derive(Clone, Serialize, Deserialize)]
struct Mutasi { masuk: bool, jumlah: i64, teks: String, #[serde(default)] belanja: i64 }
#[derive(uniffi::Record)]
pub struct Laporan { pub teks: String, pub penjualan_kotor: i64, pub belanja_stok: i64, pub omzet_bersih: i64 }
#[derive(Clone, Default, Serialize, Deserialize)]
struct Db { akun: Vec<Akun>, barang: Vec<Barang>, jual: Vec<Jual>, mutasi: Vec<Mutasi> }

#[derive(Serialize, Deserialize)]
struct Cadangan { aplikasi: String, versi: u32, data: Db }

#[derive(uniffi::Enum)]
pub enum Aksi {
    SimpanPengguna { asal: String, username: String, sandi: String, nama: String, role: String },
    HapusPengguna { username: String },
    SimpanBarang { barang: Barang },
    HapusBarang { kode: String },
    Jual { tanggal: String, item: Vec<Item>, bayar: i64 },
    Masuk { barang: Barang, jumlah: i64, tanggal: String, supplier: String, ket: String },
    Keluar { kode: String, jumlah: i64, jenis: String, tanggal: String, ket: String },
}
#[derive(uniffi::Record)]
pub struct Snapshot { pub pengguna: Vec<Pengguna>, pub barang: Vec<Barang>, pub riwayat: Vec<String> }

fn hash(s: &str) -> String { format!("{:x}", Sha256::digest(s.as_bytes())) }
fn cek_tanggal(t: &str) -> Result<(), Galat> {
    let p: Vec<u32> = t.split('-').filter_map(|x| x.parse().ok()).collect();
    let ok = t.len() == 10 && p.len() == 3 && (1..=12).contains(&p[1]) && {
        let kabisat = p[0].is_multiple_of(4) && (!p[0].is_multiple_of(100) || p[0].is_multiple_of(400));
        let maks = match p[1] { 2 => 28 + kabisat as u32, 4 | 6 | 9 | 11 => 30, _ => 31 };
        (1..=maks).contains(&p[2])
    };
    wajib(ok, "Tanggal harus YYYY-MM-DD yang valid")
}
fn cari(db: &Db, kode: &str) -> Result<usize, Galat> {
    db.barang.iter().position(|b| b.kode.eq_ignore_ascii_case(kode)).ok_or_else(|| galat("Kode barang tidak ditemukan"))
}
fn simpan_barang(db: &mut Db, mut b: Barang) -> Result<usize, Galat> {
    wajib(!b.nama.trim().is_empty() && !b.kategori.trim().is_empty(), "Nama dan kategori wajib diisi")?;
    wajib([b.harga_beli, b.harga_jual, b.stok, b.stok_min].iter().all(|n| *n >= 0), "Angka tidak boleh negatif")?;
    if b.kode.is_empty() {
        let n = db.barang.iter().filter_map(|x| x.kode[1..].parse::<u32>().ok()).max().unwrap_or(0);
        b.kode = format!("B{:03}", n + 1);
        db.barang.push(b);
        Ok(db.barang.len() - 1)
    } else {
        let i = cari(db, &b.kode)?;
        db.barang[i] = b;
        Ok(i)
    }
}

fn terapkan(db: &mut Db, u: &Pengguna, aksi: Aksi) -> Result<String, Galat> {
    let boleh: &[&str] = match aksi {
        Aksi::Jual { .. } => &["Admin", "Kasir"],
        Aksi::Masuk { .. } | Aksi::Keluar { .. } => &["Admin", "Gudang"],
        _ => &["Admin"],
    };
    wajib(boleh.contains(&u.role.as_str()), "Akses ditolak")?;
    match aksi {
        Aksi::SimpanPengguna { asal, username, sandi, nama, role } => {
            let role = ["Admin", "Kasir", "Gudang"].into_iter().find(|r| r.eq_ignore_ascii_case(&role)).ok_or_else(|| galat("Role tidak valid"))?.to_string();
            wajib(!nama.trim().is_empty(), "Nama wajib diisi")?;
            if asal.is_empty() {
                wajib(!username.trim().is_empty() && !sandi.is_empty(), "Username dan password wajib diisi")?;
                wajib(db.akun.iter().all(|a| a.info.username != username), "Username sudah digunakan")?;
                db.akun.push(Akun { info: Pengguna { username, nama, role }, sandi: hash(&sandi) });
            } else {
                let a = db.akun.iter_mut().find(|a| a.info.username == asal).ok_or_else(|| galat("Pengguna tidak ditemukan"))?;
                a.info.nama = nama;
                // Seperti versi Python, role tidak diubah saat edit.
                if !sandi.is_empty() { a.sandi = hash(&sandi); }
            }
        }
        Aksi::HapusPengguna { username } => {
            wajib(username != u.username, "Tidak bisa menghapus akun yang sedang login")?;
            let admin = db.akun.iter().filter(|a| a.info.role == "Admin").count();
            wajib(!db.akun.iter().any(|a| a.info.username == username && a.info.role == "Admin" && admin <= 1), "Tidak bisa menghapus admin terakhir")?;
            db.akun.retain(|a| a.info.username != username);
        }
        Aksi::SimpanBarang { barang } => { simpan_barang(db, barang)?; }
        Aksi::HapusBarang { kode } => { let i = cari(db, &kode)?; db.barang.remove(i); }
        Aksi::Jual { tanggal, item, bayar } => {
            cek_tanggal(&tanggal)?;
            wajib(!item.is_empty(), "Keranjang kosong")?;
            let (mut total, mut rinci, mut baris) = (0, vec![], String::new());
            for it in item {
                let i = cari(db, &it.kode)?;
                let b = &mut db.barang[i];
                wajib(it.jumlah > 0 && it.jumlah <= b.stok, &format!("Stok {} tidak mencukupi", b.nama))?;
                b.stok -= it.jumlah;
                let sub = it.jumlah * b.harga_jual;
                total += sub;
                baris += &format!("{}\n  {} x Rp{} = Rp{}\n", b.nama, it.jumlah, b.harga_jual, sub);
                rinci.push((b.nama.clone(), it.jumlah));
            }
            wajib(bayar >= total, &format!("Uang kurang. Total Rp{total}"))?;
            let nomor = format!("TRX{:03}", db.jual.len() + 1);
            let struk = format!("EVOMART\n{nomor}  {tanggal}\nKasir: {}\n\n{baris}\nTOTAL   Rp{total}\nBAYAR   Rp{bayar}\nKEMBALI Rp{}", u.nama, bayar - total);
            db.jual.push(Jual { nomor, tanggal, kasir: u.nama.clone(), total, item: rinci });
            return Ok(struk);
        }
        Aksi::Masuk { barang, jumlah, tanggal, supplier, ket } => {
            cek_tanggal(&tanggal)?;
            wajib(!supplier.trim().is_empty(), "Supplier wajib diisi")?;
            let (i, n) = if barang.kode.is_empty() {
                let n = barang.stok;
                (simpan_barang(db, barang)?, n)
            } else {
                wajib(jumlah > 0, "Jumlah minimal 1")?;
                wajib(barang.harga_beli >= 0 && barang.harga_jual >= 0, "Harga tidak boleh negatif")?;
                let i = cari(db, &barang.kode)?;
                let b = &mut db.barang[i];
                b.stok = b.stok.checked_add(jumlah).ok_or_else(|| galat("Jumlah terlalu besar"))?;
                // 0 = harga tidak diisi, pakai harga lama
                if barang.harga_beli > 0 { b.harga_beli = barang.harga_beli; }
                if barang.harga_jual > 0 { b.harga_jual = barang.harga_jual; }
                (i, jumlah)
            };
            if n > 0 {
                let teks = format!("MSK {tanggal} · {} +{n} · {supplier} · {} {ket}", db.barang[i].nama, u.nama);
                let belanja = n.checked_mul(db.barang[i].harga_beli).ok_or_else(|| galat("Total belanja terlalu besar"))?;
                db.mutasi.push(Mutasi { masuk: true, jumlah: n, teks, belanja });
            }
        }
        Aksi::Keluar { kode, jumlah, jenis, tanggal, ket } => {
            cek_tanggal(&tanggal)?;
            let i = cari(db, &kode)?;
            let b = &mut db.barang[i];
            wajib(jumlah > 0 && jumlah <= b.stok, "Jumlah tidak valid atau melebihi stok")?;
            b.stok -= jumlah;
            let teks = format!("KLR {tanggal} · {} -{jumlah} · {jenis} · {} {ket}", b.nama, u.nama);
            db.mutasi.push(Mutasi { masuk: false, jumlah, teks, belanja: 0 });
        }
    }
    Ok("Berhasil disimpan".into())
}

#[derive(uniffi::Object)]
pub struct Toko { path: PathBuf, isi: Mutex<(Db, Option<Pengguna>)> }

fn awal() -> Db {
    let akun = [("admin", "admin123", "Admin", "Administrator Toko"), ("kasir1", "kasir123", "Kasir", "Siti Kasir"), ("gudang1", "gudang123", "Gudang", "Budi Gudang")]
        .map(|(u, p, r, n)| Akun { info: Pengguna { username: u.into(), nama: n.into(), role: r.into() }, sandi: hash(p) }).into();
    let barang = [("B001", "Indomie Goreng", "Makanan", 2500, 3000, 100, 20), ("B002", "Aqua 600ml", "Minuman", 2000, 3000, 80, 15), ("B003", "Roti Tawar", "Makanan", 8000, 11000, 15, 10), ("B004", "Pulpen Standard", "ATK", 1500, 2500, 5, 10)]
        .map(|(k, n, c, hb, hj, s, m)| Barang { kode: k.into(), nama: n.into(), kategori: c.into(), harga_beli: hb, harga_jual: hj, stok: s, stok_min: m }).into();
    Db { akun, barang, ..Default::default() }
}

fn periksa(db: &Db) -> Result<(), Galat> {
    let mut nama = std::collections::HashSet::new();
    wajib(db.akun.iter().all(|a| !a.info.username.is_empty() && nama.insert(&a.info.username) && ["Admin", "Kasir", "Gudang"].contains(&a.info.role.as_str())), "Data akun tidak valid")?;
    wajib(db.akun.iter().any(|a| a.info.role == "Admin"), "Cadangan tidak punya akun Admin")?;
    let mut kode = std::collections::HashSet::new();
    wajib(db.barang.iter().all(|b| b.kode.strip_prefix('B').is_some_and(|n| n.parse::<u32>().is_ok_and(|n| n < u32::MAX)) && kode.insert(&b.kode) && [b.harga_beli, b.harga_jual, b.stok, b.stok_min].iter().all(|n| *n >= 0)), "Data barang tidak valid")
}

impl Toko {
    fn tulis(&self, db: &Db) -> Result<(), Galat> {
        let tmp = self.path.with_extension("tmp");
        serde_json::to_vec(db).ok().and_then(|b| fs::write(&tmp, b).ok()).and_then(|_| fs::rename(&tmp, &self.path).ok()).ok_or_else(|| galat("Gagal menyimpan"))
    }
    fn hanya_admin(u: &Option<Pengguna>) -> Result<(), Galat> {
        wajib(u.as_ref().is_some_and(|u| u.role == "Admin"), "Akses ditolak")
    }
}

#[uniffi::export]
impl Toko {
    pub fn ekspor(&self) -> Result<String, Galat> {
        let g = self.isi.lock().unwrap();
        Self::hanya_admin(&g.1)?;
        serde_json::to_string(&Cadangan { aplikasi: "evomart".into(), versi: 1, data: g.0.clone() }).map_err(|_| galat("Gagal mengekspor"))
    }
    /// Mengganti seluruh data, lalu logout.
    pub fn impor(&self, json: String) -> Result<(), Galat> {
        let mut g = self.isi.lock().unwrap();
        Self::hanya_admin(&g.1)?;
        let c: Cadangan = serde_json::from_str(&json).map_err(|_| galat("File bukan cadangan EvoMart"))?;
        wajib(c.aplikasi == "evomart" && c.versi == 1, "Versi cadangan tidak didukung")?;
        periksa(&c.data)?;
        self.tulis(&c.data)?;
        *g = (c.data, None);
        Ok(())
    }

    #[uniffi::constructor]
    pub fn new(dir: String) -> Result<Self, Galat> {
        let path = PathBuf::from(dir).join("evomart.json");
        let db = match fs::read(&path) {
            Ok(b) => serde_json::from_slice(&b).map_err(|_| galat("Data rusak"))?,
            Err(e) if e.kind() == std::io::ErrorKind::NotFound => awal(),
            Err(_) => return Err(galat("Data tidak bisa dibaca")),
        };
        Ok(Self { path, isi: Mutex::new((db, None)) })
    }
    pub fn login(&self, username: String, sandi: String) -> Result<Pengguna, Galat> {
        let mut g = self.isi.lock().unwrap();
        let u = g.0.akun.iter().find(|a| a.info.username == username && a.sandi == hash(&sandi)).map(|a| a.info.clone()).ok_or_else(|| galat("Username atau password salah"))?;
        g.1 = Some(u.clone());
        Ok(u)
    }
    pub fn logout(&self) { self.isi.lock().unwrap().1 = None; }
    pub fn jalankan(&self, aksi: Aksi) -> Result<String, Galat> {
        let mut g = self.isi.lock().unwrap();
        let u = g.1.clone().ok_or_else(|| galat("Belum login"))?;
        let mut baru = g.0.clone(); // gagal di tengah = data lama tetap utuh
        let hasil = terapkan(&mut baru, &u, aksi)?;
        self.tulis(&baru)?;
        g.0 = baru;
        Ok(hasil)
    }
    pub fn snapshot(&self) -> Snapshot {
        let g = self.isi.lock().unwrap();
        let admin = g.1.as_ref().is_some_and(|u| u.role == "Admin");
        Snapshot {
            pengguna: if admin { g.0.akun.iter().map(|a| a.info.clone()).collect() } else { vec![] },
            barang: g.0.barang.clone(),
            riwayat: g.0.mutasi.iter().rev().map(|m| m.teks.clone()).collect(),
        }
    }
    pub fn laporan(&self, dari: String, sampai: String) -> Result<Laporan, Galat> {
        for t in [&dari, &sampai] { if !t.is_empty() { cek_tanggal(t)?; } }
        let g = self.isi.lock().unwrap();
        let role = g.1.as_ref().map(|u| u.role.clone()).unwrap_or_default();
        wajib(role == "Admin" || role == "Gudang", "Akses ditolak")?;
        let db = &g.0;
        let jumlah = |masuk: bool| db.mutasi.iter().filter(|m| m.masuk == masuk).map(|m| m.jumlah).sum::<i64>();
        let terjual: i64 = db.jual.iter().flat_map(|j| &j.item).map(|i| i.1).sum();
        let menipis = db.barang.iter().filter(|b| b.stok <= b.stok_min).count();
        let mut out = format!("STOK & GUDANG\nMasuk: {}\nKeluar non-penjualan: {}\nTerjual: {terjual}\nBarang menipis: {menipis}\n", jumlah(true), jumlah(false));
        let dalam = |t: &str| (dari.is_empty() || t >= dari.as_str()) && (sampai.is_empty() || t <= sampai.as_str());
        // teks mutasi: "MSK tanggal · ..."
        let belanja_stok: i64 = db.mutasi.iter().filter(|m| m.masuk && dalam(m.teks.split(' ').nth(1).unwrap_or(""))).map(|m| m.belanja).sum();
        if role == "Admin" {
            let (mut total, mut n, mut laris) = (0, 0, HashMap::<&str, i64>::new());
            out += "\nPENJUALAN\n";
            for j in db.jual.iter().filter(|j| dalam(&j.tanggal)) {
                let qty: i64 = j.item.iter().map(|i| i.1).sum();
                out += &format!("{} {} {} · {qty} item · Rp{}\n", j.nomor, j.tanggal, j.kasir, j.total);
                total += j.total;
                n += 1;
                for (nama, q) in &j.item { *laris.entry(nama).or_default() += q; }
            }
            let mut laris: Vec<_> = laris.into_iter().collect();
            laris.sort_by_key(|x| std::cmp::Reverse(x.1));
            out += &format!("Transaksi: {n}\nPendapatan: Rp{total}\n\nTERLARIS\n");
            for (i, (nama, q)) in laris.iter().take(5).enumerate() { out += &format!("{}. {nama}: {q}\n", i + 1); }
        }
        let penjualan_kotor: i64 = if role == "Admin" { db.jual.iter().filter(|j| dalam(&j.tanggal)).map(|j| j.total).sum() } else { 0 };
        Ok(Laporan { teks: out, penjualan_kotor, belanja_stok, omzet_bersih: penjualan_kotor - belanja_stok })
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn restok_memotong_omzet() {
        let dir = std::env::temp_dir().join(format!("evomart-test-{}", std::process::id()));
        fs::create_dir_all(&dir).unwrap();
        let toko = Toko::new(dir.to_string_lossy().into()).unwrap();
        toko.login("admin".into(), "admin123".into()).unwrap();
        let barang = Barang { kode: "B004".into(), nama: String::new(), kategori: String::new(), harga_beli: 1500, harga_jual: 3000, stok: 0, stok_min: 0 };
        toko.jalankan(Aksi::Masuk { barang, jumlah: 20, tanggal: "2027-01-01".into(), supplier: "A".into(), ket: String::new() }).unwrap();
        let b = &toko.snapshot().barang[3];
        assert_eq!((b.stok, b.harga_jual), (25, 3000));
        let l = toko.laporan("2027-01-01".into(), "2027-01-01".into()).unwrap();
        assert_eq!((l.penjualan_kotor, l.belanja_stok, l.omzet_bersih), (0, 30000, -30000));
        fs::remove_dir_all(dir).unwrap();
    }

    #[test]
    fn ekspor_lalu_impor() {
        let dir = std::env::temp_dir().join(format!("evomart-cadangan-{}", std::process::id()));
        fs::create_dir_all(&dir).unwrap();
        let toko = Toko::new(dir.to_string_lossy().into()).unwrap();
        assert!(toko.ekspor().is_err());
        toko.login("admin".into(), "admin123".into()).unwrap();
        let cadangan = toko.ekspor().unwrap();
        toko.jalankan(Aksi::HapusBarang { kode: "B001".into() }).unwrap();
        assert!(toko.impor("{}".into()).is_err());
        toko.impor(cadangan).unwrap();
        assert_eq!(toko.snapshot().barang.len(), 4);
        assert!(toko.ekspor().is_err()); // sudah logout
        fs::remove_dir_all(dir).unwrap();
    }
}
