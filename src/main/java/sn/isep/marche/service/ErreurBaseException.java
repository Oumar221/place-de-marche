package sn.isep.marche.service;

import java.sql.SQLException;

public class ErreurBaseException extends RuntimeException {

    public ErreurBaseException(SQLException cause) {
        super("Erreur de base de données : " + cause.getMessage(), cause);
    }
}
