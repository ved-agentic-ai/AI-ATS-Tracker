package com.applicationdesk.architecture;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.Architectures.layeredArchitecture;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Executable architecture: the hexagonal rules in JAVA_ARCHITECTURE.md are checked on every build, so they cannot
 * erode silently (Dependency Inversion and Single Responsibility enforced, not just documented).
 */
class ArchitectureTest {

    private static final JavaClasses CLASSES = new ClassFileImporter()
            .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS).importPackages("com.applicationdesk");

    @Test
    @DisplayName("layers only depend inwards: adapters → application → domain")
    void layers() {
        layeredArchitecture().consideringOnlyDependenciesInLayers()
                .layer("Domain").definedBy("com.applicationdesk.domain..")
                .layer("Application").definedBy("com.applicationdesk.application..")
                .layer("Adapters").definedBy("com.applicationdesk.adapter..")
                .layer("Config").definedBy("com.applicationdesk.config..")
                .whereLayer("Adapters").mayOnlyBeAccessedByLayers("Config")
                .whereLayer("Application").mayOnlyBeAccessedByLayers("Adapters", "Config")
                .whereLayer("Domain").mayOnlyBeAccessedByLayers("Application", "Adapters", "Config")
                .check(CLASSES);
    }

    @Test
    @DisplayName("the domain is framework-free (no Spring, JPA, Jackson, servlet)")
    void domainIsPure() {
        noClasses().that().resideInAPackage("com.applicationdesk.domain..")
                .should().dependOnClassesThat().resideInAnyPackage("org.springframework..", "jakarta..", "com.fasterxml..", "io.micrometer..")
                .check(CLASSES);
    }

    @Test
    @DisplayName("use cases do not depend on Spring, JPA or HTTP (only on ports)")
    void applicationIsFrameworkFree() {
        noClasses().that().resideInAPackage("com.applicationdesk.application..")
                .should().dependOnClassesThat().resideInAnyPackage("org.springframework..", "jakarta..", "io.micrometer..")
                .check(CLASSES);
    }

    @Test
    @DisplayName("controllers talk to use-case ports, never to repositories or model adapters")
    void controllersUsePorts() {
        noClasses().that().resideInAPackage("com.applicationdesk.adapter.in..")
                .should().dependOnClassesThat().resideInAnyPackage("com.applicationdesk.adapter.out.persistence..", "com.applicationdesk.application.service..")
                .check(CLASSES);
    }
}
