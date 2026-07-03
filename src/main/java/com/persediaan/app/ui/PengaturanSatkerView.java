package com.persediaan.app.ui;

import com.persediaan.app.model.SatuanKerja;
import com.persediaan.app.service.ReferensiRepository;
import com.persediaan.app.util.AlertUtil;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;

/**
 * Menu Pengaturan > Satuan Kerja. Menggantikan menu "Referensi Satker"
 * (hierarki UAPB/UAPPB-E1/UAPPB-Wilayah/UAKPB) pada versi Flutter asli.
 * Di sini hanya satu profil instansi yang disimpan, dipakai sebagai kop
 * laporan -- bukan lagi referensi wajib pada setiap transaksi.
 */
public class PengaturanSatkerView extends VBox {

    private final ReferensiRepository repo = new ReferensiRepository();

    public PengaturanSatkerView() {
        setSpacing(16);
        setPadding(new Insets(24));
        setMaxWidth(640);

        Label title = new Label("Pengaturan \u2014 Satuan Kerja");
        title.getStyleClass().add("page-title");

        Label desc = new Label("Data ini digunakan sebagai identitas instansi pada kop laporan. " +
                "Aplikasi ini bersifat single-instansi, sehingga tidak perlu dipilih ulang pada setiap transaksi.");
        desc.getStyleClass().add("muted-text");
        desc.setWrapText(true);

        VBox card = new VBox(14);
        card.getStyleClass().add("card");

        SatuanKerja existing = repo.getSatuanKerja();

        Label kodeLabel = new Label("Kode Satker");
        kodeLabel.getStyleClass().add("field-label");
        TextField kodeField = new TextField(existing != null ? existing.getKodeSatker() : "");

        Label namaLabel = new Label("Nama Satuan Kerja");
        namaLabel.getStyleClass().add("field-label");
        TextField namaField = new TextField(existing != null ? existing.getNamaSatker() : "");

        Label alamatLabel = new Label("Alamat (opsional)");
        alamatLabel.getStyleClass().add("field-label");
        TextArea alamatField = new TextArea(existing != null && existing.getAlamat() != null ? existing.getAlamat() : "");
        alamatField.setPrefRowCount(2);
        alamatField.setWrapText(true);

        Label ketLabel = new Label("Keterangan (opsional)");
        ketLabel.getStyleClass().add("field-label");
        TextField ketField = new TextField(existing != null && existing.getKeterangan() != null ? existing.getKeterangan() : "");

        Button saveBtn = new Button("Simpan Pengaturan");
        saveBtn.getStyleClass().add("btn-primary");
        saveBtn.setOnAction(e -> {
            if (kodeField.getText().isBlank() || namaField.getText().isBlank()) {
                AlertUtil.error("Kode dan nama satuan kerja wajib diisi.");
                return;
            }
            SatuanKerja sk = new SatuanKerja(
                    existing != null ? existing.getId() : null,
                    kodeField.getText().trim(),
                    namaField.getText().trim(),
                    alamatField.getText().trim().isEmpty() ? null : alamatField.getText().trim(),
                    ketField.getText().trim().isEmpty() ? null : ketField.getText().trim()
            );
            repo.saveSatuanKerja(sk);
            AlertUtil.info("Pengaturan satuan kerja berhasil disimpan.");
        });

        card.getChildren().addAll(
                kodeLabel, kodeField,
                namaLabel, namaField,
                alamatLabel, alamatField,
                ketLabel, ketField,
                saveBtn
        );

        getChildren().addAll(title, desc, card);
    }
}
