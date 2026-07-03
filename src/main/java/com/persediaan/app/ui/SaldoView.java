package com.persediaan.app.ui;

import com.persediaan.app.model.SaldoBarang;
import com.persediaan.app.service.FifoService;
import com.persediaan.app.util.Rupiah;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.util.List;
import java.util.function.BiConsumer;

/** Laporan Saldo Persediaan, padanan dari saldo_screen.dart. */
public class SaldoView extends VBox {

    public SaldoView(BiConsumer<Integer, String> onOpenKartu) {
        setSpacing(16);
        setPadding(new Insets(24));

        Label title = new Label("Laporan Saldo Persediaan");
        title.getStyleClass().add("page-title");

        FifoService fifo = new FifoService();
        List<SaldoBarang> data = fifo.getSaldoSemuaBarang();
        double totalNilai = data.stream().mapToDouble(SaldoBarang::getTotalNilai).sum();

        HBox totalBar = new HBox();
        totalBar.setAlignment(Pos.CENTER_LEFT);
        totalBar.getStyleClass().add("stat-card");
        Label totalLabel = new Label("Total Nilai Persediaan");
        totalLabel.setStyle("-fx-font-weight: 600;");
        javafx.scene.layout.Region spacer = new javafx.scene.layout.Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        Label totalValue = new Label(Rupiah.format(totalNilai));
        totalValue.setStyle("-fx-font-weight: bold; -fx-font-size: 16px;");
        totalBar.getChildren().addAll(totalLabel, spacer, totalValue);

        TableView<SaldoBarang> table = new TableView<>();
        table.setItems(FXCollections.observableArrayList(data));
        table.setPlaceholder(new Label("Belum ada data persediaan."));
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);

        TableColumn<SaldoBarang, String> namaCol = new TableColumn<>("Barang");
        namaCol.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(
                c.getValue().getKodeBarang() + " - " + c.getValue().getNamaBarang()));
        namaCol.setPrefWidth(260);

        TableColumn<SaldoBarang, String> jumlahCol = new TableColumn<>("Jumlah");
        jumlahCol.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(
                String.format("%.2f %s", c.getValue().getTotalJumlah(), c.getValue().getSatuan())));
        jumlahCol.setPrefWidth(140);

        TableColumn<SaldoBarang, String> hargaCol = new TableColumn<>("Harga Rata-rata");
        hargaCol.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(
                Rupiah.format(c.getValue().getHargaRataRata())));
        hargaCol.setPrefWidth(160);

        TableColumn<SaldoBarang, String> nilaiCol = new TableColumn<>("Total Nilai");
        nilaiCol.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(
                Rupiah.format(c.getValue().getTotalNilai())));
        nilaiCol.setPrefWidth(160);

        table.getColumns().setAll(List.of(namaCol, jumlahCol, hargaCol, nilaiCol));
        table.setRowFactory(tv -> {
            TableRow<SaldoBarang> row = new TableRow<>();
            row.setOnMouseClicked(e -> {
                if (!row.isEmpty()) {
                    SaldoBarang s = row.getItem();
                    onOpenKartu.accept(s.getBarangId(), s.getNamaBarang());
                }
            });
            return row;
        });

        VBox tableCard = new VBox(table);
        tableCard.getStyleClass().add("card");
        VBox.setVgrow(table, Priority.ALWAYS);
        VBox.setVgrow(tableCard, Priority.ALWAYS);

        getChildren().addAll(title, totalBar, tableCard);
    }
}
