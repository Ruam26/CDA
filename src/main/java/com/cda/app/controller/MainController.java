package com.cda.app.controller;

import com.cda.app.model.Rol;
import com.cda.app.util.SessionManager;
import javafx.animation.TranslateTransition;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.io.IOException;

public class MainController {

    @FXML private VBox      sidebar;
    @FXML private StackPane contentArea;
    @FXML private Label     lblUsuario;
    @FXML private Label     lblRol;
    @FXML private Label     lblAvatar;
    @FXML private Button    btnUsuarios;
    @FXML private Button    btnActiveDashboard;

    private Button activeBtn;

    @FXML
    public void initialize() {
        var user = SessionManager.getInstance().getCurrentUser();
        lblUsuario.setText(user.getNombre());
        lblRol.setText(user.getRol().name());
        lblAvatar.setText(String.valueOf(user.getNombre().charAt(0)).toUpperCase());

        // Ocultar módulo Usuarios si el usuario es OPERADOR
        if (user.getRol() != Rol.ADMINISTRADOR) {
            btnUsuarios.setVisible(false);
            btnUsuarios.setManaged(false);
        }

        activeBtn = btnActiveDashboard;
        btnActiveDashboard.getStyleClass().add("sidebar-btn-active");
        cargarVista("/com/cda/app/view/dashboard.fxml");
    }

    @FXML void onDashboard()   { activar(btnActiveDashboard);      cargarVista("/com/cda/app/view/dashboard.fxml"); }
    @FXML void onIngreso()     { activar(findBtn("btnIngreso"));    cargarVista("/com/cda/app/view/ingreso.fxml"); }
    @FXML void onCalendario()  { activar(findBtn("btnCalendario")); cargarVista("/com/cda/app/view/calendario.fxml"); }
    @FXML void onTarifas()     { activar(findBtn("btnTarifas"));    cargarVista("/com/cda/app/view/tarifas.fxml"); }
    @FXML void onVehiculos()      { activar(findBtn("btnVehiculos"));      cargarVista("/com/cda/app/view/vehiculos.fxml"); }
    @FXML void onRecordatorios()  { activar(findBtn("btnRecordatorios")); cargarVista("/com/cda/app/view/recordatorios.fxml"); }
    @FXML void onUsuarios()       { activar(btnUsuarios);                 cargarVista("/com/cda/app/view/usuarios.fxml"); }

    @FXML
    void onLogout() {
        SessionManager.getInstance().logout();
        try {
            FXMLLoader loader = new FXMLLoader(
                getClass().getResource("/com/cda/app/view/login.fxml"));
            Scene scene = new Scene(loader.load(), 900, 600);
            Stage stage = (Stage) contentArea.getScene().getWindow();
            stage.setScene(scene);
            stage.setResizable(false);
            stage.centerOnScreen();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public void cargarVista(String fxmlPath) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(fxmlPath));
            Parent view = loader.load();
            contentArea.getChildren().setAll(view);
        } catch (Exception e) {
            e.printStackTrace();
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("Error cargando vista");
            alert.setHeaderText(fxmlPath);
            alert.setContentText(e.getCause() != null ? e.getCause().getMessage() : e.getMessage());
            alert.showAndWait();
        }
    }

    private void activar(Button btn) {
        if (activeBtn != null) activeBtn.getStyleClass().remove("sidebar-btn-active");
        if (btn != null) btn.getStyleClass().add("sidebar-btn-active");
        activeBtn = btn;
    }

    private Button findBtn(String id) {
        return (Button) sidebar.lookup("#" + id);
    }
}
