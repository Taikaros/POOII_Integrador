package edu.unam.talleres.service;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import edu.unam.talleres.dto.ConsultaFormulario;
import edu.unam.talleres.dto.ConsultaResultado;
import edu.unam.talleres.dto.InscriptoOpcion;
import edu.unam.talleres.dto.TallerOpcion;
import edu.unam.talleres.model.Inscripcion;
import edu.unam.talleres.model.Taller;
import edu.unam.talleres.repository.InscripcionRepository;
import edu.unam.talleres.repository.TallerRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ConsultaService {

    private static final int TAMANO_PAGINA = 10;

    private static final String MENSAJE_RANGO_INVALIDO =
            "La fecha \"desde\" no puede ser posterior a la fecha \"hasta\".";

    private static final String MENSAJE_SIN_TALLERES = "No hay talleres para mostrar.";

    private final TallerRepository talleres;

    private final InscripcionRepository inscripciones;

    private final ExportadorInscriptos exportador;

    public ConsultaService(TallerRepository talleres, InscripcionRepository inscripciones,
            ExportadorInscriptos exportador) {
        this.talleres = talleres;
        this.inscripciones = inscripciones;
        this.exportador = exportador;
    }

    @Transactional(readOnly = true)
    public ConsultaFormulario listado(LocalDate desde, LocalDate hasta, Long tallerId, int pagina) {
        String desdeTexto = desde == null ? "" : desde.toString();
        String hastaTexto = hasta == null ? "" : hasta.toString();
        String tallerIdTexto = tallerId == null ? "" : tallerId.toString();
        if (desde != null && hasta != null && desde.isAfter(hasta)) {
            // UC-004 BR-005 / A1: un rango inválido no se interpreta como listado sin resultados.
            return new ConsultaFormulario(List.of(), tallerIdTexto, null, List.of(), false, desdeTexto,
                    hastaTexto, MENSAJE_RANGO_INVALIDO, null, 0, 0);
        }
        int paginaSolicitada = Math.max(pagina, 0);
        // UC-004 BR-006 / C-005: tamaño de página fijo, orden por id ascendente y
        // numeración en base 1 en la pantalla.
        Page<Taller> paginaTalleres = talleres.buscarPorFechaInicio(desde, hasta,
                PageRequest.of(paginaSolicitada, TAMANO_PAGINA, Sort.by("id").ascending()));
        List<TallerOpcion> opciones = paginaTalleres.getContent().stream()
                .map(taller -> new TallerOpcion(taller.getId(), taller.getNombre()))
                .toList();
        // UC-004 A2: sin talleres o sin coincidencias se informa, conservando el filtro.
        String aviso = paginaTalleres.getTotalElements() == 0 ? MENSAJE_SIN_TALLERES : null;
        return new ConsultaFormulario(opciones, tallerIdTexto, null, List.of(), false, desdeTexto, hastaTexto,
                null, aviso, paginaSolicitada, paginaTalleres.getTotalPages());
    }

    @Transactional(readOnly = true)
    public Optional<ConsultaResultado> consulta(Long tallerId) {
        // ADR-006: la ausencia del taller se expresa en la firma, con un Optional.
        return talleres.findById(tallerId).map(taller -> new ConsultaResultado(taller.getNombre(),
                // UC-004 BR-001: la consulta muestra únicamente las inscripciones en estado vigente.
                inscripciones.findByTallerAndEstadoOrderByIdAsc(taller, Inscripcion.VIGENTE).stream()
                        // UC-004 BR-002: de cada inscripto se muestran el nombre y el documento.
                        .map(inscripcion -> new InscriptoOpcion(inscripcion.getNombre(),
                                inscripcion.getDocumento()))
                        .toList()));
    }

    @Transactional(readOnly = true)
    public Optional<byte[]> exportar(Long tallerId) {
        // UC-004 BR-008 / ADR-012: la exportación reutiliza la consulta y es de solo lectura.
        return consulta(tallerId).map(exportador::exportar);
    }
}
