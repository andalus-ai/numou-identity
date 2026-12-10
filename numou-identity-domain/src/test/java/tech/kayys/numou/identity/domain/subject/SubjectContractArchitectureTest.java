package tech.kayys.numou.identity.domain.subject;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import org.junit.jupiter.api.Test;

class SubjectContractArchitectureTest {
    @Test
    void subjectDomainMustNotDependOnFrameworkPersistenceSecurityOrTenancy() {
        JavaClasses classes = new ClassFileImporter()
                .importPackages("tech.kayys.numou.identity.domain.subject");

        noClasses().should().dependOnClassesThat().resideInAnyPackage(
                "io.quarkus..",
                "jakarta.persistence..",
                "org.hibernate..",
                "tech.kayys.numou.security..",
                "tech.kayys.numou.tenancy.."
        ).check(classes);
    }
}
