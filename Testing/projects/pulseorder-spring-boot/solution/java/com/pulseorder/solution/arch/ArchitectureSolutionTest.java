package com.pulseorder.solution.arch;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import org.junit.jupiter.api.Test;

class ArchitectureSolutionTest {
    static final JavaClasses APP = new ClassFileImporter()
            .withImportOption(new ImportOption.DoNotIncludeTests()).importPackages("com.pulseorder");

    @Test
    void theDomainKnowsNothingAboutSpringOrTheDatabase() {
        noClasses().that().resideInAPackage("..domain..")
                .should().dependOnClassesThat().resideInAnyPackage("org.springframework..", "jakarta..", "org.hibernate..")
                .check(APP);
    }

    @Test
    void ordersAndPaymentsDoNotDependOnTheWebLayer() {
        noClasses().that().resideInAnyPackage("..orders..", "..payment..")
                .should().dependOnClassesThat().resideInAPackage("com.pulseorder.web..")
                .check(APP);
    }
}
