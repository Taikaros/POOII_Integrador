package edu.unam.talleres;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import java.nio.charset.StandardCharsets;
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

    @Autowired
    private MockMvc mvc;

    @Autowired
    private TallerRepository talleres;

    @Autowired
    private InscripcionRepository inscripciones;

    @Test
    @UseCase(id = "UC-004")
    void muestraLosTalleresParaElegir() throws Exception {
        Taller ceramica = taller("Taller de cerámica", 20);
        Taller teatro = taller("Taller de teatro", 10);

        MvcResult resultado = mvc.perform(get("/talleres"))
                .andExpect(status().isOk())
                .andExpect(view().name("consultar/inscriptos"))
                .andReturn();

        ConsultaFormulario formulario = formulario(resultado);
        assertThat(formulario.talleres()).containsExactly(
                new TallerOpcion(ceramica.getId(), "Taller de cerámica"),
                new TallerOpcion(teatro.getId(), "Taller de teatro"));
        assertThat(formulario.tallerId()).isEmpty();
        assertThat(formulario.consultado()).isFalse();
        assertThat(formulario.inscriptos()).isEmpty();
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

        ConsultaFormulario formulario = formulario(resultado);
        assertThat(formulario.inscriptos())
                .containsExactly(new InscriptoOpcion("Ana Pérez", "30111222"));

        String html = html(resultado);
        assertThat(html).doesNotContain("Beto Gómez", "30222333");
    }

    @Test
    @UseCase(id = "UC-004", scenario = "A1: Taller sin inscriptos vigentes", businessRules = { "BR-001" })
    void unTallerSinInscriptosVigentesLoInforma() throws Exception {
        Taller taller = taller("Taller de cerámica", 20);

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
    @UseCase(id = "UC-004", scenario = "A2: El bedel abandona la consulta")
    void abandonarLaConsultaDescartaLaConsulta() throws Exception {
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

        // UC-004 postcondición de fallo: no se crea, modifica ni elimina ningún dato.
        assertThat(talleres.count()).isEqualTo(1);
        assertThat(inscripciones.count()).isEqualTo(1);
    }

    private Taller taller(String nombre, int cupo) {
        LocalDate hoy = LocalDate.now();
        return talleres.save(new Taller(nombre, hoy, hoy.plusDays(7), hoy.plusDays(10), cupo));
    }

    private static ConsultaFormulario formulario(MvcResult resultado) {
        return (ConsultaFormulario) resultado.getModelAndView().getModel().get("formulario");
    }

    private static String html(MvcResult resultado) throws Exception {
        return resultado.getResponse().getContentAsString(StandardCharsets.UTF_8);
    }
}
