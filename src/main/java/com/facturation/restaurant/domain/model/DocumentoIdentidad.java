package com.facturation.restaurant.domain.model;

import java.util.regex.Pattern;

/** Reglas de formato de los documentos de identidad peruanos. */
public final class DocumentoIdentidad {

    private static final Pattern DNI = Pattern.compile("\\d{8}");
    private static final Pattern RUC = Pattern.compile("\\d{11}");

    private DocumentoIdentidad() {}

    public static boolean esDniValido(String dni) {
        return dni != null && DNI.matcher(dni).matches();
    }

    public static boolean esRucValido(String ruc) {
        return ruc != null && RUC.matcher(ruc).matches();
    }
}
