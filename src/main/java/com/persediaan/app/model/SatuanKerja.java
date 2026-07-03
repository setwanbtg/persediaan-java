package com.persediaan.app.model;

/**
 * Profil Satuan Kerja (instansi). Berbeda dari versi Flutter asli yang
 * memakai hierarki berjenjang UAPB -> UAPPB-E1 -> UAPPB-Wilayah -> UAKPB,
 * di versi Java ini disederhanakan menjadi satu profil instansi tunggal
 * yang diisi lewat menu Pengaturan dan dipakai untuk kop laporan saja
 * (tidak lagi jadi referensi wajib pada transaksi).
 */
public class SatuanKerja {
    private Integer id;
    private String kodeSatker;
    private String namaSatker;
    private String alamat;
    private String keterangan;

    public SatuanKerja() {
    }

    public SatuanKerja(Integer id, String kodeSatker, String namaSatker, String alamat, String keterangan) {
        this.id = id;
        this.kodeSatker = kodeSatker;
        this.namaSatker = namaSatker;
        this.alamat = alamat;
        this.keterangan = keterangan;
    }

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }

    public String getKodeSatker() { return kodeSatker; }
    public void setKodeSatker(String kodeSatker) { this.kodeSatker = kodeSatker; }

    public String getNamaSatker() { return namaSatker; }
    public void setNamaSatker(String namaSatker) { this.namaSatker = namaSatker; }

    public String getAlamat() { return alamat; }
    public void setAlamat(String alamat) { this.alamat = alamat; }

    public String getKeterangan() { return keterangan; }
    public void setKeterangan(String keterangan) { this.keterangan = keterangan; }
}
