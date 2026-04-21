package com.cda.app.service;

import com.cda.app.dao.UsuarioDAO;
import com.cda.app.model.Rol;
import com.cda.app.model.Usuario;
import org.mindrot.jbcrypt.BCrypt;

import java.sql.SQLException;
import java.util.Optional;

public class AuthService {

    private final UsuarioDAO usuarioDAO = new UsuarioDAO();

    public Optional<Usuario> login(String correo, String password) {
        try {
            Optional<Usuario> opt = usuarioDAO.findByCorreo(correo);
            if (opt.isPresent() && BCrypt.checkpw(password, opt.get().getPasswordHash())) {
                return opt;
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return Optional.empty();
    }

    /**
     * @return true si el registro fue exitoso, false si el correo ya existe.
     * @throws SQLException si ocurre un error de base de datos.
     */
    public boolean registrar(String nombre, String correo, String password) throws SQLException {
        if (usuarioDAO.existeCorreo(correo)) return false;

        String hash = BCrypt.hashpw(password, BCrypt.gensalt(12));
        Rol rol = usuarioDAO.countUsuarios() == 0 ? Rol.ADMINISTRADOR : Rol.OPERADOR;

        Usuario nuevo = new Usuario();
        nuevo.setNombre(nombre);
        nuevo.setCorreo(correo);
        nuevo.setPasswordHash(hash);
        nuevo.setRol(rol);
        nuevo.setActivo(true);

        usuarioDAO.crear(nuevo);
        return true;
    }

    public void cambiarPassword(int userId, String nuevaPassword) throws SQLException {
        String hash = BCrypt.hashpw(nuevaPassword, BCrypt.gensalt(12));
        usuarioDAO.actualizarPassword(userId, hash);
    }
}
