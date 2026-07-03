package com.persediaan.app.ui;

import com.persediaan.app.model.AppUser;
import com.persediaan.app.service.AuthService;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.util.ArrayList;
import java.util.List;

/**
 * Kerangka utama aplikasi setelah login: sidebar navigasi di kiri +
 * top bar + area konten di kanan. Padanan dari Drawer + Scaffold pada
 * dashboard_screen.dart, namun dengan navigasi selalu terlihat (khas
 * aplikasi desktop) alih-alih drawer yang harus dibuka.
 */
public class MainLayout extends BorderPane {

    private final StackPane contentArea = new StackPane();
    private final AppUser user = AuthService.getInstance().getCurrentUser();
    private final List<Button> navButtons = new ArrayList<>();

    public MainLayout(Runnable onLogout) {
        setLeft(buildSidebar());
        setTop(buildTopBar(onLogout));
        contentArea.getStyleClass().add("content-area");
        setCenter(contentArea);

        showDashboard();
    }

    private VBox buildSidebar() {
        VBox sidebar = new VBox();
        sidebar.getStyleClass().add("sidebar");

        VBox header = new VBox(4);
        header.getStyleClass().add("sidebar-header");
        Label title = new Label("\uD83D\uDCE6 Aplikasi Persediaan");
        title.getStyleClass().add("app-title");
        title.setWrapText(true);
        Label subtitle = new Label("Metode FIFO");
        subtitle.getStyleClass().add("app-subtitle");
        header.getChildren().addAll(title, subtitle);

        Label refLabel = sectionLabel("REFERENSI");
        Button barangBtn = navButton("\uD83D\uDCE6  Referensi Barang", this::showBarang);

        Label transLabel = sectionLabel("TRANSAKSI");
        Button masukBtn = navButton("\u2B07\uFE0F  Persediaan Masuk", this::showMasuk);
        Button keluarBtn = navButton("\u2B06\uFE0F  Persediaan Keluar", this::showKeluar);

        Label lapLabel = sectionLabel("LAPORAN");
        Button saldoBtn = navButton("\uD83D\uDCCA  Saldo Persediaan", this::showSaldo);
        Button kartuBtn = navButton("\uD83D\uDCC3  Kartu Persediaan", this::showKartu);

        Label pengaturanLabel = sectionLabel("PENGATURAN");
        Button satkerBtn = navButton("\uD83C\uDFE2  Satuan Kerja", this::showPengaturanSatker);

        sidebar.getChildren().addAll(header, refLabel, barangBtn, transLabel, masukBtn, keluarBtn,
                lapLabel, saldoBtn, kartuBtn, pengaturanLabel, satkerBtn);

        if (user != null && user.isAdmin()) {
            Label adminLabel = sectionLabel("ADMINISTRASI");
            Button userBtn = navButton("\uD83D\uDC65  Manajemen User", this::showUserManagement);
            sidebar.getChildren().addAll(adminLabel, userBtn);
        }

        Button dashBtn = navButton("\uD83C\uDFE0  Dashboard", this::showDashboard);
        sidebar.getChildren().add(1, dashBtn);

        return sidebar;
    }

    private Label sectionLabel(String text) {
        Label l = new Label(text);
        l.getStyleClass().add("sidebar-section-label");
        return l;
    }

    private Button navButton(String text, Runnable action) {
        Button b = new Button(text);
        b.getStyleClass().add("nav-button");
        b.setMaxWidth(Double.MAX_VALUE);
        b.setOnAction(e -> {
            setActive(b);
            action.run();
        });
        navButtons.add(b);
        return b;
    }

    private void setActive(Button active) {
        for (Button b : navButtons) {
            b.getStyleClass().remove("nav-button-active");
        }
        if (!active.getStyleClass().contains("nav-button-active")) {
            active.getStyleClass().add("nav-button-active");
        }
    }

    private HBox buildTopBar(Runnable onLogout) {
        HBox topBar = new HBox(12);
        topBar.getStyleClass().add("topbar");
        topBar.setAlignment(Pos.CENTER_RIGHT);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        String namaLengkap = user != null ? user.getNamaLengkap() : "";
        String role = user != null ? user.getRole() : "operator";

        Label nameLabel = new Label(namaLengkap);
        nameLabel.setStyle("-fx-font-weight: 600;");

        Label roleBadge = new Label(role.equalsIgnoreCase("admin") ? "ADMIN" : "OPERATOR");
        roleBadge.getStyleClass().add(role.equalsIgnoreCase("admin") ? "badge-admin" : "badge-operator");

        Button logoutBtn = new Button("Keluar");
        logoutBtn.getStyleClass().add("btn-text");
        logoutBtn.setOnAction(e -> onLogout.run());

        topBar.getChildren().addAll(spacer, nameLabel, roleBadge, logoutBtn);
        return topBar;
    }

    private void setContent(javafx.scene.Node node) {
        contentArea.getChildren().setAll(node);
    }

    private void showDashboard() {
        setContent(new DashboardView(this::showKartuFor));
    }

    private void showKartuFor(int barangId, String namaBarang) {
        setContent(new KartuPersediaanView(barangId, namaBarang));
    }

    private void showBarang() {
        setContent(new BarangView());
    }

    private void showMasuk() {
        setContent(new MasukView());
    }

    private void showKeluar() {
        setContent(new KeluarView());
    }

    private void showSaldo() {
        setContent(new SaldoView(this::showKartuFor));
    }

    private void showKartu() {
        setContent(new KartuPersediaanView(null, null));
    }

    private void showPengaturanSatker() {
        setContent(new PengaturanSatkerView());
    }

    private void showUserManagement() {
        setContent(new UserManagementView());
    }
}
