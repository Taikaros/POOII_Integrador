package edu.unam.talleres;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.BrowserType;
import com.microsoft.playwright.Download;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Playwright;
import com.microsoft.playwright.options.AriaRole;
import edu.unam.talleres.model.Inscripcion;
import edu.unam.talleres.model.Taller;
import edu.unam.talleres.repository.InscripcionRepository;
import edu.unam.talleres.repository.TallerRepository;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class UC004ConsultarInscriptosIT {

    private static final String PREFIJO = "IT UC-004 ";

    private static final String MENSAJE_RANGO_INVALIDO =
            "La fecha \"desde\" no puede ser posterior a la fecha \"hasta\".";

    private static final String MENSAJE_SIN_TALLERES = "No hay talleres para mostrar.";

    private static Playwright playwright;

    private static Browser navegador;

    @LocalServerPort
    private int puerto;

    @Autowired
    private TallerRepository talleres;

    @Autowired
    private InscripcionRepository inscripciones;

    @Autowired
    private Clock reloj;

    private BrowserContext contexto;

    private Page pagina;

    @BeforeAll
    static void lanzarElNavegador() {
        playwright = Playwright.create();
        navegador = playwright.chromium().launch(new BrowserType.LaunchOptions().setHeadless(true));
    }

    @AfterAll
    static void cerrarElNavegador() {
        if (navegador != null) {
            navegador.close();
        }
        if (playwright != null) {
            playwright.close();
        }
    }

    @BeforeEach
    void abrirUnaPagina() {
        limpiar();
        contexto = navegador.newContext();
        pagina = contexto.newPage();
    }

    @AfterEach
    void cerrarLaPagina() {
        contexto.close();
        limpiar();
    }

    @Test
    @UseCase(id = "UC-004", businessRules = { "BR-001", "BR-002", "BR-004", "BR-006" })
    void recorreElListadoPaginadoFiltraYEligeElTaller() {
        LocalDate hoy = LocalDate.now(reloj);
        for (int numero = 1; numero <= 10; numero++) {
            taller(numero, hoy);
        }
        Taller primero = taller(11, hoy.plusDays(30));
        taller(12, hoy.plusDays(30));
        inscripciones.save(new Inscripcion(primero, "Ana Pérez", "30111222"));
        inscripciones.save(new Inscripcion(primero, "Beto Gómez", "30222333"));
        Inscripcion cancelada = new Inscripcion(primero, "Diego López", "30444555");
        cancelada.cancelar();
        inscripciones.save(cancelada);

        abrirLaConsulta();

        // UC-004 BR-006: primera página de diez talleres ordenados por identificador.
        assertEquals(opcionesEsperadas(1, 10), opcionesDeTalleres());
        assertThat(pagina.getByRole(AriaRole.LINK,
                new Page.GetByRoleOptions().setName("Siguiente"))).isVisible();

        pagina.getByRole(AriaRole.LINK, new Page.GetByRoleOptions().setName("Siguiente")).click();
        assertEquals(opcionesEsperadas(11, 12), opcionesDeTalleres());
        assertThat(pagina.getByRole(AriaRole.LINK,
                new Page.GetByRoleOptions().setName("Anterior"))).isVisible();

        pagina.getByRole(AriaRole.LINK, new Page.GetByRoleOptions().setName("Anterior")).click();
        assertEquals(opcionesEsperadas(1, 10), opcionesDeTalleres());

        // UC-004 BR-004: el filtro por fecha de inicio acota el listado.
        pagina.getByLabel("Desde").fill(hoy.plusDays(30).toString());
        confirmarLaConsulta();
        assertEquals(opcionesEsperadas(11, 12), opcionesDeTalleres());

        seleccionarTaller(primero.getNombre());
        confirmarLaConsulta();

        // UC-004 BR-001 / BR-002: nombre y documento de los inscriptos vigentes.
        assertThat(pagina.getByRole(AriaRole.HEADING,
                new Page.GetByRoleOptions().setName("Inscriptos de " + primero.getNombre()))).isVisible();
        assertThat(pagina.getByText("Ana Pérez")).isVisible();
        assertThat(pagina.getByText("30111222")).isVisible();
        assertThat(pagina.getByText("Beto Gómez")).isVisible();
        assertThat(pagina.getByText("30222333")).isVisible();
        assertThat(pagina.getByText("Diego López")).isHidden();
        assertThat(pagina.getByText("Carla Díaz")).isHidden();
    }

    @Test
    @UseCase(id = "UC-004", scenario = "A1: Rango de fechas inválido", businessRules = { "BR-005" })
    void unRangoInvalidoMuestraElMensajeYConservaLasFechas() {
        LocalDate hoy = LocalDate.now(reloj);
        taller(1, hoy);

        abrirLaConsulta();
        pagina.getByLabel("Desde").fill(hoy.toString());
        pagina.getByLabel("Hasta").fill(hoy.minusDays(1).toString());
        confirmarLaConsulta();

        assertThat(pagina.getByText(MENSAJE_RANGO_INVALIDO,
                new Page.GetByTextOptions().setExact(true))).isVisible();
        assertThat(pagina.getByText(MENSAJE_SIN_TALLERES)).hasCount(0);
        assertThat(pagina.getByLabel("Desde")).hasValue(hoy.toString());
        assertThat(pagina.getByLabel("Hasta")).hasValue(hoy.minusDays(1).toString());
    }

    @Test
    @UseCase(id = "UC-004", scenario = "A2: El listado no tiene talleres")
    void sinTalleresOLosQueNoCoincidenLoInformaConservandoLasFechas() {
        abrirLaConsulta();
        assertThat(pagina.getByText(MENSAJE_SIN_TALLERES,
                new Page.GetByTextOptions().setExact(true))).isVisible();

        LocalDate hoy = LocalDate.now(reloj);
        taller(1, hoy);
        String desde = hoy.plusDays(100).toString();

        pagina.getByLabel("Desde").fill(desde);
        confirmarLaConsulta();

        assertThat(pagina.getByText(MENSAJE_SIN_TALLERES,
                new Page.GetByTextOptions().setExact(true))).isVisible();
        assertThat(pagina.getByLabel("Desde")).hasValue(desde);
    }

    @Test
    @UseCase(id = "UC-004", scenario = "A3: El taller elegido ya no existe")
    void elegirUnTallerEliminadoVuelveAlListadoSinTocarDatos() {
        taller(1, LocalDate.now(reloj));
        Taller eliminado = taller(2, LocalDate.now(reloj));

        abrirLaConsulta();
        seleccionarTaller(eliminado.getNombre());
        // Otro bedel elimina el taller elegido mientras el formulario sigue abierto.
        talleres.delete(eliminado);
        talleres.flush();
        long talleresDespuesDeBorrar = talleres.count();
        long inscripcionesAntes = inscripciones.count();

        confirmarLaConsulta();

        assertThat(pagina).hasURL("http://localhost:" + puerto + "/talleres");
        assertThat(pagina.getByRole(AriaRole.HEADING,
                new Page.GetByRoleOptions().setName("Consultar inscriptos"))).isVisible();
        assertThat(pagina.getByRole(AriaRole.OPTION,
                new Page.GetByRoleOptions().setName(eliminado.getNombre()))).hasCount(0);
        assertEquals(talleresDespuesDeBorrar, talleres.count());
        assertEquals(inscripcionesAntes, inscripciones.count());
    }

    @Test
    @UseCase(id = "UC-004", scenario = "A4: Taller sin inscriptos vigentes", businessRules = { "BR-001" })
    void tallerSinInscriptosVigentesMuestraElMensaje() {
        Taller taller = taller(1, LocalDate.now(reloj));
        Inscripcion cancelada = new Inscripcion(taller, "Diego López", "30444555");
        cancelada.cancelar();
        inscripciones.save(cancelada);

        abrirLaConsulta();
        seleccionarTaller(taller.getNombre());
        confirmarLaConsulta();

        assertThat(pagina.getByRole(AriaRole.HEADING,
                new Page.GetByRoleOptions().setName("Inscriptos de " + taller.getNombre()))).isVisible();
        assertThat(pagina.getByText("El taller no tiene inscriptos vigentes.")).isVisible();
        assertThat(pagina.getByText("Diego López")).isHidden();
        assertThat(pagina.getByRole(AriaRole.LINK,
                new Page.GetByRoleOptions().setName("Descargar CSV"))).hasCount(0);
    }

    @Test
    @UseCase(id = "UC-004", scenario = "A5: Descargar los inscriptos en CSV",
            businessRules = { "BR-001", "BR-007" })
    void descargaElCsvDelTallerElegido() throws Exception {
        Taller taller = taller(1, LocalDate.now(reloj));
        inscripciones.save(new Inscripcion(taller, "Ana Pérez", "30111222"));
        inscripciones.save(new Inscripcion(taller, "Beto Gómez", "30222333"));
        Inscripcion cancelada = new Inscripcion(taller, "Carla Díaz", "30333444");
        cancelada.cancelar();
        inscripciones.save(cancelada);

        abrirLaConsulta();
        seleccionarTaller(taller.getNombre());
        confirmarLaConsulta();

        Download descarga = pagina.waitForDownload(() -> pagina.getByRole(AriaRole.LINK,
                new Page.GetByRoleOptions().setName("Descargar CSV")).click());

        assertEquals("inscriptos-" + taller.getId() + ".csv", descarga.suggestedFilename());
        String csv = Files.readString(descarga.path(), StandardCharsets.UTF_8);
        assertEquals("Nombre,Documento\r\n"
                + "Ana Pérez,30111222\r\n"
                + "Beto Gómez,30222333\r\n", csv);
        assertFalse(csv.contains("Carla Díaz"));
    }

    @Test
    @UseCase(id = "UC-004", scenario = "A6: El bedel abandona la consulta")
    void abandonarLaConsultaDescartaLaConsultaYLasFechas() {
        Taller taller = taller(1, LocalDate.now(reloj));
        inscripciones.save(new Inscripcion(taller, "Ana Pérez", "30111222"));

        abrirLaConsulta();
        pagina.getByLabel("Desde").fill(LocalDate.now(reloj).toString());
        pagina.getByLabel("Taller").selectOption(taller.getNombre());

        pagina.getByRole(AriaRole.LINK, new Page.GetByRoleOptions().setName("Inicio")).click();
        assertThat(pagina.getByRole(AriaRole.HEADING,
                new Page.GetByRoleOptions().setName("Inscripción a talleres"))).isVisible();

        abrirLaConsulta();
        assertThat(pagina.getByLabel("Desde")).isEmpty();
        assertThat(pagina.getByLabel("Hasta")).isEmpty();
        assertThat(pagina.getByLabel("Taller")).hasValue("");
        assertThat(pagina.getByRole(AriaRole.HEADING,
                new Page.GetByRoleOptions().setLevel(2))).hasCount(0);

        assertEquals(1, talleres.count());
        assertEquals(1, inscripciones.count());
    }

    private Taller taller(int numero, LocalDate fechaInicio) {
        return talleres.save(new Taller(nombre(numero), fechaInicio.minusDays(10),
                fechaInicio.minusDays(3), fechaInicio, 20));
    }

    private static String nombre(int numero) {
        return PREFIJO + String.format("Taller %02d", numero);
    }

    private List<String> opcionesEsperadas(int desde, int hasta) {
        List<String> opciones = new ArrayList<>();
        opciones.add("Todos los talleres");
        for (int numero = desde; numero <= hasta; numero++) {
            opciones.add(nombre(numero));
        }
        return opciones;
    }

    private List<String> opcionesDeTalleres() {
        return pagina.getByRole(AriaRole.OPTION).allTextContents();
    }

    private void abrirLaConsulta() {
        pagina.navigate("http://localhost:" + puerto + "/");
        pagina.getByRole(AriaRole.LINK, new Page.GetByRoleOptions().setName("Consultar inscriptos")).click();
        assertThat(pagina.getByRole(AriaRole.HEADING,
                new Page.GetByRoleOptions().setName("Consultar inscriptos"))).isVisible();
    }

    private void seleccionarTaller(String nombreTaller) {
        pagina.getByLabel("Taller").selectOption(nombreTaller);
    }

    private void confirmarLaConsulta() {
        pagina.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Consultar")).click();
    }

    private void limpiar() {
        inscripciones.deleteAll();
        talleres.deleteAll(talleres.findAll().stream()
                .filter(taller -> taller.getNombre().startsWith(PREFIJO))
                .toList());
    }
}
