package edu.unam.talleres;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.Clock;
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
class UC002InscribirUnParticipanteIT {

    private static final String PREFIJO = "IT UC-002 ";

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
    @UseCase(id = "UC-002", businessRules = { "BR-001", "BR-004" })
    void inscribeUnParticipanteYLoConfirma() {
        Taller taller = taller(PREFIJO + "Taller de cerámica", 20);

        abrirLaInscripcion();
        seleccionarTaller(taller.getNombre());
        completar("Ana Pérez", "30111222");
        confirmarLaInscripcion();

        assertThat(pagina.getByText("Participante inscripto.")).isVisible();
        assertThat(pagina.getByLabel("Nombre")).isEmpty();
        assertThat(pagina.getByLabel("Documento")).isEmpty();

        List<Inscripcion> guardadas = inscripciones.findAll();
        assertEquals(1, guardadas.size());
        assertEquals("Ana Pérez", guardadas.getFirst().getNombre());
        assertEquals("30111222", guardadas.getFirst().getDocumento());
        Map<String, Object> fila = jdbc.queryForMap("select estado from inscripcion");
        assertEquals(Inscripcion.VIGENTE.name(), fila.get("estado"));
    }

    @Test
    @UseCase(id = "UC-002", scenario = "A1: Datos faltantes o inválidos", businessRules = { "BR-001" })
    void sinTallerMuestraElMensajeYNoInscribe() {
        // Sin talleres cargados el <select> queda vacío: no hay opción
        // preseleccionada y el formulario envía un tallerId vacío.
        abrirLaInscripcion();
        completar("Ana Pérez", "30111222");
        confirmarLaInscripcion();

        assertThat(pagina.getByText("El taller es obligatorio.")).isVisible();
        assertThat(pagina.getByLabel("Nombre")).hasValue("Ana Pérez");
        assertThat(pagina.getByLabel("Documento")).hasValue("30111222");

        assertEquals(0, inscripciones.count());
    }

    @Test
    @UseCase(id = "UC-002", scenario = "A1: Datos faltantes o inválidos", businessRules = { "BR-001" })
    void sinNombreMuestraElMensajeYNoInscribe() {
        Taller taller = taller(PREFIJO + "Taller de cerámica", 20);

        abrirLaInscripcion();
        seleccionarTaller(taller.getNombre());
        completar("   ", "30111222");
        confirmarLaInscripcion();

        assertThat(pagina.getByText("El nombre es obligatorio.")).isVisible();
        assertThat(pagina.getByLabel("Documento")).hasValue("30111222");

        assertEquals(0, inscripciones.count());
    }

    @Test
    @UseCase(id = "UC-002", scenario = "A1: Datos faltantes o inválidos", businessRules = { "BR-001" })
    void sinDocumentoMuestraElMensajeYNoInscribe() {
        Taller taller = taller(PREFIJO + "Taller de cerámica", 20);

        abrirLaInscripcion();
        seleccionarTaller(taller.getNombre());
        completar("Ana Pérez", "");
        confirmarLaInscripcion();

        assertThat(pagina.getByText("El documento es obligatorio.")).isVisible();
        assertThat(pagina.getByLabel("Nombre")).hasValue("Ana Pérez");

        assertEquals(0, inscripciones.count());
    }

    @Test
    @UseCase(id = "UC-002", scenario = "A2: Cupo completo", businessRules = { "BR-002" })
    void conCupoCompletoMuestraElMensajeYNoInscribe() {
        Taller taller = taller(PREFIJO + "Taller de cerámica", 1);
        inscripciones.save(new Inscripcion(taller, "Ana Pérez", "30111222"));

        abrirLaInscripcion();
        seleccionarTaller(taller.getNombre());
        completar("Beto Gómez", "30222333");
        confirmarLaInscripcion();

        assertThat(pagina.getByText("El taller ya no tiene lugar.")).isVisible();
        assertEquals(1, inscripciones.count());
    }

    @Test
    @UseCase(id = "UC-002", scenario = "A3: Documento ya inscripto", businessRules = { "BR-003" })
    void conDocumentoYaInscriptoMuestraElMensajeYNoInscribe() {
        Taller taller = taller(PREFIJO + "Taller de cerámica", 20);
        inscripciones.save(new Inscripcion(taller, "Ana Pérez", "30111222"));

        abrirLaInscripcion();
        seleccionarTaller(taller.getNombre());
        completar("Ana P.", "30111222");
        confirmarLaInscripcion();

        assertThat(pagina.getByText("La persona ya está inscripta en el taller.")).isVisible();
        assertEquals(1, inscripciones.count());
    }

    @Test
    @UseCase(id = "UC-002", scenario = "A5: El bedel abandona la inscripción")
    void abandonarLaInscripcionDescartaLosDatos() {
        taller(PREFIJO + "Taller de cerámica", 20);

        abrirLaInscripcion();
        completar("Ana Pérez", "30111222");

        pagina.getByRole(AriaRole.LINK, new Page.GetByRoleOptions().setName("Inicio")).click();
        assertThat(pagina.getByRole(AriaRole.HEADING,
                new Page.GetByRoleOptions().setName("Inscripción a talleres"))).isVisible();

        pagina.getByRole(AriaRole.LINK, new Page.GetByRoleOptions().setName("Inscribir un participante")).click();
        assertThat(pagina.getByLabel("Nombre")).isEmpty();
        assertThat(pagina.getByLabel("Documento")).isEmpty();

        assertEquals(0, inscripciones.count());
    }

    @Test
    @UseCase(id = "UC-002", businessRules = { "BR-005", "BR-006" })
    void unTallerConPlazoVencidoNoSeOfrece() {
        LocalDate hoy = LocalDate.now(reloj);
        Taller cerrado = talleres.save(new Taller(PREFIJO + "Taller de música",
                hoy.minusDays(5), hoy.minusDays(1), hoy.plusDays(1), 20));

        abrirLaInscripcion();

        assertThat(pagina.getByRole(AriaRole.OPTION,
                new Page.GetByRoleOptions().setName(cerrado.getNombre()))).hasCount(0);
        assertEquals(0, inscripciones.count());
    }

    @Test
    @UseCase(id = "UC-002", scenario = "A6: Plazo de inscripción vencido", businessRules = { "BR-005" })
    void conElPlazoVencidoAlConfirmarMuestraElMensajeYNoInscribe() {
        Taller taller = taller(PREFIJO + "Taller de música", 20);

        abrirLaInscripcion();
        // El plazo vence mientras el formulario está abierto, antes de confirmar.
        LocalDate hoy = LocalDate.now(reloj);
        jdbc.update("update taller set fecha_alta = ?, fecha_limite = ?, fecha_inicio = ? where id = ?",
                hoy.minusDays(10), hoy.minusDays(1), hoy.plusDays(5), taller.getId());

        seleccionarTaller(taller.getNombre());
        completar("Ana Pérez", "30111222");
        confirmarLaInscripcion();

        assertThat(pagina.getByText("El plazo de inscripción del taller ya venció.")).isVisible();
        assertEquals(0, inscripciones.count());
    }

    @Test
    @UseCase(id = "UC-002", scenario = "A7: El taller tiene las inscripciones cerradas",
            businessRules = { "BR-006" })
    void conLasInscripcionesCerradasMuestraElMensajeYNoInscribe() {
        Taller taller = taller(PREFIJO + "Taller de cerámica", 20);

        abrirLaInscripcion();
        // Otro bedel cierra el taller mientras el formulario sigue abierto.
        taller.cerrar(LocalDate.now(reloj));
        talleres.save(taller);

        seleccionarTaller(taller.getNombre());
        completar("Ana Pérez", "30111222");
        confirmarLaInscripcion();

        assertThat(pagina.getByText("Las inscripciones del taller están cerradas.")).isVisible();
        assertEquals(0, inscripciones.count());
    }

    private Taller taller(String nombre, int cupo) {
        LocalDate hoy = LocalDate.now(reloj);
        return talleres.save(new Taller(nombre, hoy, hoy.plusDays(7), hoy.plusDays(10), cupo));
    }

    private void abrirLaInscripcion() {
        pagina.navigate("http://localhost:" + puerto + "/");
        pagina.getByRole(AriaRole.LINK, new Page.GetByRoleOptions().setName("Inscribir un participante")).click();
        assertThat(pagina.getByRole(AriaRole.HEADING,
                new Page.GetByRoleOptions().setName("Inscribir un participante"))).isVisible();
    }

    private void seleccionarTaller(String nombreTaller) {
        pagina.getByLabel("Taller").selectOption(nombreTaller);
    }

    private void completar(String nombre, String documento) {
        pagina.getByLabel("Nombre").fill(nombre);
        pagina.getByLabel("Documento").fill(documento);
    }

    private void confirmarLaInscripcion() {
        pagina.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Inscribir")).click();
    }

    private void limpiar() {
        inscripciones.deleteAll();
        talleres.deleteAll(talleres.findAll().stream()
                .filter(taller -> taller.getNombre().startsWith(PREFIJO))
                .toList());
    }
}
