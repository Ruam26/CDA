package com.cda.app.util;

import java.time.Year;
import java.util.regex.Pattern;

public final class Validators {

    private static final Pattern EMAIL   = Pattern.compile("^[\\w._%+\\-]+@[\\w.\\-]+\\.[a-zA-Z]{2,}$");
    private static final Pattern TELEFONO = Pattern.compile("^[0-9]{7,15}$");
    private static final Pattern CEDULA  = Pattern.compile("^[0-9]{5,15}$");
    private static final Pattern PLACA   = Pattern.compile("^[A-Za-z]{3}[0-9]{2}[A-Za-z0-9]$|^[A-Za-z]{3}[0-9]{3}$");

    private Validators() {}

    public static boolean isValidEmail(String email) {
        return email != null && EMAIL.matcher(email.trim()).matches();
    }

    public static boolean isValidTelefono(String telefono) {
        return telefono != null && TELEFONO.matcher(telefono.trim()).matches();
    }

    public static boolean isValidCedula(String cedula) {
        return cedula != null && CEDULA.matcher(cedula.trim()).matches();
    }

    public static boolean isValidPlaca(String placa) {
        return placa != null && PLACA.matcher(placa.trim().toUpperCase()).matches();
    }

    public static boolean isValidModelo(int modelo) {
        int currentYear = Year.now().getValue();
        return modelo >= 1980 && modelo <= currentYear + 1;
    }

    public static boolean notEmpty(String value) {
        return value != null && !value.trim().isEmpty();
    }
}
