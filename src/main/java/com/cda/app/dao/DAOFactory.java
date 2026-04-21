package com.cda.app.dao;

// Patron de diseno: Factory Method + Singleton
// Centraliza la creacion de todos los objetos DAO del sistema.
// El resto del codigo puede obtener DAOs a traves de esta fabrica
// sin depender directamente de los constructores concretos.
public class DAOFactory {

    // Patron Singleton: unica instancia de la fabrica en toda la aplicacion
    private static DAOFactory instance;

    private DAOFactory() {}

    public static DAOFactory getInstance() {
        if (instance == null) instance = new DAOFactory();
        return instance;
    }

    // Factory Method: cada metodo crea y retorna el DAO correspondiente
    public VehiculoDAO       getVehiculoDAO()       { return new VehiculoDAO(); }
    public CitaDAO           getCitaDAO()           { return new CitaDAO(); }
    public ClienteDAO        getClienteDAO()        { return new ClienteDAO(); }
    public RecordatorioLogDAO getRecordatorioLogDAO(){ return new RecordatorioLogDAO(); }
    public TarifaDAO         getTarifaDAO()         { return new TarifaDAO(); }
    public UsuarioDAO        getUsuarioDAO()        { return new UsuarioDAO(); }
}
