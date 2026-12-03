package edu.unam.talleres.model;

/**
 * ADR-008: el conflicto de bloqueo optimista se expresa como una excepción de
 * dominio que conserva el mensaje de negocio y la causa original.
 */
public class ConflictoDeConcurrenciaException extends RuntimeException {

    public ConflictoDeConcurrenciaException(String message, Throwable cause) {
        super(message, cause);
    }
}
