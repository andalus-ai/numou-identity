package tech.kayys.numou.identity.domain.subject;

import static org.junit.jupiter.api.Assertions.*;

import java.time.Instant;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import tech.kayys.numou.identity.domain.valueobject.DisplayName;

class PersonOrganizationAggregateTest {
    private static final Instant NOW = Instant.parse("2026-01-01T00:00:00Z");

    @Test
    void personRegistersWithImmutablePersonReferenceAndEvent() {
        SubjectId id = SubjectId.create();
        Person person = Person.register(id, DisplayName.of("Jane Doe"), NOW);

        assertEquals(id, person.id());
        assertEquals(SubjectType.PERSON, person.subjectType());
        assertEquals(SubjectReference.person(id), person.reference());
        assertTrue(person.isActive());
        assertEquals("identity.person.registered", person.pullDomainEvents().get(0).eventType());
    }

    @Test
    void personRenameIsIdempotentAndEmitsOnlyForActualChange() {
        Person person = Person.register(SubjectId.create(), DisplayName.of("Jane Doe"), NOW);
        person.pullDomainEvents();

        person.changeLegalName(DisplayName.of("Jane Doe"), NOW);
        assertTrue(person.pullDomainEvents().isEmpty());

        person.changeLegalName(DisplayName.of("Jane Smith"), NOW);
        assertEquals("Jane Smith", person.legalName().value());
        assertEquals("identity.person.name-changed", person.pullDomainEvents().get(0).eventType());
    }

    @Test
    void deactivatedPersonCannotBeChanged() {
        Person person = Person.register(SubjectId.create(), DisplayName.of("Jane Doe"), NOW);
        person.deactivate("requested", NOW);

        assertEquals(SubjectStatus.DEACTIVATED, person.status());
        assertEquals("identity.person.deactivated", person.pullDomainEvents().get(1).eventType());
        assertThrows(IllegalStateException.class,
                () -> person.changeLegalName(DisplayName.of("Jane Smith"), NOW));
        assertThrows(IllegalStateException.class, () -> person.deactivate("again", NOW));
    }

    @Test
    void personReconstitutionDoesNotEmitRegistrationEvent() {
        Person person = Person.reconstitute(SubjectId.create(),
                DisplayName.of("Jane Doe"), SubjectStatus.ACTIVE);
        assertTrue(person.pullDomainEvents().isEmpty());
    }

    @Test
    void organizationRegistersWithJurisdictionAndReference() {
        SubjectId id = SubjectId.create();
        var registration = new OrganizationRegistrationIdentifier("id", "AHU", "123456");
        Organization organization = Organization.register(id, DisplayName.of("PT Example"),
                "id", Optional.of(registration), NOW);

        assertEquals(id, organization.id());
        assertEquals(SubjectType.ORGANIZATION, organization.subjectType());
        assertEquals(SubjectReference.organization(id), organization.reference());
        assertEquals("ID", organization.jurisdictionCountryCode());
        assertEquals("123456", organization.registrationIdentifier().orElseThrow().value());
        assertEquals("identity.organization.registered",
                organization.pullDomainEvents().get(0).eventType());
    }

    @Test
    void organizationRegistrationMustMatchItsJurisdiction() {
        var registration = new OrganizationRegistrationIdentifier("SG", "ACRA", "A123");
        assertThrows(IllegalArgumentException.class, () ->
                Organization.register(SubjectId.create(), DisplayName.of("Example Ltd"),
                        "ID", Optional.of(registration), NOW));
    }

    @Test
    void registrationIdentifierValidatesShapeButLeavesCountryRulesToAdapters() {
        assertThrows(IllegalArgumentException.class,
                () -> new OrganizationRegistrationIdentifier("Indonesia", "AHU", "123"));
        assertThrows(IllegalArgumentException.class,
                () -> new OrganizationRegistrationIdentifier("ID", " ", "123"));
        assertThrows(IllegalArgumentException.class,
                () -> new OrganizationRegistrationIdentifier("ID", "AHU", " "));
        assertEquals("ID", new OrganizationRegistrationIdentifier("id", " AHU ", " 123 ")
                .jurisdictionCountryCode());
    }

    @Test
    void organizationRenameAndDeactivationFollowLifecycleRules() {
        Organization organization = Organization.register(SubjectId.create(),
                DisplayName.of("PT Example"), "ID", Optional.empty(), NOW);
        organization.pullDomainEvents();

        organization.changeLegalName(DisplayName.of("PT Example Group"), NOW);
        assertEquals("identity.organization.name-changed",
                organization.pullDomainEvents().get(0).eventType());

        organization.deactivate("dissolved", NOW);
        assertEquals(SubjectStatus.DEACTIVATED, organization.status());
        assertEquals("identity.organization.deactivated",
                organization.pullDomainEvents().get(0).eventType());
        assertThrows(IllegalStateException.class,
                () -> organization.changeLegalName(DisplayName.of("New Name"), NOW));
    }

    @Test
    void organizationReconstitutionDoesNotEmitEvents() {
        Organization organization = Organization.reconstitute(SubjectId.create(),
                DisplayName.of("PT Example"), "ID", Optional.empty(), SubjectStatus.ACTIVE);
        assertTrue(organization.pullDomainEvents().isEmpty());
    }
}
