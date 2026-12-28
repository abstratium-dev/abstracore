package dev.abstratium.core.non_multitenant.service;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import dev.abstratium.core.non_multitenant.entity.Contact;
import dev.abstratium.core.service.StageService;
import io.quarkus.mailer.Mail;
import io.quarkus.mailer.Mailer;
import io.quarkus.mailer.MockMailbox;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;

@QuarkusTest
class ContactServiceTest {

    @Inject
    ContactService contactService;

    @Inject
    MockMailbox mailbox;

    @Inject
    StageService stageService;

    @BeforeEach
    void setUp() {
        mailbox.clear();
    }

    private static Contact newContact(String name, String email) {
        Contact contact = new Contact();
        contact.setName(name);
        contact.setCountry("Switzerland");
        contact.setEmail(email);
        contact.setQuery("Hello, I have a question about your service.");
        return contact;
    }

    @Test
    void submit_persistsContactWithGeneratedIdAndTimestamp() {
        Contact saved = contactService.submit(newContact("Jane Doe", "jane@example.com"));

        assertNotNull(saved.getId());
        assertEquals(36, saved.getId().length());
        assertNotNull(saved.getCreatedAt());

        Contact found = contactService.findById(saved.getId());
        assertNotNull(found);
        assertEquals("Jane Doe", found.getName());
        assertEquals("Switzerland", found.getCountry());
        assertEquals("jane@example.com", found.getEmail());
        assertEquals("Hello, I have a question about your service.", found.getQuery());
    }

    @Test
    void submit_sendsNotificationMailToOperator() {
        Contact contact = newContact("John Roe", "john@example.com");
        contact.setContext("pricing");
        contact.setIpAddress("203.0.113.77");

        Contact saved = contactService.submit(contact);

        List<Mail> sent = mailbox.getMailsSentTo("test@example.com");
        assertEquals(1, sent.size());

        Mail mail = sent.get(0);
        assertEquals("[" + stageService.getStage() + "] ABSTRATIUM Contact Form: John Roe",
                mail.getSubject());
        assertTrue(mail.getText().contains(saved.getId()));
        assertTrue(mail.getText().contains("john@example.com"));
        assertTrue(mail.getText().contains("Switzerland"));
        assertTrue(mail.getText().contains("203.0.113.77"));
        assertTrue(mail.getText().contains("pricing"));
        assertTrue(mail.getText().contains("I have a question about your service."));
    }

    @Test
    void submit_withoutContextAndIp_persistsNullValues() {
        Contact contact = newContact("No Context", "nocontext@example.com");

        Contact saved = contactService.submit(contact);

        Contact found = contactService.findById(saved.getId());
        assertNotNull(found);
        assertNull(found.getContext());
        assertNull(found.getIpAddress());
    }

    @Test
    void sendNotificationEmail_whenMailerThrows_swallowsTheException() {
        ContactService service = new ContactService();
        service.contactMailTo = Optional.of("ops@example.com");
        service.smtpUsername = Optional.empty();
        service.mailer = Mockito.mock(Mailer.class);
        service.stageService = new StageService();
        service.brandName = "TEST";
        Mockito.doThrow(new RuntimeException("smtp unreachable"))
                .when(service.mailer).send(any(Mail.class));

        Contact contact = newContact("Mail Fail", "mailfail@example.com");
        contact.prePersist();

        // must not propagate: mail delivery is best effort
        service.sendNotificationEmail(contact);

        Mockito.verify(service.mailer).send(any(Mail.class));
    }

    @Test
    void findById_unknownId_returnsNull() {
        assertNull(contactService.findById("does-not-exist"));
    }

    @Test
    void prePersist_preservesPresetIdAndTimestamp() {
        java.time.LocalDateTime timestamp = java.time.LocalDateTime.of(2020, 1, 1, 0, 0);
        Contact contact = newContact("Preset", "preset@example.com");
        contact.setId("preset-id");
        contact.setCreatedAt(timestamp);

        contact.prePersist();

        assertEquals("preset-id", contact.getId());
        assertEquals(timestamp, contact.getCreatedAt());
    }

    @Test
    void notificationRecipient_prefersDedicatedProperty() {
        ContactService service = new ContactService();
        service.contactMailTo = Optional.of("ops@example.com");
        service.smtpUsername = Optional.of("smtp@example.com");

        assertEquals("ops@example.com", service.notificationRecipient());
    }

    @Test
    void notificationRecipient_fallsBackToSmtpUsername() {
        ContactService service = new ContactService();
        service.contactMailTo = Optional.of("  ");
        service.smtpUsername = Optional.of("smtp@example.com");

        assertEquals("smtp@example.com", service.notificationRecipient());
    }

    @Test
    void notificationRecipient_returnsNullWhenUnconfigured() {
        ContactService service = new ContactService();
        service.contactMailTo = Optional.empty();
        service.smtpUsername = Optional.empty();
        assertNull(service.notificationRecipient());

        service.smtpUsername = Optional.of("  ");
        assertNull(service.notificationRecipient());
    }

    @Test
    void sendNotificationEmail_withoutRecipient_skipsMail() {
        ContactService service = new ContactService();
        service.contactMailTo = Optional.empty();
        service.smtpUsername = Optional.empty();
        service.mailer = Mockito.mock(Mailer.class);
        service.stageService = new StageService();

        Contact contact = newContact("No Recipient", "norecip@example.com");
        contact.prePersist();

        service.sendNotificationEmail(contact);

        Mockito.verify(service.mailer, Mockito.never()).send(any(Mail.class));
    }
}
