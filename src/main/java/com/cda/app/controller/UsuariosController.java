package com.cda.app.controller;

import com.cda.app.dao.UsuarioDAO;
import com.cda.app.model.Rol;
import com.cda.app.model.Usuario;
import com.cda.app.service.AuthService;
import com.cda.app.util.SessionManager;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.VBox;

import java.sql.SQLException;
import java.util.Optional;

public class UsuariosController {

    @FXML private TableView<Usuario>              tableUsuarios;
    @FXML private TableColumn<Usuario, Integer>   colId;
    @FXML private TableColumn<Usuario, String>    colNombre;
    @FXML private TableColumn<Usuario, String>    colCorreo;
    @FXML private TableColumn<Usuario, String>    colRol;
    @FXML private TableColumn<Usuario, Boolean>   colActivo;

    @FXML private VBox    formUsuario;
    @FXML private Label   lblFormTitle;
    @FXML private TextField    txtNombreU;
    @FXML private TextField    txtCorreoU;
    @FXML private PasswordField txtPasswordU;
    @FXML private ComboBox<Rol> cmbRolU;
    @FXML private CheckBox chkActivoU;

    private final UsuarioDAO  usuarioDAO  = new UsuarioDAO();
    private final AuthService authService = new AuthService();
    private Usuario editando = null;

    @FXML
    public void initialize() {
        cmbRolU.getItems().addAll(Rol.values());
        configurarColumnas();
        cargarUsuarios();
        formUsuario.setVisible(false);
        formUsuario.setManaged(false);
    }

    @FXML void onNuevo() {
        editando = null;
        lblFormTitle.setText("Nuevo Usuario");
        limpiarForm();
        txtPasswordU.setPromptText("Contraseña (mín. 6 caracteres)");
        mostrarForm(true);
    }

    @FXML void onEditar() {
        Usuario sel = tableUsuarios.getSelectionModel().getSelectedItem();
        if (sel == null) { alerta("Seleccione un usuario."); return; }
        editando = sel;
        lblFormTitle.setText("Editar Usuario");
        txtNombreU.setText(sel.getNombre());
        txtCorreoU.setText(sel.getCorreo());
        txtPasswordU.clear();
        txtPasswordU.setPromptText("Dejar vacío para no cambiar");
        cmbRolU.setValue(sel.getRol());
        chkActivoU.setSelected(sel.isActivo());
        mostrarForm(true);
    }

    @FXML void onEliminar() {
        Usuario sel = tableUsuarios.getSelectionModel().getSelectedItem();
        if (sel == null) { alerta("Seleccione un usuario."); return; }

        int currentId = SessionManager.getInstance().getCurrentUser().getId();
        if (sel.getId() == currentId) { alerta("No puede desactivar su propio usuario."); return; }

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
            "¿Desactivar al usuario " + sel.getNombre() + "?", ButtonType.YES, ButtonType.NO);
        Optional<ButtonType> r = confirm.showAndWait();
        if (r.isPresent() && r.get() == ButtonType.YES) {
            try { usuarioDAO.eliminar(sel.getId()); cargarUsuarios(); }
            catch (SQLException e) { alerta("Error: " + e.getMessage()); }
        }
    }

    @FXML void onGuardarUsuario() {
        if (!validarForm()) return;
        try {
            if (editando == null) {
                // Nuevo usuario
                String pwd = txtPasswordU.getText();
                if (pwd.length() < 6) { alerta("La contraseña debe tener mínimo 6 caracteres."); return; }
                boolean ok = authService.registrar(txtNombreU.getText().trim(),
                                                   txtCorreoU.getText().trim(), pwd);
                if (!ok) { alerta("El correo ya está registrado."); return; }
                // Ajustar rol si no es el default OPERADOR
                if (cmbRolU.getValue() == Rol.ADMINISTRADOR) {
                    Optional<Usuario> nuevo = usuarioDAO.findByCorreo(txtCorreoU.getText().trim());
                    nuevo.ifPresent(u -> {
                        u.setRol(Rol.ADMINISTRADOR);
                        try { usuarioDAO.actualizar(u); } catch (SQLException ignored) {}
                    });
                }
            } else {
                editando.setNombre(txtNombreU.getText().trim());
                editando.setCorreo(txtCorreoU.getText().trim());
                editando.setRol(cmbRolU.getValue());
                editando.setActivo(chkActivoU.isSelected());
                usuarioDAO.actualizar(editando);
                String pwd = txtPasswordU.getText();
                if (!pwd.isEmpty()) {
                    if (pwd.length() < 6) { alerta("La contraseña debe tener mínimo 6 caracteres."); return; }
                    authService.cambiarPassword(editando.getId(), pwd);
                }
            }
            cargarUsuarios();
            mostrarForm(false);
        } catch (SQLException e) { alerta("Error guardando usuario: " + e.getMessage()); }
    }

    @FXML void onCancelarForm() { mostrarForm(false); }

    private boolean validarForm() {
        if (txtNombreU.getText().trim().isEmpty()) { alerta("El nombre es requerido."); return false; }
        if (txtCorreoU.getText().trim().isEmpty())  { alerta("El correo es requerido."); return false; }
        if (cmbRolU.getValue() == null)             { alerta("Seleccione un rol."); return false; }
        return true;
    }

    private void cargarUsuarios() {
        try { tableUsuarios.setItems(FXCollections.observableArrayList(usuarioDAO.findAll())); }
        catch (SQLException e) { e.printStackTrace(); }
    }

    private void configurarColumnas() {
        colId.setCellValueFactory(new PropertyValueFactory<>("id"));
        colNombre.setCellValueFactory(new PropertyValueFactory<>("nombre"));
        colCorreo.setCellValueFactory(new PropertyValueFactory<>("correo"));
        colRol.setCellValueFactory(new PropertyValueFactory<>("rol"));
        colActivo.setCellValueFactory(new PropertyValueFactory<>("activo"));
        colActivo.setCellFactory(col -> new TableCell<>() {
            @Override protected void updateItem(Boolean item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) { setText(null); return; }
                setText(item ? "Activo" : "Inactivo");
                setStyle(item ? "-fx-text-fill: #66bb6a;" : "-fx-text-fill: #ef5350;");
            }
        });
    }

    private void mostrarForm(boolean v) { formUsuario.setVisible(v); formUsuario.setManaged(v); }

    private void limpiarForm() {
        txtNombreU.clear(); txtCorreoU.clear(); txtPasswordU.clear();
        cmbRolU.setValue(Rol.OPERADOR); chkActivoU.setSelected(true);
    }

    private void alerta(String msg) {
        Alert alert = new Alert(Alert.AlertType.WARNING);
        alert.setTitle("Atención"); alert.setHeaderText(null); alert.setContentText(msg);
        alert.showAndWait();
    }
}
