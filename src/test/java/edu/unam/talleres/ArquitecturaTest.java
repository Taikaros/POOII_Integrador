package edu.unam.talleres;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

import static com.tngtech.archunit.library.Architectures.layeredArchitecture;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;

@AnalyzeClasses(packages = "edu.unam.talleres", importOptions = ImportOption.DoNotIncludeTests.class)
class ArquitecturaTest {

    @ArchTest
    static final ArchRule sinCiclosEntrePaquetes = slices()
            .matching("edu.unam.talleres.(*)..")
            .should().beFreeOfCycles();

    @ArchTest
    static final ArchRule dependenciasEntreCapas = layeredArchitecture()
            .consideringOnlyDependenciesInLayers()
            .layer("Controller").definedBy("edu.unam.talleres.controller..")
            .layer("Service").definedBy("edu.unam.talleres.service..")
            .layer("Repository").definedBy("edu.unam.talleres.repository..")
            .layer("Model").definedBy("edu.unam.talleres.model..")
            .layer("Dto").definedBy("edu.unam.talleres.dto..")
            .whereLayer("Controller").mayOnlyAccessLayers("Service", "Dto", "Model")
            .whereLayer("Service").mayOnlyAccessLayers("Repository", "Model", "Dto")
            .whereLayer("Repository").mayOnlyAccessLayers("Model")
            .whereLayer("Model").mayOnlyAccessLayers("Model")
            .whereLayer("Dto").mayOnlyAccessLayers("Dto");
}
