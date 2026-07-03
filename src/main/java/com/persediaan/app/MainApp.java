package com.persediaan.app;

import com.persediaan.app.db.DatabaseHelper;
import com.persediaan.app.service.AuthService;
import com.persediaan.app.ui.LoginView;
import com.persediaan.app.ui.MainLayout;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.text.Font;
import javafx.stage.Stage;

/**
 * Entry point aplikasi. Padanan dari main.dart + AplikasiPersediaanApp
 * pada versi Flutter: menyiapkan koneksi database, lalu menampilkan
 * LoginView atau MainLayout tergantung status sesi AuthService.
 */
public class MainApp extends Application {

    private Stage primaryStage;

    @Override
    public void start(Stage stage) {
        this.primaryStage = stage;

        loadCustomFonts();

        // Memicu pembuatan koneksi & skema database sejak awal.
        DatabaseHelper.getInstance().getConnection();

        stage.setTitle("Aplikasi Persediaan");
        stage.setMinWidth(1024);
        stage.setMinHeight(680);

        showLogin();
        stage.show();
    }

    /**
     * Memuat font Inter yang dibundel di dalam resources/fonts agar tersedia
     * sebagai -fx-font-family: "Inter" di app.css, tanpa bergantung pada
     * apakah font tersebut sudah terinstal di sistem operasi pengguna.
     */
    private void loadCustomFonts() {
        String[] fontFiles = {
                "/fonts/Inter-Regular.ttf",
                "/fonts/Inter-Medium.ttf",
                "/fonts/Inter-SemiBold.ttf",
                "/fonts/Inter-Bold.ttf"
        };
        for (String path : fontFiles) {
            try {
                Font.loadFont(getClass().getResourceAsStream(path), 13);
            } catch (Exception e) {
                System.err.println("Gagal memuat font " + path + ": " + e.getMessage());
            }
        }
    }

    public void showLogin() {
        LoginView loginView = new LoginView(this::showDashboard);
        Scene scene = new Scene(loginView, 1024, 680);
        scene.getStylesheets().add(getClass().getResource("/css/app.css").toExternalForm());
        primaryStage.setScene(scene);
    }

    public void showDashboard() {
        MainLayout layout = new MainLayout(this::handleLogout);
        Scene scene = new Scene(layout, 1200, 760);
        scene.getStylesheets().add(getClass().getResource("/css/app.css").toExternalForm());
        primaryStage.setScene(scene);
    }

    private void handleLogout() {
        AuthService.getInstance().logout();
        showLogin();
    }

    @Override
    public void stop() {
        DatabaseHelper.getInstance().close();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
