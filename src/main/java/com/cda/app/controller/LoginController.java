package com.cda.app.controller;

import com.cda.app.dao.UsuarioDAO;
import com.cda.app.model.Usuario;
import com.cda.app.service.AuthService;
import com.cda.app.util.SessionManager;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.io.IOException;
import java.sql.SQLException;
import java.util.Optional;

public class LoginController {

    // ── Login ──
    @FXML private VBox          paneLogin;
    @FXML private TextField     txtCorreoLogin;
    @FXML private PasswordField txtPasswordLogin;
    @FXML private Label         lblLoginError;

    // ── Recuperar ──
    @FXML private VBox          paneRecuperar;
    @FXML private TextField     txtCorreoRecuperar;
    @FXML private PasswordField txtNuevaPassword;
    @FXML private PasswordField txtConfirmarPassword;
    @FXML private Label         lblRecuperarError;

    // ── Registro ──
    @FXML private VBox          paneRegistro;
    @FXML private TextField     txtNombreReg;
    @FXML private TextField     txtCorreoReg;
    @FXML private PasswordField txtPasswordReg;
    @FXML private PasswordField txtConfirmarReg;
    @FXML private Label         lblRegError;

    private final AuthService authService = new AuthService();
    private final UsuarioDAO  usuarioDAO  = new UsuarioDAO();

    @FXML
    public void initialize() { mostrarPanel(paneLogin); }

    // ══════════ LOGIN ══════════

    @FXML
    void onIngresar() {
        String correo   = txtCorreoLogin.getText().trim();
        String password = txtPasswordLogin.getText();

        if (correo.isEmpty() || password.isEmpty()) {
            lblLoginError.setText("Por favor ingresa correo y contraseña.");
            return;
        }
        Optional<Usuario> opt = authService.login(correo, password);
        if (opt.isEmpty()) {
            lblLoginError.setText("Correo o contraseña incorrectos.");
            return;
        }
        SessionManager.getInstance().setCurrentUser(opt.get());
        abrirVentanaPrincipal();
    }

    @FXML void onMostrarRegistro()  { limpiarRegistro(); mostrarPanel(paneRegistro); }
    @FXML void onMostrarRecuperar() { limpiarRecuperar(); mostrarPanel(paneRecuperar); }

    // ══════════ RECUPERAR CONTRASEÑA ══════════

    @FXML
    void onCambiarPassword() {
        String correo    = txtCorreoRecuperar.getText().trim();
        String nueva     = txtNuevaPassword.getText();
        String confirmar = txtConfirmarPassword.getText();

        if (correo.isEmpty()) {
            lblRecuperarError.setText("Ingresa tu correo registrado.");
            return;
        }
        if (nueva.length() < 6) {
            lblRecuperarError.setText("La contraseña debe tener mínimo 6 caracteres.");
            return;
        }
        if (!nueva.equals(confirmar)) {
            lblRecuperarError.setText("Las contraseñas no coinciden.");
            return;
        }

        try {
            Optional<Usuario> opt = usuarioDAO.findByCorreo(correo);
            if (opt.isEmpty()) {
                lblRecuperarError.setText("No existe ningún usuario con ese correo.");
                return;
            }
            authService.cambiarPassword(opt.get().getId(), nueva);
            alerta(Alert.AlertType.INFORMATION, "Contraseña actualizada",
                   "Tu contraseña fue cambiada correctamente. Ya puedes iniciar sesión.");
            limpiarRecuperar();
            mostrarPanel(paneLogin);
        } catch (SQLException e) {
            lblRecuperarError.setText("Error: " + e.getMessage());
        }
    }

    // ══════════ REGISTRO ══════════

    @FXML
    void onRegistrar() {
        String nombre    = txtNombreReg.getText().trim();
        String correo    = txtCorreoReg.getText().trim();
        String password  = txtPasswordReg.getText();
        String confirmar = txtConfirmarReg.getText();

        if (nombre.isEmpty() || correo.isEmpty() || password.isEmpty()) {
            lblRegError.setText("Todos los campos son obligatorios.");
            return;
        }
        if (!password.equals(confirmar)) {
            lblRegError.setText("Las contraseñas no coinciden.");
            return;
        }
        if (password.length() < 6) {
            lblRegError.setText("La contraseña debe tener mínimo 6 caracteres.");
            return;
        }
        try {
            boolean ok = authService.registrar(nombre, correo, password);
            if (ok) {
                alerta(Alert.AlertType.INFORMATION, "Registro exitoso",
                       "Usuario creado correctamente. Ahora puedes iniciar sesión.");
                limpiarRegistro();
                mostrarPanel(paneLogin);
            } else {
                lblRegError.setText("El correo ya está registrado.");
            }
        } catch (SQLException e) {
            lblRegError.setText("Error al registrar: " + e.getMessage());
        }
    }

    @FXML
    void onVolver() {
        limpiarRegistro();
        limpiarRecuperar();
        mostrarPanel(paneLogin);
    }

    // ══════════ HELPERS ══════════

    private void mostrarPanel(VBox panel) {
        for (VBox p : new VBox[]{paneLogin, paneRecuperar, paneRegistro}) {
            boolean visible = p == panel;
            p.setVisible(visible);
            p.setManaged(visible);
        }
        lblLoginError.setText("");
    }

    private void limpiarRegistro() {
        txtNombreReg.clear(); txtCorreoReg.clear();
        txtPasswordReg.clear(); txtConfirmarReg.clear();
        lblRegError.setText("");
    }

    private void limpiarRecuperar() {
        txtCorreoRecuperar.clear(); txtNuevaPassword.clear();
        txtConfirmarPassword.clear(); lblRecuperarError.setText("");
    }

    private void abrirVentanaPrincipal() {
        try {
            FXMLLoader loader = new FXMLLoader(
                getClass().getResource("/com/cda/app/view/main.fxml"));
            Scene scene = new Scene(loader.load(), 1150, 720);
            Stage stage = (Stage) txtCorreoLogin.getScene().getWindow();
            stage.setScene(scene);
            stage.setTitle("CDA Scooters");
            stage.setResizable(true);
            stage.centerOnScreen();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void alerta(Alert.AlertType type, String titulo, String msg) {
        Alert alert = new Alert(type);
        alert.setTitle(titulo);
        alert.setHeaderText(null);
        alert.setContentText(msg);
        alert.showAndWait();
    }
}
