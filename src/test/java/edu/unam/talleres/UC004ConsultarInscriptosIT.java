package edu.unam.talleres;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;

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

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class UC004ConsultarInscriptosIT {

    private static final String PREFIJO = "IT UC-004 ";

    private static Playwright playwright;

    private static Browser navegador;

    @LocalServerPort
    private int puerto;

    @Autowired
    private TallerRepository talleres;

    @Autowired
    private InscripcionRepository inscripciones;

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
    @UseCase(id = "UC-004", businessRules = { "BR-001", "BR-002" })
    void muestraInscriptosVigentesDelTallerElegido() {
        Taller ceramica = taller(PREFIJO + "Taller de cerámica", 20);
        Taller teatro = taller(PREFIJO + "Taller de teatro", 10);
        inscripciones.save(new Inscripcion(ceramica, "Ana Pérez", "30111222"));
        inscripciones.save(new Inscripcion(ceramica, "Beto Gómez", "30222333"));
        inscripciones.save(new Inscripcion(teatro, "Carla Díaz", "30333444"));

        Inscripcion cancelada = new Inscripcion(ceramica, "Diego López", "30444555");
        cancelada.cancelar();
        inscripciones.save(cancelada);

        abrirLaConsulta();
        seleccionarTaller(ceramica.getNombre());
        confirmarLaConsulta();

        assertThat(pagina.getByRole(AriaRole.HEADING,
                new Page.GetByRoleOptions().setName("Inscriptos de " + ceramica.getNombre()))).isVisible();
        assertThat(pagina.getByText("Ana Pérez")).isVisible();
        assertThat(pagina.getByText("30111222")).isVisible();
        assertThat(pagina.getByText("Beto Gómez")).isVisible();
        assertThat(pagina.getByText("30222333")).isVisible();
        assertThat(pagina.getByText("Carla Díaz")).isHidden();
        assertThat(pagina.getByText("Diego López")).isHidden();
    }

    @Test
    @UseCase(id = "UC-004", scenario = "A1: Taller sin inscriptos vigentes", businessRules = { "BR-001" })
    void tallerSinInscriptosVigentesMuestraElMensaje() {
        Taller taller = taller(PREFIJO + "Taller de cerámica", 20);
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
    }

    @Test
    @UseCase(id = "UC-004", scenario = "A2: El bedel abandona la consulta")
    void abandonarLaConsultaDescartaLaOperacion() {
        Taller taller = taller(PREFIJO + "Taller de cerámica", 20);
        inscripciones.save(new Inscripcion(taller, "Ana Pérez", "30111222"));

        abrirLaConsulta();

        pagina.getByRole(AriaRole.LINK, new Page.GetByRoleOptions().setName("Inicio")).click();
        assertThat(pagina.getByRole(AriaRole.HEADING,
                new Page.GetByRoleOptions().setName("Inscripción a talleres"))).isVisible();

        assertEquals(1, talleres.count());
        assertEquals(1, inscripciones.count());
    }

    private Taller taller(String nombre, int cupo) {
        LocalDate hoy = LocalDate.now();
        return talleres.save(new Taller(nombre, hoy, hoy.plusDays(7), hoy.plusDays(10), cupo));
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
