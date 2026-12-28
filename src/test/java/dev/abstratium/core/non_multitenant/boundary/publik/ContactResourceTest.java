package dev.abstratium.core.non_multitenant.boundary.publik;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import dev.abstratium.core.filter.RateLimitState;
import dev.abstratium.core.non_multitenant.entity.Contact;
import dev.abstratium.core.non_multitenant.service.ContactService;
import io.quarkus.mailer.MockMailbox;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import jakarta.inject.Inject;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.notNullValue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * Tests for the public contact form endpoint. Rate limiting is disabled in
 * the default test profile; its behaviour is covered by
 * {@link dev.abstratium.core.filter.RateLimitInterceptorTest}.
 */
@QuarkusTest
class ContactResourceTest {

    @Inject
    MockMailbox mailbox;

    @Inject
    ContactService contactService;

    @Inject
    RateLimitState rateLimitState;

    @BeforeEach
    void setUp() {
        mailbox.clear();
        rateLimitState.clear();
    }

    private static String validBody() {
        return """
            {
              "name": "Jane Doe",
              "country": "Switzerland",
              "email": "jane@example.com",
              "query": "Hello, I have a question."
            }
            """;
    }

    @Test
    void submit_validRequest_returns201WithIdAndPersists() {
        String id = given()
            .contentType(ContentType.JSON)
            .body(validBody())
            .when()
            .post("/public/contact")
            .then()
            .statusCode(201)
            .body("id", notNullValue())
            .extract()
            .path("id");

        Contact persisted = contactService.findById(id);
        assertNotNull(persisted);
        assertEquals("Jane Doe", persisted.getName());
        assertEquals("Switzerland", persisted.getCountry());
        assertEquals("jane@example.com", persisted.getEmail());
        assertEquals("Hello, I have a question.", persisted.getQuery());
        assertNull(persisted.getContext());
        assertNotNull(persisted.getCreatedAt());
    }

    @Test
    void submit_validRequest_sendsNotificationMail() {
        given()
            .contentType(ContentType.JSON)
            .body(validBody())
            .when()
            .post("/public/contact")
            .then()
            .statusCode(201);

        assertEquals(1, mailbox.getMailsSentTo("test@example.com").size());
    }

    @Test
    void submit_withContext_propagatesContext() {
        String id = given()
            .contentType(ContentType.JSON)
            .body("""
                {
                  "name": "Jane Doe",
                  "country": "Switzerland",
                  "email": "jane@example.com",
                  "query": "How much does it cost?",
                  "context": "pricing"
                }
                """)
            .when()
            .post("/public/contact")
            .then()
            .statusCode(201)
            .extract()
            .path("id");

        assertEquals("pricing", contactService.findById(id).getContext());
    }

    @Test
    void submit_withForwardedHeader_storesClientIp() {
        String id = given()
            .contentType(ContentType.JSON)
            .header("X-Forwarded-For", "203.0.113.77, 10.0.0.1")
            .body(validBody())
            .when()
            .post("/public/contact")
            .then()
            .statusCode(201)
            .extract()
            .path("id");

        assertEquals("203.0.113.77", contactService.findById(id).getIpAddress());
    }

    @Test
    void submit_isAccessibleWithoutAuthentication() {
        // no @TestSecurity: the endpoint must be reachable anonymously
        given()
            .contentType(ContentType.JSON)
            .body(validBody())
            .when()
            .post("/public/contact")
            .then()
            .statusCode(201);
    }

    @Test
    void submit_missingName_returns400() {
        given()
            .contentType(ContentType.JSON)
            .body("""
                {
                  "country": "Switzerland",
                  "email": "jane@example.com",
                  "query": "Hello"
                }
                """)
            .when()
            .post("/public/contact")
            .then()
            .statusCode(400);
    }

    @Test
    void submit_blankName_returns400() {
        given()
            .contentType(ContentType.JSON)
            .body("""
                {
                  "name": "   ",
                  "country": "Switzerland",
                  "email": "jane@example.com",
                  "query": "Hello"
                }
                """)
            .when()
            .post("/public/contact")
            .then()
            .statusCode(400);
    }

    @Test
    void submit_invalidEmail_returns400() {
        given()
            .contentType(ContentType.JSON)
            .body("""
                {
                  "name": "Jane Doe",
                  "country": "Switzerland",
                  "email": "not-an-email",
                  "query": "Hello"
                }
                """)
            .when()
            .post("/public/contact")
            .then()
            .statusCode(400);
    }

    @Test
    void submit_missingCountry_returns400() {
        given()
            .contentType(ContentType.JSON)
            .body("""
                {
                  "name": "Jane Doe",
                  "email": "jane@example.com",
                  "query": "Hello"
                }
                """)
            .when()
            .post("/public/contact")
            .then()
            .statusCode(400);
    }

    @Test
    void submit_blankQuery_returns400() {
        given()
            .contentType(ContentType.JSON)
            .body("""
                {
                  "name": "Jane Doe",
                  "country": "Switzerland",
                  "email": "jane@example.com",
                  "query": ""
                }
                """)
            .when()
            .post("/public/contact")
            .then()
            .statusCode(400);
    }

    @Test
    void submit_oversizedContext_returns400() {
        given()
            .contentType(ContentType.JSON)
            .body("""
                {
                  "name": "Jane Doe",
                  "country": "Switzerland",
                  "email": "jane@example.com",
                  "query": "Hello",
                  "context": "%s"
                }
                """.formatted("x".repeat(101)))
            .when()
            .post("/public/contact")
            .then()
            .statusCode(400);
    }

    @Test
    void submit_emptyBody_returns400() {
        given()
            .contentType(ContentType.JSON)
            .when()
            .post("/public/contact")
            .then()
            .statusCode(400);
    }
}
