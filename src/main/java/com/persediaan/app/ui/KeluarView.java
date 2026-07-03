package com.persediaan.app.ui;

import com.persediaan.app.model.Barang;
import com.persediaan.app.model.JenisKeluar;
import com.persediaan.app.model.SaldoBarang;
import com.persediaan.app.service.FifoException;
import com.persediaan.app.service.FifoService;
import com.persediaan.app.service.ReferensiRepository;
import com.persediaan.app.util.AlertUtil;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.time.LocalDate;
import java.util.List;

/**
 * Layar Persediaan Keluar, padanan dari keluar_screen.dart. Field Satuan
 * Kerja (UAKPB) dihapus sesuai keputusan migrasi -- konsumsi FIFO
 * dihitung dari saldo gabungan seluruh instansi (single-instansi).
 */
public class KeluarView extends VBox {

    private final ReferensiRepository repo = new ReferensiRepository();
    private final FifoService fifo = new FifoService();

    private final ComboBox<Barang> barangBox = new ComboBox<>();
    private final Label saldoInfo = new Label();
    private final ComboBox<String> jenisBox = new ComboBox<>(FXCollections.observableArrayList(JenisKeluar.ALL));
    private final DatePicker tanggalPicker = new DatePicker(LocalDate.now());
    private final TextField jumlahField = new TextField();
    private final TextField noBuktiField = new TextField();
    private final TextArea keteranganField = new TextArea();

    public KeluarView() {
        setSpacing(16);
        setPadding(new Insets(24));

        Label title = new Label("Persediaan Keluar");
        title.getStyleClass().add("page-title");

        VBox card = new VBox(16);
        card.getStyleClass().add("card");
        card.setMaxWidth(Double.MAX_VALUE);
        VBox.setVgrow(card, Priority.ALWAYS);

        barangBox.setItems(FXCollections.observableArrayList(repo.getAllBarang(true)));
        barangBox.setMaxWidth(Double.MAX_VALUE);
        barangBox.setPromptText("Pilih barang");
        barangBox.valueProperty().addListener((obs, old, val) -> updateSaldoInfo(val));

        saldoInfo.getStyleClass().add("muted-text");
        saldoInfo.setWrapText(true);
        saldoInfo.setStyle("-fx-background-color: #E8F1FA; -fx-padding: 10; -fx-background-radius: 8;");
        saldoInfo.setVisible(false);
        saldoInfo.setManaged(false);

        jenisBox.setValue(JenisKeluar.PEMAKAIAN);
        jenisBox.setMaxWidth(Double.MAX_VALUE);

        tanggalPicker.setMaxWidth(Double.MAX_VALUE);

        jumlahField.setPromptText("0");
        noBuktiField.setPromptText("Opsional");
        keteranganField.setPromptText("Opsional");
        keteranganField.setPrefRowCount(2);
        keteranganField.setWrapText(true);

        GridPane grid = new GridPane();
        grid.setHgap(20);
        grid.setVgap(16);
        ColumnConstraints c1 = new ColumnConstraints();
        c1.setPercentWidth(50);
        c1.setHgrow(Priority.ALWAYS);
        ColumnConstraints c2 = new ColumnConstraints();
        c2.setPercentWidth(50);
        c2.setHgrow(Priority.ALWAYS);
        grid.getColumnConstraints().addAll(c1, c2);
        grid.setMaxWidth(Double.MAX_VALUE);

        VBox barangField = labeled("Barang", barangBox);
        VBox jenisField = labeled("Jenis Transaksi", jenisBox);
        VBox tanggalField = labeled("Tanggal Buku", tanggalPicker);
        VBox jumlahFieldBox = labeled("Jumlah Keluar", jumlahField);
        VBox noBuktiFieldBox = labeled("No. Bukti", noBuktiField);
        keteranganField.setPrefRowCount(3);
        VBox keteranganBox = labeled("Keterangan", keteranganField);

        grid.add(jenisField, 0, 0);
        grid.add(tanggalField, 1, 0);
        grid.add(jumlahFieldBox, 0, 1);
        grid.add(noBuktiFieldBox, 1, 1);
        grid.add(keteranganBox, 0, 2, 2, 1);

        Button submitBtn = new Button("Simpan Transaksi Keluar");
        submitBtn.getStyleClass().add("btn-primary");
        submitBtn.setOnAction(e -> submit());

        HBox actions = new HBox(submitBtn);
        actions.setPadding(new Insets(4, 0, 0, 0));

        card.getChildren().addAll(barangField, saldoInfo, grid, actions);

        getChildren().addAll(title, card);
    }

    private VBox labeled(String label, javafx.scene.Node field) {
        Label l = new Label(label);
        l.getStyleClass().add("field-label");
        return new VBox(4, l, field);
    }

    private void updateSaldoInfo(Barang barang) {
        if (barang == null) {
            saldoInfo.setVisible(false);
            saldoInfo.setManaged(false);
            return;
        }
        List<SaldoBarang> saldoList = fifo.getSaldoSemuaBarang();
        SaldoBarang match = saldoList.stream().filter(s -> s.getBarangId() == barang.getId()).findFirst().orElse(null);
        if (match == null) {
            saldoInfo.setVisible(false);
            saldoInfo.setManaged(false);
            return;
        }
        saldoInfo.setText(String.format(
                "Saldo tersedia: %.2f %s (metode FIFO \u2014 akan diambil dari batch tertua)",
                match.getTotalJumlah(), match.getSatuan()));
        saldoInfo.setVisible(true);
        saldoInfo.setManaged(true);
    }

    private void submit() {
        Barang barang = barangBox.getValue();
        if (barang == null) {
            AlertUtil.error("Pilih barang terlebih dahulu.");
            return;
        }
        double jumlah;
        try {
            jumlah = Double.parseDouble(jumlahField.getText().replace(',', '.'));
            if (jumlah <= 0) throw new NumberFormatException();
        } catch (NumberFormatException ex) {
            AlertUtil.error("Jumlah harus berupa angka lebih dari 0.");
            return;
        }

        try {
            int keluarId = fifo.recordKeluar(
                    barang.getId(),
                    noBuktiField.getText().trim().isEmpty() ? null : noBuktiField.getText().trim(),
                    tanggalPicker.getValue(),
                    jenisBox.getValue(),
                    jumlah,
                    keteranganField.getText().trim().isEmpty() ? null : keteranganField.getText().trim()
            );
            AlertUtil.info("Transaksi persediaan keluar berhasil disimpan (ID #" + keluarId + ").");
            resetForm(barang);
        } catch (FifoException ex) {
            AlertUtil.error(ex.getMessage());
        } catch (RuntimeException ex) {
            AlertUtil.error("Gagal menyimpan: " + ex.getMessage());
        }
    }

    private void resetForm(Barang barang) {
        jumlahField.clear();
        noBuktiField.clear();
        keteranganField.clear();
        tanggalPicker.setValue(LocalDate.now());
        updateSaldoInfo(barang);
    }
}
