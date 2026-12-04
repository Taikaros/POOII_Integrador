package edu.unam.talleres;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.BrowserType;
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
import org.springframework.jdbc.core.JdbcTemplate;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class UC003CancelarUnaInscripcionIT {

    private static final String PREFIJO = "IT UC-003 ";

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
    @UseCase(id = "UC-003", businessRules = { "BR-001", "BR-002", "BR-003" })
    void cancelaUnaInscripcionYLoConfirma() {
        Taller taller = taller(PREFIJO + "Taller de cerámica", 20);
        Inscripcion inscripcion = inscripciones.save(new Inscripcion(taller, "Ana Pérez", "30111222"));

        abrirLaCancelacion();
        seleccionarInscripcion(taller.getNombre() + " - Ana Pérez - 30111222");
        confirmarLaCancelacion();

        assertThat(pagina.getByText("Inscripción cancelada.")).isVisible();

        List<Inscripcion> guardadas = inscripciones.findAll();
        assertEquals(1, guardadas.size());
        assertEquals("Ana Pérez", guardadas.getFirst().getNombre());
        assertEquals("30111222", guardadas.getFirst().getDocumento());
        
        Map<String, Object> fila = jdbc.queryForMap("select estado from inscripcion");
        assertEquals(Inscripcion.CANCELADA.name(), fila.get("estado"));
    }

    @Test
    @UseCase(id = "UC-003", scenario = "A2: El bedel abandona la cancelación")
    void abandonarLaCancelacionDescartaLaOperacion() {
        Taller taller = taller(PREFIJO + "Taller de cerámica", 20);
        inscripciones.save(new Inscripcion(taller, "Ana Pérez", "30111222"));

        abrirLaCancelacion();
        
        pagina.getByRole(AriaRole.LINK, new Page.GetByRoleOptions().setName("Inicio")).click();
        assertThat(pagina.getByRole(AriaRole.HEADING,
                new Page.GetByRoleOptions().setName("Inscripción a talleres"))).isVisible();

        Map<String, Object> fila = jdbc.queryForMap("select estado from inscripcion");
        assertEquals(Inscripcion.VIGENTE.name(), fila.get("estado"));
    }

    private Taller taller(String nombre, int cupo) {
        LocalDate hoy = LocalDate.now();
        return talleres.save(new Taller(nombre, hoy, hoy.plusDays(7), hoy.plusDays(10), cupo));
    }

    private void abrirLaCancelacion() {
        pagina.navigate("http://localhost:" + puerto + "/");
        pagina.getByRole(AriaRole.LINK, new Page.GetByRoleOptions().setName("Cancelar una inscripción")).click();
        assertThat(pagina.getByRole(AriaRole.HEADING,
                new Page.GetByRoleOptions().setName("Cancelar una inscripción"))).isVisible();
    }

    private void seleccionarInscripcion(String etiquetaInscripcion) {
        pagina.getByLabel("Inscripción").selectOption(etiquetaInscripcion);
    }

    private void confirmarLaCancelacion() {
        pagina.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Cancelar")).click();
    }

    private void limpiar() {
        inscripciones.deleteAll();
        talleres.deleteAll(talleres.findAll().stream()
                .filter(taller -> taller.getNombre().startsWith(PREFIJO))
                .toList());
    }
}
