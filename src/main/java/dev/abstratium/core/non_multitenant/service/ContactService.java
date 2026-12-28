package dev.abstratium.core.non_multitenant.service;

import java.util.Optional;

import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.logging.Logger;

import dev.abstratium.core.non_multitenant.entity.Contact;
import dev.abstratium.core.service.StageService;
import io.quarkus.mailer.Mail;
import io.quarkus.mailer.Mailer;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.transaction.Transactional;

/**
 * Handles contact form submissions: persists them for audit/GDPR purposes and
 * notifies the site operator by email.
 *
 * <p>Email delivery is best effort: the submission is persisted inside the
 * transaction; a mail failure is logged but does not roll back or fail the
 * request. The notification is sent to the operator only — no confirmation
 * mail is sent to the visitor, so the server cannot be abused as a spam relay.
 */
@ApplicationScoped
public class ContactService {

    private static final Logger log = Logger.getLogger(ContactService.class);

    @Inject
    EntityManager em;

    @Inject
    Mailer mailer;

    @Inject
    StageService stageService;

    @ConfigProperty(name = "contact.mail.to")
    Optional<String> contactMailTo;

    @ConfigProperty(name = "quarkus.mailer.username")
    Optional<String> smtpUsername;

    @ConfigProperty(name = "brand.name", defaultValue = "ABSTRATIUM")
    String brandName;

    @Transactional
    public Contact submit(Contact contact) {
        em.persist(contact);
        sendNotificationEmail(contact);
        return contact;
    }

    public Contact findById(String id) {
        return em.find(Contact.class, id);
    }

    void sendNotificationEmail(Contact contact) {
        try {
            String to = notificationRecipient();
            if (to == null) {
                log.warn("no contact.mail.to or quarkus.mailer.username configured; "
                        + "skipping contact form notification mail");
                return;
            }

            String subject = String.format("[%s] %s Contact Form: %s",
                    stageService.getStage(), brandName, contact.getName());
            String body = buildNotificationBody(contact);

            mailer.send(Mail.withText(to, subject, body));
        } catch (Exception e) {
            log.errorf(e, "failed to send contact form notification mail for submission %s",
                    contact.getId());
        }
    }

    /**
     * The operator address receiving notifications: the dedicated
     * {@code contact.mail.to} property, falling back to the SMTP account.
     */
    String notificationRecipient() {
        return contactMailTo.filter(s -> !s.isBlank())
                .or(() -> smtpUsername.filter(s -> !s.isBlank()))
                .orElse(null);
    }

    private String buildNotificationBody(Contact contact) {
        StringBuilder sb = new StringBuilder();
        sb.append("A new contact form submission was received.\n\n");
        sb.append("ID: ").append(contact.getId()).append('\n');
        sb.append("Received: ").append(contact.getCreatedAt()).append('\n');
        sb.append("IP address: ").append(contact.getIpAddress() != null ? contact.getIpAddress() : "-").append('\n');
        sb.append("Context: ").append(contact.getContext() != null ? contact.getContext() : "-").append('\n');
        sb.append('\n');
        sb.append("Name: ").append(contact.getName()).append('\n');
        sb.append("Country: ").append(contact.getCountry()).append('\n');
        sb.append("Email: ").append(contact.getEmail()).append('\n');
        sb.append('\n');
        sb.append("Message:\n").append(contact.getQuery()).append('\n');
        return sb.toString();
    }
}
