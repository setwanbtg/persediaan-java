package com.persediaan.app.model;

/** Ringkasan saldo persediaan per kode barang untuk laporan. */
public class SaldoBarang {
    private final int barangId;
    private final String kodeBarang;
    private final String namaBarang;
    private final String satuan;
    private final double totalJumlah;
    private final double totalNilai;

    public SaldoBarang(int barangId, String kodeBarang, String namaBarang, String satuan,
                        double totalJumlah, double totalNilai) {
        this.barangId = barangId;
        this.kodeBarang = kodeBarang;
        this.namaBarang = namaBarang;
        this.satuan = satuan;
        this.totalJumlah = totalJumlah;
        this.totalNilai = totalNilai;
    }

    public double getHargaRataRata() {
        return totalJumlah == 0 ? 0 : totalNilai / totalJumlah;
    }

    public int getBarangId() { return barangId; }
    public String getKodeBarang() { return kodeBarang; }
    public String getNamaBarang() { return namaBarang; }
    public String getSatuan() { return satuan; }
    public double getTotalJumlah() { return totalJumlah; }
    public double getTotalNilai() { return totalNilai; }
}
