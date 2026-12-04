package edu.unam.talleres.dto;

public record FormularioAltaTaller(String nombre, String fechaLimite, String fechaInicio, String cupo,
        String error, String mensaje) {

    public static FormularioAltaTaller vacio() {
        return new FormularioAltaTaller("", "", "", "", null, null);
    }

    public static FormularioAltaTaller conError(String nombre, String fechaLimite, String fechaInicio,
            String cupo, String error) {
        return new FormularioAltaTaller(nombre, fechaLimite, fechaInicio, cupo, error, null);
    }
}
