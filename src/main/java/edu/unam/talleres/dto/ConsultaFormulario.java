package edu.unam.talleres.dto;

import java.util.List;
import java.util.stream.IntStream;

public record ConsultaFormulario(List<TallerOpcion> talleres, String tallerId, String tallerNombre,
        List<InscriptoOpcion> inscriptos, boolean consultado, String desde, String hasta, String error,
        String aviso, int pagina, int totalPaginas) {

    public boolean hayPaginaAnterior() {
        return pagina > 0;
    }

    public boolean hayPaginaSiguiente() {
        return pagina + 1 < totalPaginas;
    }

    public List<Integer> paginas() {
        return IntStream.range(0, totalPaginas).boxed().toList();
    }

    public String enlacePagina(int destino) {
        StringBuilder enlace = new StringBuilder("/talleres?page=").append(destino);
        if (!desde.isEmpty()) {
            enlace.append("&desde=").append(desde);
        }
        if (!hasta.isEmpty()) {
            enlace.append("&hasta=").append(hasta);
        }
        if (!tallerId.isEmpty()) {
            enlace.append("&tallerId=").append(tallerId);
        }
        return enlace.toString();
    }

    public String enlaceDescarga() {
        return "/talleres/" + tallerId + "/inscriptos.csv";
    }

    public ConsultaFormulario conResultado(ConsultaResultado resultado) {
        return new ConsultaFormulario(talleres, tallerId, resultado.tallerNombre(), resultado.inscriptos(),
                true, desde, hasta, error, aviso, pagina, totalPaginas);
    }
}
