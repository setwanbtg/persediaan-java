# Aplikasi Persediaan (Java + JavaFX)

Hasil migrasi dari versi Flutter ke **Java 17 + JavaFX 21**, dengan database
lokal SQLite (via `sqlite-jdbc`) dan tampilan modern (sidebar navigasi, kartu,
tabel bergaya flat design).

## Perubahan dibanding versi Flutter

- **Menu "Referensi Satker" (hierarki UAPB → UAPPB-E1 → UAPPB-Wilayah → UAKPB)
  dihapus total.** Digantikan menu **Pengaturan → Satuan Kerja**, berupa satu
  profil instansi (Kode & Nama, opsional Alamat/Keterangan) yang nantinya
  dipakai sebagai kop laporan.
- **Kolom Kode Satuan Kerja dihapus dari CRUD transaksi** (Persediaan Masuk
  & Persediaan Keluar). Aplikasi kini bersifat **single-instansi** — seluruh
  saldo persediaan digabung, tidak lagi dipisah per satker.
- Logika inti (perhitungan FIFO, aturan tanggal buku berurutan, kartu
  persediaan, saldo) **dipertahankan persis** dari `fifo_service.dart`.
- State management ala `Provider`/`ChangeNotifier` digantikan pola singleton
  sederhana (`AuthService.getInstance()`), karena JavaFX tidak memerlukan
  state-management sekompleks Flutter untuk kasus ini.
- Menu "Manajemen User" yang di versi Flutter masih berupa stub (SnackBar),
  di versi ini sudah fungsional penuh (tambah user, reset password,
  nonaktifkan/aktifkan) karena `AuthService` memang sudah menyediakan operasinya.

## Struktur Proyek

```
src/main/java/com/persediaan/app/
  MainApp.java              -> entry point JavaFX
  db/DatabaseHelper.java    -> skema & koneksi SQLite (singleton)
  model/                    -> Barang, SatuanKerja, AppUser, JenisMasuk,
                                JenisKeluar, BatchMasuk-equivalent (implisit
                                dalam FifoService), KartuPersediaanRow, SaldoBarang
  service/
    FifoService.java          -> INTI logika FIFO (masuk, keluar, kartu, saldo)
    AuthService.java          -> login & manajemen user
    ReferensiRepository.java  -> CRUD barang & profil satuan kerja
    FifoException.java
  ui/
    LoginView.java
    MainLayout.java            -> shell sidebar + top bar + content area
    DashboardView.java
    BarangView.java            -> Referensi Barang
    PengaturanSatkerView.java  -> Pengaturan > Satuan Kerja
    UserManagementView.java    -> Administrasi > Manajemen User
    MasukView.java             -> Persediaan Masuk
    KeluarView.java            -> Persediaan Keluar
    SaldoView.java              -> Laporan Saldo Persediaan
    KartuPersediaanView.java    -> Laporan Kartu Persediaan
  util/Rupiah.java, AlertUtil.java
src/main/resources/css/app.css -> tema modern (sidebar biru, kartu, dsb.)
pom.xml
```

## Database

SQLite disimpan otomatis di:

- Windows: `%USERPROFILE%\AplikasiPersediaanJava\persediaan.db`
- Linux/macOS: `~/AplikasiPersediaanJava/persediaan.db`

Skema dibuat otomatis pada run pertama, lengkap dengan user admin default.

Login pertama kali:
- Username: `admin`
- Password: `admin`

## Cara Menjalankan

Prasyarat: **JDK 17+** dan **Maven 3.8+** terpasang (`java -version`,
`mvn -version`). Proyek ini di-generate di lingkungan sandbox tanpa akses
internet/Maven, sehingga **belum pernah dikompilasi**, silakan build di
mesin Anda sendiri melalui VSCode/terminal:

```bash
cd aplikasi-persediaan-java
mvn clean javafx:run
```

Atau untuk membuat jar executable (semua dependency dibundel via shade plugin):

```bash
mvn clean package
java -jar target/aplikasi-persediaan.jar
```

Jika VSCode Anda punya extension "Extension Pack for Java", cukup buka folder
ini, VSCode akan otomatis mendeteksi `pom.xml` dan mengunduh dependency
(JavaFX + sqlite-jdbc) dari Maven Central.

## Pengembangan Lanjutan yang Disarankan

- Export laporan (Saldo & Kartu Persediaan) ke PDF/Excel, misalnya dengan
  `org.apache.pdfbox` atau `org.apache.poi`.
- Migrasi saldo awal dari sistem lama (import CSV/Excel) lewat menu terpisah.
- Backup/restore database (`.db` file berada di folder `AplikasiPersediaanJava`
  pada home directory pengguna).
- Validasi & approval multi-level sebelum transaksi difinalisasi, jika
  dibutuhkan alur otorisasi.
- Jika suatu saat dibutuhkan multi-instansi kembali, kolom penghubung ke
  `satuan_kerja` bisa ditambahkan kembali ke `batch_masuk` &
  `transaksi_keluar` tanpa mengubah logika FIFO inti.
- Link ke Github