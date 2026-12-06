package edu.unam.talleres;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.LocalDate;

import edu.unam.talleres.dto.ConsultaFormulario;
import edu.unam.talleres.dto.InscriptoOpcion;
import edu.unam.talleres.dto.TallerOpcion;
import edu.unam.talleres.model.Inscripcion;
import edu.unam.talleres.model.Taller;
import edu.unam.talleres.repository.InscripcionRepository;
import edu.unam.talleres.repository.TallerRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class UC004ConsultarInscriptosTest {

    private static final String MENSAJE_RANGO_INVALIDO =
            "La fecha \"desde\" no puede ser posterior a la fecha \"hasta\".";

    private static final String MENSAJE_SIN_TALLERES = "No hay talleres para mostrar.";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private TallerRepository talleres;

    @Autowired
    private InscripcionRepository inscripciones;

    @Autowired
    private Clock reloj;

    @Test
    @UseCase(id = "UC-004", businessRules = { "BR-006" })
    void muestraLaPrimeraPaginaConDiezTalleresOrdenadosPorIdentificador() throws Exception {
        Taller primero = taller("Taller 1", 20);
        for (int numero = 2; numero <= 12; numero++) {
            taller("Taller " + numero, 20);
        }

        MvcResult resultado = mvc.perform(get("/talleres"))
                .andExpect(status().isOk())
                .andExpect(view().name("consultar/inscriptos"))
                .andReturn();

        ConsultaFormulario formulario = formulario(resultado);
        assertThat(formulario.talleres()).hasSize(10);
        assertThat(formulario.talleres()).isSortedAccordingTo(
                (uno, otro) -> uno.id().compareTo(otro.id()));
        assertThat(formulario.talleres()).first()
                .isEqualTo(new TallerOpcion(primero.getId(), "Taller 1"));
        assertThat(formulario.pagina()).isZero();
        assertThat(formulario.totalPaginas()).isEqualTo(2);
        // BR-006: la pantalla numera las páginas desde 1.
        assertThat(formulario.paginas()).containsExactly(0, 1);

        String html = html(resultado);
        assertThat(html).contains("Desde", "Hasta", ">1<", ">2<");
    }

    @Test
    @UseCase(id = "UC-004", businessRules = { "BR-002" })
    void muestraLosInscriptosVigentesDelTallerElegidoConNombreYDocumento() throws Exception {
        Taller ceramica = taller("Taller de cerámica", 20);
        Taller teatro = taller("Taller de teatro", 10);
        inscripciones.save(new Inscripcion(ceramica, "Ana Pérez", "30111222"));
        inscripciones.save(new Inscripcion(ceramica, "Beto Gómez", "30222333"));
        inscripciones.save(new Inscripcion(teatro, "Carla Díaz", "30333444"));

        MvcResult resultado = mvc.perform(get("/talleres")
                        .param("tallerId", ceramica.getId().toString()))
                .andExpect(status().isOk())
                .andExpect(view().name("consultar/inscriptos"))
                .andReturn();

        ConsultaFormulario formulario = formulario(resultado);
        assertThat(formulario.consultado()).isTrue();
        assertThat(formulario.tallerId()).isEqualTo(ceramica.getId().toString());
        assertThat(formulario.tallerNombre()).isEqualTo("Taller de cerámica");
        assertThat(formulario.inscriptos()).containsExactly(
                new InscriptoOpcion("Ana Pérez", "30111222"),
                new InscriptoOpcion("Beto Gómez", "30222333"));

        String html = html(resultado);
        assertThat(html).contains("Inscriptos de Taller de cerámica");
        assertThat(html).contains("Ana Pérez", "30111222", "Beto Gómez", "30222333");
        assertThat(html).doesNotContain("Carla Díaz", "30333444");
    }

    @Test
    @UseCase(id = "UC-004", businessRules = { "BR-001" })
    void lasInscripcionesCanceladasNoAparecen() throws Exception {
        Taller taller = taller("Taller de cerámica", 20);
        inscripciones.save(new Inscripcion(taller, "Ana Pérez", "30111222"));
        Inscripcion cancelada = new Inscripcion(taller, "Beto Gómez", "30222333");
        cancelada.cancelar();
        inscripciones.save(cancelada);

        MvcResult resultado = mvc.perform(get("/talleres")
                        .param("tallerId", taller.getId().toString()))
                .andExpect(status().isOk())
                .andExpect(view().name("consultar/inscriptos"))
                .andReturn();

        assertThat(formulario(resultado).inscriptos())
                .containsExactly(new InscriptoOpcion("Ana Pérez", "30111222"));

        String html = html(resultado);
        assertThat(html).doesNotContain("Beto Gómez", "30222333");
    }

    @Test
    @UseCase(id = "UC-004", businessRules = { "BR-003" })
    void elListadoIncluyeTalleresCerradosYConElPlazoVencido() throws Exception {
        LocalDate hoy = LocalDate.now(reloj);
        Taller abierto = taller("Taller de cerámica", 20);
        Taller cerrado = talleres.save(new Taller("Taller de teatro",
                hoy.minusDays(5), hoy.plusDays(5), hoy.plusDays(9), 10));
        cerrado.cerrar(hoy);
        talleres.save(cerrado);
        Taller vencido = talleres.save(new Taller("Taller de música",
                hoy.minusDays(10), hoy.minusDays(1), hoy.plusDays(5), 15));

        MvcResult resultado = mvc.perform(get("/talleres"))
                .andExpect(status().isOk())
                .andReturn();

        assertThat(formulario(resultado).talleres()).containsExactly(
                new TallerOpcion(abierto.getId(), "Taller de cerámica"),
                new TallerOpcion(cerrado.getId(), "Taller de teatro"),
                new TallerOpcion(vencido.getId(), "Taller de música"));
    }

    @Test
    @UseCase(id = "UC-004", businessRules = { "BR-004" })
    void filtraPorFechaDeInicioConUnRangoInclusivoYAdmiteUnaSolaFecha() throws Exception {
        LocalDate hoy = LocalDate.now(reloj);
        Taller temprano = tallerConInicio("Taller temprano", hoy.minusDays(5));
        Taller medio = tallerConInicio("Taller medio", hoy);
        Taller tardio = tallerConInicio("Taller tardío", hoy.plusDays(5));

        ConsultaFormulario conAmbas = formulario(mvc.perform(get("/talleres")
                        .param("desde", hoy.minusDays(5).toString())
                        .param("hasta", hoy.toString()))
                .andExpect(status().isOk())
                .andReturn());
        assertThat(conAmbas.talleres()).containsExactly(
                new TallerOpcion(temprano.getId(), "Taller temprano"),
                new TallerOpcion(medio.getId(), "Taller medio"));
        assertThat(conAmbas.desde()).isEqualTo(hoy.minusDays(5).toString());
        assertThat(conAmbas.hasta()).isEqualTo(hoy.toString());

        ConsultaFormulario soloDesde = formulario(mvc.perform(get("/talleres")
                        .param("desde", hoy.toString()))
                .andExpect(status().isOk())
                .andReturn());
        assertThat(soloDesde.talleres()).containsExactly(
                new TallerOpcion(medio.getId(), "Taller medio"),
                new TallerOpcion(tardio.getId(), "Taller tardío"));

        ConsultaFormulario soloHasta = formulario(mvc.perform(get("/talleres")
                        .param("hasta", hoy.toString()))
                .andExpect(status().isOk())
                .andReturn());
        assertThat(soloHasta.talleres()).containsExactly(
                new TallerOpcion(temprano.getId(), "Taller temprano"),
                new TallerOpcion(medio.getId(), "Taller medio"));

        ConsultaFormulario sinFechas = formulario(mvc.perform(get("/talleres"))
                .andExpect(status().isOk())
                .andReturn());
        assertThat(sinFechas.talleres()).hasSize(3);
    }

    @Test
    @UseCase(id = "UC-004", scenario = "A1: Rango de fechas inválido",
            businessRules = { "BR-005" })
    void unRangoInvalidoNoSeInterpretaComoListadoSinResultados() throws Exception {
        LocalDate hoy = LocalDate.now(reloj);
        tallerConInicio("Taller medio", hoy);
        tallerConInicio("Taller tardío", hoy.plusDays(5));

        MvcResult resultado = mvc.perform(get("/talleres")
                        .param("desde", hoy.toString())
                        .param("hasta", hoy.minusDays(1).toString()))
                .andExpect(status().isOk())
                .andExpect(view().name("consultar/inscriptos"))
                .andReturn();

        ConsultaFormulario formulario = formulario(resultado);
        assertThat(formulario.error()).isEqualTo(MENSAJE_RANGO_INVALIDO);
        assertThat(formulario.aviso()).isNull();
        assertThat(formulario.talleres()).isEmpty();
        // A1: se conservan las fechas ingresadas.
        assertThat(formulario.desde()).isEqualTo(hoy.toString());
        assertThat(formulario.hasta()).isEqualTo(hoy.minusDays(1).toString());
        assertThat(formulario.consultado()).isFalse();

        String html = html(resultado);
        assertThat(html).contains("no puede ser posterior");
        assertThat(html).doesNotContain(MENSAJE_SIN_TALLERES);
    }

    @Test
    @UseCase(id = "UC-004", scenario = "A2: El listado no tiene talleres")
    void sinTalleresOLosQueNoCoincidenLoInformaConservandoLasFechas() throws Exception {
        MvcResult vacioResultado = mvc.perform(get("/talleres"))
                .andExpect(status().isOk())
                .andReturn();
        ConsultaFormulario vacio = formulario(vacioResultado);
        assertThat(vacio.aviso()).isEqualTo(MENSAJE_SIN_TALLERES);
        assertThat(vacio.talleres()).isEmpty();
        assertThat(html(vacioResultado)).contains(MENSAJE_SIN_TALLERES);

        LocalDate hoy = LocalDate.now(reloj);
        tallerConInicio("Taller medio", hoy);
        String desde = hoy.plusDays(100).toString();

        MvcResult resultado = mvc.perform(get("/talleres").param("desde", desde))
                .andExpect(status().isOk())
                .andReturn();

        ConsultaFormulario sinCoincidencias = formulario(resultado);
        assertThat(sinCoincidencias.talleres()).isEmpty();
        assertThat(sinCoincidencias.aviso()).isEqualTo(MENSAJE_SIN_TALLERES);
        assertThat(sinCoincidencias.desde()).isEqualTo(desde);
        assertThat(html(resultado)).contains(MENSAJE_SIN_TALLERES);
    }

    @Test
    @UseCase(id = "UC-004", scenario = "A3: El taller elegido ya no existe")
    void elegirUnTallerEliminadoVuelveAlListadoSinTocarDatos() throws Exception {
        tallerConInicio("Taller de cerámica", LocalDate.now(reloj));
        Taller eliminado = taller("Taller de teatro", 10);
        Long idEliminado = eliminado.getId();
        talleres.delete(eliminado);
        talleres.flush();
        long talleresAntes = talleres.count();
        long inscripcionesAntes = inscripciones.count();

        mvc.perform(get("/talleres").param("tallerId", idEliminado.toString()))
                .andExpect(status().isFound())
                .andExpect(redirectedUrl("/talleres"));

        assertThat(talleres.count()).isEqualTo(talleresAntes);
        assertThat(inscripciones.count()).isEqualTo(inscripcionesAntes);
    }

    @Test
    @UseCase(id = "UC-004", scenario = "A4: Taller sin inscriptos vigentes",
            businessRules = { "BR-001" })
    void unTallerSinInscriptosVigentesLoInforma() throws Exception {
        Taller taller = taller("Taller de cerámica", 20);
        Inscripcion cancelada = new Inscripcion(taller, "Beto Gómez", "30222333");
        cancelada.cancelar();
        inscripciones.save(cancelada);

        MvcResult resultado = mvc.perform(get("/talleres")
                        .param("tallerId", taller.getId().toString()))
                .andExpect(status().isOk())
                .andExpect(view().name("consultar/inscriptos"))
                .andReturn();

        ConsultaFormulario formulario = formulario(resultado);
        assertThat(formulario.consultado()).isTrue();
        assertThat(formulario.inscriptos()).isEmpty();
        assertThat(html(resultado)).contains("El taller no tiene inscriptos vigentes.");
    }

    @Test
    @UseCase(id = "UC-004", scenario = "A5: Descargar los inscriptos en CSV",
            businessRules = { "BR-007" })
    void descargaElCsvConEncabezadoYUnaFilaPorInscriptoVigente() throws Exception {
        Taller taller = taller("Taller de cerámica", 20);
        inscripciones.save(new Inscripcion(taller, "Ana Pérez", "30111222"));
        inscripciones.save(new Inscripcion(taller, "Beto Gómez", "30222333"));
        Inscripcion cancelada = new Inscripcion(taller, "Carla Díaz", "30333444");
        cancelada.cancelar();
        inscripciones.save(cancelada);

        MvcResult resultado = mvc.perform(
                        get("/talleres/{id}/inscriptos.csv", taller.getId()))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", "text/csv; charset=UTF-8"))
                .andExpect(header().string("Content-Disposition",
                        "attachment; filename=\"inscriptos-" + taller.getId() + ".csv\""))
                .andReturn();

        String csv = resultado.getResponse().getContentAsString(StandardCharsets.UTF_8);
        assertThat(csv).isEqualTo("Nombre,Documento\r\n"
                + "Ana Pérez,30111222\r\n"
                + "Beto Gómez,30222333\r\n");
        assertThat(csv).doesNotContain("Carla Díaz");
    }

    @Test
    @UseCase(id = "UC-004", scenario = "A5: Descargar los inscriptos en CSV",
            businessRules = { "BR-007" })
    void elCsvEscapaComaComillaYSaltoDeLinea() throws Exception {
        Taller taller = taller("Taller de cerámica", 20);
        inscripciones.save(new Inscripcion(taller, "Pérez, Ana", "30111222"));
        inscripciones.save(new Inscripcion(taller, "Ana \"la jefa\"", "30222333"));
        inscripciones.save(new Inscripcion(taller, "Ana\nPérez", "30333444"));

        MvcResult resultado = mvc.perform(
                        get("/talleres/{id}/inscriptos.csv", taller.getId()))
                .andExpect(status().isOk())
                .andReturn();

        String csv = resultado.getResponse().getContentAsString(StandardCharsets.UTF_8);
        assertThat(csv).isEqualTo("Nombre,Documento\r\n"
                + "\"Pérez, Ana\",30111222\r\n"
                + "\"Ana \"\"la jefa\"\"\",30222333\r\n"
                + "\"Ana\nPérez\",30333444\r\n");
    }

    @Test
    @UseCase(id = "UC-004", scenario = "A3: El taller elegido ya no existe",
            businessRules = { "BR-007" })
    void exportarUnTallerInexistenteVuelveAlListado() throws Exception {
        mvc.perform(get("/talleres/{id}/inscriptos.csv", 999999L))
                .andExpect(status().isFound())
                .andExpect(redirectedUrl("/talleres"));

        assertThat(inscripciones.count()).isZero();
    }

    @Test
    @UseCase(id = "UC-004", scenario = "A6: El bedel abandona la consulta")
    void abandonarLaConsultaDescartaLaConsultaYLasFechas() throws Exception {
        Taller taller = taller("Taller de cerámica", 20);
        inscripciones.save(new Inscripcion(taller, "Ana Pérez", "30111222"));

        MvcResult resultado = mvc.perform(get("/talleres"))
                .andExpect(status().isOk())
                .andExpect(view().name("consultar/inscriptos"))
                .andReturn();

        ConsultaFormulario formulario = formulario(resultado);
        assertThat(formulario.consultado()).isFalse();
        assertThat(formulario.tallerId()).isEmpty();
        assertThat(formulario.tallerNombre()).isNull();
        assertThat(formulario.inscriptos()).isEmpty();
        assertThat(formulario.desde()).isEmpty();
        assertThat(formulario.hasta()).isEmpty();
        assertThat(html(resultado)).doesNotContain("Inscriptos de");

        // UC-004 postcondición de fallo: no se crea, modifica ni elimina ningún dato.
        assertThat(talleres.count()).isEqualTo(1);
        assertThat(inscripciones.count()).isEqualTo(1);
    }

    @Test
    @UseCase(id = "UC-004", businessRules = { "BR-006" })
    void cambiarDePaginaConservaElFiltroYLoTallerElegido() throws Exception {
        LocalDate hoy = LocalDate.now(reloj);
        long idEnLaSegundaPagina = 0;
        for (int numero = 1; numero <= 12; numero++) {
            Taller creado = tallerConInicio("Taller " + numero, hoy);
            if (numero == 11) {
                idEnLaSegundaPagina = creado.getId();
            }
        }

        MvcResult resultado = mvc.perform(get("/talleres")
                        .param("page", "1")
                        .param("desde", hoy.toString())
                        .param("hasta", hoy.toString())
                        .param("tallerId", Long.toString(idEnLaSegundaPagina)))
                .andExpect(status().isOk())
                .andReturn();

        ConsultaFormulario formulario = formulario(resultado);
        assertThat(formulario.pagina()).isEqualTo(1);
        assertThat(formulario.totalPaginas()).isEqualTo(2);
        assertThat(formulario.talleres()).hasSize(2);
        assertThat(formulario.tallerId()).isEqualTo(Long.toString(idEnLaSegundaPagina));
        assertThat(formulario.consultado()).isTrue();
        assertThat(formulario.enlacePagina(0))
                .isEqualTo("/talleres?page=0&desde=" + hoy + "&hasta=" + hoy
                        + "&tallerId=" + idEnLaSegundaPagina);
    }

    @Test
    @UseCase(id = "UC-004", businessRules = { "BR-008" })
    void laConsultaElFiltroLaPaginacionYLaExportacionSonDeSoloLectura() throws Exception {
        LocalDate hoy = LocalDate.now(reloj);
        Taller taller = tallerConInicio("Taller de cerámica", hoy);
        inscripciones.save(new Inscripcion(taller, "Ana Pérez", "30111222"));
        Inscripcion cancelada = new Inscripcion(taller, "Beto Gómez", "30222333");
        cancelada.cancelar();
        inscripciones.save(cancelada);
        long talleresAntes = talleres.count();
        long inscripcionesAntes = inscripciones.count();

        mvc.perform(get("/talleres")).andExpect(status().isOk());
        mvc.perform(get("/talleres")
                        .param("page", "0")
                        .param("desde", hoy.toString())
                        .param("hasta", hoy.toString())
                        .param("tallerId", taller.getId().toString()))
                .andExpect(status().isOk());
        mvc.perform(get("/talleres/{id}/inscriptos.csv", taller.getId()))
                .andExpect(status().isOk());

        assertThat(talleres.count()).isEqualTo(talleresAntes);
        assertThat(inscripciones.count()).isEqualTo(inscripcionesAntes);
        assertThat(inscripciones.countByTallerAndEstado(taller, Inscripcion.VIGENTE)).isEqualTo(1);
    }

    private Taller taller(String nombre, int cupo) {
        LocalDate hoy = LocalDate.now(reloj);
        return talleres.save(new Taller(nombre, hoy, hoy.plusDays(7), hoy.plusDays(10), cupo));
    }

    private Taller tallerConInicio(String nombre, LocalDate fechaInicio) {
        return talleres.save(new Taller(nombre, fechaInicio.minusDays(10),
                fechaInicio.minusDays(3), fechaInicio, 20));
    }

    private static ConsultaFormulario formulario(MvcResult resultado) {
        return (ConsultaFormulario) resultado.getModelAndView().getModel().get("formulario");
    }

    private static String html(MvcResult resultado) throws Exception {
        return resultado.getResponse().getContentAsString(StandardCharsets.UTF_8);
    }
}
