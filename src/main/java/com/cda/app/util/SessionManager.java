package com.cda.app.util;

import com.cda.app.model.Rol;
import com.cda.app.model.Usuario;

// Patron de diseno: Singleton
// Garantiza que exista una unica instancia de SessionManager en toda la aplicacion,
// compartiendo el estado de sesion del usuario entre todos los controladores.
public class SessionManager {

    private static SessionManager instance;
    private Usuario currentUser;

    private SessionManager() {}

    public static SessionManager getInstance() {
        if (instance == null) instance = new SessionManager();
        return instance;
    }

    public void setCurrentUser(Usuario user) { this.currentUser = user; }
    public Usuario getCurrentUser() { return currentUser; }
    public void logout() { currentUser = null; }

    public boolean isLoggedIn() { return currentUser != null; }
    public boolean isAdmin() {
        return currentUser != null && currentUser.getRol() == Rol.ADMINISTRADOR;
    }
}
