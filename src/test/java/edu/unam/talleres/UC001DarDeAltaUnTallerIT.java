package edu.unam.talleres;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.BrowserType;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Playwright;
import com.microsoft.playwright.options.AriaRole;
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
import org.springframework.jdbc.core.JdbcTemplate;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class UC001DarDeAltaUnTallerIT {

    private static final DateTimeFormatter FORMATO_FECHA = DateTimeFormatter.ofPattern("dd/MM/uuuu");

    private static final String PREFIJO = "IT UC-001 ";

    private static Playwright playwright;

    private static Browser navegador;

    @LocalServerPort
    private int puerto;

    @Autowired
    private TallerRepository talleres;

    @Autowired
    private InscripcionRepository inscripciones;

    @Autowired
    private JdbcTemplate jdbc;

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
    @UseCase(id = "UC-001", businessRules = { "BR-001", "BR-002", "BR-003" })
    void daDeAltaUnTallerYLoConfirma() {
        LocalDate fecha = LocalDate.now().plusDays(7);

        abrirElAlta();
        completar("Taller de cerámica", fecha, "20");
        confirmarElAlta();

        assertThat(pagina.getByText("Taller dado de alta.")).isVisible();
        assertThat(pagina.getByLabel("Nombre")).isEmpty();
        assertThat(pagina.getByLabel("Fecha")).isEmpty();
        assertThat(pagina.getByLabel("Cupo")).isEmpty();

        List<Taller> guardados = talleres.findAll();
        assertEquals(1, guardados.size());
        assertEquals(PREFIJO + "Taller de cerámica", guardados.getFirst().getNombre());
        Map<String, Object> fila = jdbc.queryForMap("select fecha, cupo from taller");
        assertEquals(fecha, aFecha(fila.get("fecha")));
        assertEquals(20, ((Number) fila.get("cupo")).intValue());

        // UC-001 BR-003: el taller nace abierto y puede recibir inscripciones.
        pagina.getByRole(AriaRole.LINK, new Page.GetByRoleOptions().setName("Inscribir un participante")).click();
        assertThat(pagina.getByRole(AriaRole.OPTION,
                new Page.GetByRoleOptions().setName(PREFIJO + "Taller de cerámica"))).hasCount(1);
    }

    @Test
    @UseCase(id = "UC-001", scenario = "A1: Datos faltantes o inválidos", businessRules = { "BR-002" })
    void conDatosInvalidosMuestraElMensajeYConservaLosDatos() {
        LocalDate fecha = LocalDate.now().plusDays(7);

        abrirElAlta();
        completar("Taller de cerámica", fecha, "0");
        confirmarElAlta();

        assertThat(pagina.getByText(
                "El cupo debe ser un número entero mayor que cero y menor o igual a cien.")).isVisible();
        assertThat(pagina.getByLabel("Nombre")).hasValue(PREFIJO + "Taller de cerámica");
        assertThat(pagina.getByLabel("Fecha")).hasValue(fecha.format(FORMATO_FECHA));
        assertThat(pagina.getByLabel("Cupo")).hasValue("0");

        assertEquals(0, talleres.count());
    }

    @Test
    @UseCase(id = "UC-001", scenario = "A2: El bedel abandona el alta")
    void abandonarElAltaDescartaLosDatos() {
        abrirElAlta();
        completar("Taller de cerámica", LocalDate.now().plusDays(7), "20");

        pagina.getByRole(AriaRole.LINK, new Page.GetByRoleOptions().setName("Inicio")).click();
        assertThat(pagina.getByRole(AriaRole.HEADING,
                new Page.GetByRoleOptions().setName("Inscripción a talleres"))).isVisible();

        pagina.getByRole(AriaRole.LINK, new Page.GetByRoleOptions().setName("Dar de alta un taller")).click();
        assertThat(pagina.getByLabel("Nombre")).isEmpty();
        assertThat(pagina.getByLabel("Fecha")).isEmpty();
        assertThat(pagina.getByLabel("Cupo")).isEmpty();

        assertEquals(0, talleres.count());
    }

    private void abrirElAlta() {
        pagina.navigate("http://localhost:" + puerto + "/");
        pagina.getByRole(AriaRole.LINK, new Page.GetByRoleOptions().setName("Dar de alta un taller")).click();
        assertThat(pagina.getByRole(AriaRole.HEADING,
                new Page.GetByRoleOptions().setName("Dar de alta un taller"))).isVisible();
    }

    private void completar(String nombre, LocalDate fecha, String cupo) {
        pagina.getByLabel("Nombre").fill(PREFIJO + nombre);
        pagina.getByLabel("Fecha").fill(fecha.format(FORMATO_FECHA));
        pagina.getByLabel("Cupo").fill(cupo);
    }

    private void confirmarElAlta() {
        pagina.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Dar de alta")).click();
    }

    private void limpiar() {
        inscripciones.deleteAll();
        talleres.deleteAll(talleres.findAll().stream()
                .filter(taller -> taller.getNombre().startsWith(PREFIJO))
                .toList());
    }

    private static LocalDate aFecha(Object valor) {
        return valor instanceof LocalDate local ? local : ((java.sql.Date) valor).toLocalDate();
    }
}
