package edu.unam.talleres;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.Clock;
import java.time.LocalDate;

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
class UC005CerrarLaInscripcionDeUnTallerIT {

    private static final String PREFIJO = "IT UC-005 ";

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
    @UseCase(id = "UC-005", businessRules = { "BR-001", "BR-002", "BR-003", "BR-004" })
    void cierraLasInscripcionesDelTallerYLoConfirma() {
        Taller ceramica = taller(PREFIJO + "Taller de cerámica", 20);
        tallerCerrado(PREFIJO + "Taller de teatro", 10);
        tallerVencido(PREFIJO + "Taller de música", 15);
        Inscripcion ana = inscripciones.save(new Inscripcion(ceramica, "Ana Pérez", "30111222"));
        Inscripcion cierreDeCarla = new Inscripcion(ceramica, "Carla Díaz", "30333444");
        cierreDeCarla.cancelar();
        Inscripcion carlaCancelada = inscripciones.save(cierreDeCarla);
        LocalDate fechaLimite = ceramica.getFechaLimite();

        abrirElCierre();
        // UC-005 BR-001: solo se ofrecen los talleres con las inscripciones abiertas.
        assertThat(pagina.getByRole(AriaRole.OPTION,
                new Page.GetByRoleOptions().setName(ceramica.getNombre()))).hasCount(1);
        assertThat(pagina.getByRole(AriaRole.OPTION,
                new Page.GetByRoleOptions().setName(PREFIJO + "Taller de teatro"))).hasCount(0);
        assertThat(pagina.getByRole(AriaRole.OPTION,
                new Page.GetByRoleOptions().setName(PREFIJO + "Taller de música"))).hasCount(0);

        seleccionarTaller(ceramica.getNombre());
        confirmarElCierre();

        assertThat(pagina.getByText("Inscripciones cerradas.")).isVisible();
        assertThat(pagina.getByRole(AriaRole.OPTION,
                new Page.GetByRoleOptions().setName(ceramica.getNombre()))).hasCount(0);
        assertEquals("CERRADO", estadoDeTaller(ceramica));
        // UC-005 BR-004: el cierre conserva inscriptos y fecha límite.
        assertEquals("VIGENTE", estadoDeInscripcion(ana));
        assertEquals("CANCELADA", estadoDeInscripcion(carlaCancelada));
        assertEquals(fechaLimite, jdbc.queryForObject(
                "select fecha_limite from taller where id = ?", java.sql.Date.class, ceramica.getId())
                .toLocalDate());

        // UC-005 BR-003: el taller cerrado no recibe inscripciones nuevas.
        pagina.getByRole(AriaRole.LINK,
                new Page.GetByRoleOptions().setName("Inscribir un participante")).click();
        assertThat(pagina.getByRole(AriaRole.OPTION,
                new Page.GetByRoleOptions().setName(ceramica.getNombre()))).hasCount(0);
    }

    @Test
    @UseCase(id = "UC-005", scenario = "A1: No hay talleres con las inscripciones abiertas",
            businessRules = { "BR-001" })
    void sinTalleresConLasInscripcionesAbiertasLoInforma() {
        tallerCerrado(PREFIJO + "Taller de cerámica", 20);
        tallerVencido(PREFIJO + "Taller de teatro", 10);

        abrirElCierre();

        assertThat(pagina.getByText("No hay talleres con las inscripciones abiertas.")).isVisible();
        assertThat(pagina.getByLabel("Taller")).hasCount(0);
        assertEquals(2, talleres.count());
    }

    @Test
    @UseCase(id = "UC-005", scenario = "A2: El taller ya está cerrado", businessRules = { "BR-002" })
    void cerrarUnTallerYaCerradoMuestraElMensaje() {
        Taller ceramica = taller(PREFIJO + "Taller de cerámica", 20);
        Taller teatro = taller(PREFIJO + "Taller de teatro", 10);

        abrirElCierre();
        // Otro bedel cierra el taller elegido mientras el formulario sigue abierto.
        Page otraPagina = contexto.newPage();
        try {
            abrirElCierreEn(otraPagina);
            seleccionarTallerEn(otraPagina, ceramica.getNombre());
            confirmarElCierreEn(otraPagina);
            assertThat(otraPagina.getByText("Inscripciones cerradas.")).isVisible();
        } finally {
            otraPagina.close();
        }

        seleccionarTaller(ceramica.getNombre());
        confirmarElCierre();

        assertThat(pagina.getByText("Las inscripciones del taller ya están cerradas.")).isVisible();
        assertEquals("CERRADO", estadoDeTaller(ceramica));
        assertEquals("ABIERTO", estadoDeTaller(teatro));
    }

    @Test
    @UseCase(id = "UC-005", scenario = "A4: El plazo de inscripción venció", businessRules = { "BR-001" })
    void conElPlazoVencidoMuestraElMensajeYNoCierra() {
        Taller ceramica = taller(PREFIJO + "Taller de cerámica", 20);
        Taller teatro = taller(PREFIJO + "Taller de teatro", 10);

        abrirElCierre();
        // El plazo vence mientras el formulario está abierto, antes de confirmar.
        LocalDate hoy = LocalDate.now(reloj);
        jdbc.update("update taller set fecha_alta = ?, fecha_limite = ?, fecha_inicio = ? where id = ?",
                hoy.minusDays(10), hoy.minusDays(1), hoy.plusDays(5), ceramica.getId());

        seleccionarTaller(ceramica.getNombre());
        confirmarElCierre();

        assertThat(pagina.getByText("El plazo de inscripción del taller ya venció.")).isVisible();
        assertThat(pagina.getByRole(AriaRole.OPTION,
                new Page.GetByRoleOptions().setName(ceramica.getNombre()))).hasCount(0);
        assertEquals("ABIERTO", estadoDeTaller(ceramica));
        assertEquals("ABIERTO", estadoDeTaller(teatro));
    }

    @Test
    @UseCase(id = "UC-005", scenario = "A5: El bedel abandona el cierre")
    void abandonarElCierreNoCambiaNingunTaller() {
        Taller ceramica = taller(PREFIJO + "Taller de cerámica", 20);
        Taller teatro = taller(PREFIJO + "Taller de teatro", 10);

        abrirElCierre();

        pagina.getByRole(AriaRole.LINK, new Page.GetByRoleOptions().setName("Inicio")).click();
        assertThat(pagina.getByRole(AriaRole.HEADING,
                new Page.GetByRoleOptions().setName("Inscripción a talleres"))).isVisible();

        assertEquals(2, talleres.count());
        assertEquals("ABIERTO", estadoDeTaller(ceramica));
        assertEquals("ABIERTO", estadoDeTaller(teatro));
    }

    private Taller taller(String nombre, int cupo) {
        LocalDate hoy = LocalDate.now(reloj);
        return talleres.save(new Taller(nombre, hoy, hoy.plusDays(7), hoy.plusDays(10), cupo));
    }

    private Taller tallerCerrado(String nombre, int cupo) {
        Taller taller = taller(nombre, cupo);
        taller.cerrar(LocalDate.now(reloj));
        return talleres.save(taller);
    }

    private Taller tallerVencido(String nombre, int cupo) {
        LocalDate hoy = LocalDate.now(reloj);
        return talleres.save(
                new Taller(nombre, hoy.minusDays(10), hoy.minusDays(1), hoy.plusDays(5), cupo));
    }

    private String estadoDeTaller(Taller taller) {
        return jdbc.queryForObject("select estado from taller where id = ?", String.class,
                taller.getId());
    }

    private String estadoDeInscripcion(Inscripcion inscripcion) {
        return jdbc.queryForObject("select estado from inscripcion where id = ?", String.class,
                inscripcion.getId());
    }

    private void abrirElCierre() {
        abrirElCierreEn(pagina);
    }

    private void abrirElCierreEn(Page destino) {
        destino.navigate("http://localhost:" + puerto + "/");
        destino.getByRole(AriaRole.LINK,
                new Page.GetByRoleOptions().setName("Cerrar inscripciones")).click();
        assertThat(destino.getByRole(AriaRole.HEADING,
                new Page.GetByRoleOptions().setName("Cerrar inscripciones"))).isVisible();
    }

    private void seleccionarTaller(String nombreTaller) {
        seleccionarTallerEn(pagina, nombreTaller);
    }

    private void seleccionarTallerEn(Page destino, String nombreTaller) {
        destino.getByLabel("Taller").selectOption(nombreTaller);
    }

    private void confirmarElCierre() {
        confirmarElCierreEn(pagina);
    }

    private void confirmarElCierreEn(Page destino) {
        destino.getByRole(AriaRole.BUTTON,
                new Page.GetByRoleOptions().setName("Cerrar inscripciones")).click();
    }

    private void limpiar() {
        inscripciones.deleteAll();
        talleres.deleteAll(talleres.findAll().stream()
                .filter(taller -> taller.getNombre().startsWith(PREFIJO))
                .toList());
    }
}
