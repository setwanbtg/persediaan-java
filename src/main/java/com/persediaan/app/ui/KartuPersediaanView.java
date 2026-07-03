package com.persediaan.app.ui;

import com.persediaan.app.model.Barang;
import com.persediaan.app.model.KartuPersediaanRow;
import com.persediaan.app.service.FifoService;
import com.persediaan.app.service.ReferensiRepository;
import com.persediaan.app.util.Rupiah;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Kartu Persediaan (mutasi kronologis + saldo berjalan) untuk satu kode
 * barang. Padanan dari kartu_persediaan_screen.dart. Jika barangId null,
 * pengguna memilih barang dari ComboBox terlebih dahulu.
 */
public class KartuPersediaanView extends VBox {

    private final ReferensiRepository repo = new ReferensiRepository();
    private final FifoService fifo = new FifoService();
    private final TableView<KartuPersediaanRow> table = new TableView<>();
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    public KartuPersediaanView(Integer barangId, String namaBarang) {
        setSpacing(16);
        setPadding(new Insets(24));

        Label title = new Label(namaBarang != null ? "Kartu Persediaan - " + namaBarang : "Kartu Persediaan");
        title.getStyleClass().add("page-title");

        buildTable();
        VBox tableCard = new VBox(table);
        tableCard.getStyleClass().add("card");
        VBox.setVgrow(table, Priority.ALWAYS);
        VBox.setVgrow(tableCard, Priority.ALWAYS);

        getChildren().add(title);

        if (barangId == null) {
            List<Barang> barangList = repo.getAllBarang();
            ComboBox<Barang> barangBox = new ComboBox<>(FXCollections.observableArrayList(barangList));
            barangBox.setPromptText("Pilih barang");
            barangBox.setMaxWidth(360);
            barangBox.valueProperty().addListener((obs, old, val) -> {
                if (val != null) loadData(val.getId());
            });
            getChildren().add(barangBox);
            table.setPlaceholder(new Label("Pilih barang untuk melihat kartu persediaan."));
        } else {
            loadData(barangId);
        }

        getChildren().add(tableCard);
    }

    private void buildTable() {
        TableColumn<KartuPersediaanRow, String> tanggalCol = new TableColumn<>("Tanggal");
        tanggalCol.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(
                c.getValue().getTanggal().format(DATE_FMT)));
        tanggalCol.setPrefWidth(100);

        TableColumn<KartuPersediaanRow, String> uraianCol = new TableColumn<>("Uraian");
        uraianCol.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(c.getValue().getUraian()));
        uraianCol.setPrefWidth(150);

        TableColumn<KartuPersediaanRow, String> noBuktiCol = new TableColumn<>("No. Bukti");
        noBuktiCol.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(c.getValue().getNoBukti()));
        noBuktiCol.setPrefWidth(100);

        TableColumn<KartuPersediaanRow, String> masukJmlCol = new TableColumn<>("Masuk");
        masukJmlCol.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(
                c.getValue().getMasukJumlah() > 0 ? String.format("%.2f", c.getValue().getMasukJumlah()) : "-"));
        masukJmlCol.setPrefWidth(90);

        TableColumn<KartuPersediaanRow, String> masukHargaCol = new TableColumn<>("Harga Masuk");
        masukHargaCol.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(
                c.getValue().getMasukJumlah() > 0 ? Rupiah.format(c.getValue().getMasukHarga()) : "-"));
        masukHargaCol.setPrefWidth(120);

        TableColumn<KartuPersediaanRow, String> keluarJmlCol = new TableColumn<>("Keluar");
        keluarJmlCol.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(
                c.getValue().getKeluarJumlah() > 0 ? String.format("%.2f", c.getValue().getKeluarJumlah()) : "-"));
        keluarJmlCol.setPrefWidth(90);

        TableColumn<KartuPersediaanRow, String> keluarBebanCol = new TableColumn<>("Beban Keluar");
        keluarBebanCol.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(
                c.getValue().getKeluarJumlah() > 0 ? Rupiah.format(c.getValue().getKeluarBeban()) : "-"));
        keluarBebanCol.setPrefWidth(120);

        TableColumn<KartuPersediaanRow, String> saldoJmlCol = new TableColumn<>("Saldo Jml");
        saldoJmlCol.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(
                String.format("%.2f", c.getValue().getSaldoJumlah())));
        saldoJmlCol.setPrefWidth(100);

        TableColumn<KartuPersediaanRow, String> saldoNilaiCol = new TableColumn<>("Saldo Nilai");
        saldoNilaiCol.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(
                Rupiah.format(c.getValue().getSaldoNilai())));
        saldoNilaiCol.setPrefWidth(130);

        table.getColumns().setAll(List.of(tanggalCol, uraianCol, noBuktiCol, masukJmlCol, masukHargaCol,
                keluarJmlCol, keluarBebanCol, saldoJmlCol, saldoNilaiCol));
        table.setColumnResizePolicy(TableView.UNCONSTRAINED_RESIZE_POLICY);
        table.setPlaceholder(new Label("Belum ada mutasi untuk barang ini."));
    }

    private void loadData(int barangId) {
        table.setItems(FXCollections.observableArrayList(fifo.getKartuPersediaan(barangId)));
    }
}
