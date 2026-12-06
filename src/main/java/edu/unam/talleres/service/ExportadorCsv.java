package edu.unam.talleres.service;

import java.nio.charset.StandardCharsets;

import edu.unam.talleres.dto.ConsultaResultado;
import edu.unam.talleres.dto.InscriptoOpcion;
import org.springframework.stereotype.Component;

/**
 * ADR-012: es la única clase que conoce el formato CSV.
 */
@Component
public class ExportadorCsv implements ExportadorInscriptos {

    private static final String SEPARADOR = ",";

    private static final String FIN_DE_LINEA = "\r\n";

    @Override
    public byte[] exportar(ConsultaResultado resultado) {
        // UC-004 BR-007: encabezado fijo y una fila por cada inscripto vigente.
        StringBuilder csv = new StringBuilder("Nombre,Documento").append(FIN_DE_LINEA);
        for (InscriptoOpcion inscripto : resultado.inscriptos()) {
            csv.append(escapar(inscripto.nombre()))
                    .append(SEPARADOR)
                    .append(escapar(inscripto.documento()))
                    .append(FIN_DE_LINEA);
        }
        return csv.toString().getBytes(StandardCharsets.UTF_8);
    }

    // UC-004 BR-007: coma, comilla o salto de línea obligan a entrecomillar el valor.
    private static String escapar(String valor) {
        if (valor == null) {
            return "";
        }
        boolean requiereComillas = valor.indexOf(',') >= 0
                || valor.indexOf('"') >= 0
                || valor.indexOf('\n') >= 0
                || valor.indexOf('\r') >= 0;
        if (!requiereComillas) {
            return valor;
        }
        return "\"" + valor.replace("\"", "\"\"") + "\"";
    }
}
