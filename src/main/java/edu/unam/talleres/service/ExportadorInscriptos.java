package edu.unam.talleres.service;

import edu.unam.talleres.dto.ConsultaResultado;

/**
 * ADR-012: el formato de exportación queda aislado detrás de una estrategia.
 */
public interface ExportadorInscriptos {

    byte[] exportar(ConsultaResultado resultado);
}
