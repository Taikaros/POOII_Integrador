package edu.unam.talleres;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

import static com.tngtech.archunit.library.Architectures.layeredArchitecture;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;

@AnalyzeClasses(
        packages = "edu.unam.talleres",
        importOptions = ImportOption.DoNotIncludeTests.class
)
class ArquitecturaTest {

    @ArchTest
    static final ArchRule sinCiclosEntrePaquetes = slices()
            .matching("edu.unam.talleres.(*)..")
            .should().beFreeOfCycles();

    @ArchTest
    static final ArchRule dependenciasEntreCapas = layeredArchitecture()
            .consideringOnlyDependenciesInLayers()
            .layer("Controlador").definedBy("edu.unam.talleres.controlador..")
            .layer("Servicio").definedBy("edu.unam.talleres.servicio..")
            .layer("Repositorio").definedBy("edu.unam.talleres.repositorio..")
            .layer("Modelo").definedBy("edu.unam.talleres.modelo..")
            .layer("DTO").definedBy("edu.unam.talleres.dto..")
            .whereLayer("Controlador").mayNotBeAccessedByAnyLayer()
            .whereLayer("Servicio").mayOnlyBeAccessedByLayers("Controlador")
            .whereLayer("Repositorio").mayOnlyBeAccessedByLayers("Servicio")
            .whereLayer("Modelo").mayOnlyBeAccessedByLayers("Controlador", "Servicio", "Repositorio")
            .whereLayer("DTO").mayOnlyBeAccessedByLayers("Controlador", "Servicio");
}
