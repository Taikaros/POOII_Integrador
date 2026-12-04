package edu.unam.talleres.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.lang.reflect.Field;
import java.time.LocalDate;

import edu.unam.talleres.UseCase;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class InscripcionTest {

    @Test
    @UseCase(id = "UC-002", scenario = "A1: Datos faltantes o inválidos", businessRules = { "BR-001" })
    void rechazaTallerNulo() {
        assertThatThrownBy(() -> new Inscripcion(null, "Ana Pérez", "30111222"))
                .isInstanceOf(InscripcionException.class)
                .hasMessage("El taller es obligatorio.");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = { "   ", "\t" })
    @UseCase(id = "UC-002", scenario = "A1: Datos faltantes o inválidos", businessRules = { "BR-001" })
    void rechazaNombreNuloOVacio(String nombre) {
        assertThatThrownBy(() -> new Inscripcion(taller(), nombre, "30111222"))
                .isInstanceOf(InscripcionException.class)
                .hasMessage("El nombre es obligatorio.");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = { "   ", "\t" })
    @UseCase(id = "UC-002", scenario = "A1: Datos faltantes o inválidos", businessRules = { "BR-001" })
    void rechazaDocumentoNuloOVacio(String documento) {
        assertThatThrownBy(() -> new Inscripcion(taller(), "Ana Pérez", documento))
                .isInstanceOf(InscripcionException.class)
                .hasMessage("El documento es obligatorio.");
    }

    @Test
    @UseCase(id = "UC-002", businessRules = { "BR-001" })
    void guardaNombreYDocumentoSinEspacios() {
        Inscripcion inscripcion = new Inscripcion(taller(), "  Ana Pérez  ", "  30111222  ");

        assertThat(inscripcion.getNombre()).isEqualTo("Ana Pérez");
        assertThat(inscripcion.getDocumento()).isEqualTo("30111222");
    }

    @Test
    @UseCase(id = "UC-002", businessRules = { "BR-004" })
    void naceVigente() {
        Inscripcion inscripcion = new Inscripcion(taller(), "Ana Pérez", "30111222");

        assertThat(estado(inscripcion)).isEqualTo(Inscripcion.VIGENTE);
    }

    @Test
    @UseCase(id = "UC-003", businessRules = { "BR-001", "BR-002" })
    void cancelarUnaInscripcionVigenteLaConservaComoConstancia() {
        Taller taller = taller();
        Inscripcion inscripcion = new Inscripcion(taller, "Ana Pérez", "30111222");
        assertThat(estado(inscripcion)).isEqualTo(Inscripcion.VIGENTE);

        inscripcion.cancelar();

        assertThat(estado(inscripcion)).isEqualTo(Inscripcion.CANCELADA);
        assertThat(inscripcion.getTaller()).isSameAs(taller);
        assertThat(inscripcion.getNombre()).isEqualTo("Ana Pérez");
        assertThat(inscripcion.getDocumento()).isEqualTo("30111222");
    }

    @Test
    @UseCase(id = "UC-003", scenario = "A1: La inscripción ya no está vigente", businessRules = { "BR-001" })
    void rechazaCancelarUnaInscripcionYaCancelada() {
        Inscripcion inscripcion = new Inscripcion(taller(), "Ana Pérez", "30111222");
        inscripcion.cancelar();

        assertThatThrownBy(inscripcion::cancelar)
                .isInstanceOf(InscripcionException.class)
                .hasMessage("La inscripción ya no está vigente.");
        assertThat(estado(inscripcion)).isEqualTo(Inscripcion.CANCELADA);
    }

    private static Taller taller() {
        LocalDate hoy = LocalDate.of(2026, 12, 3);
        return new Taller("Taller de cerámica", hoy, hoy.plusDays(7), hoy.plusDays(10), 10);
    }

    private static Object estado(Inscripcion inscripcion) {
        try {
            Field campo = Inscripcion.class.getDeclaredField("estado");
            campo.setAccessible(true);
            return campo.get(inscripcion);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError("No se pudo leer el estado de la inscripción.", e);
        }
    }
}
