-- Contact form submissions (public, anonymous).
-- Global table: not bound to an organisation (non-multitenant).
CREATE TABLE T_contact (
    id VARCHAR(36) PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    country VARCHAR(100) NOT NULL,
    email VARCHAR(255) NOT NULL,
    query TEXT NOT NULL,
    context VARCHAR(100),
    ip_address VARCHAR(45),
    created_at TIMESTAMP NOT NULL
);

CREATE INDEX I_contact_email ON T_contact (email);
CREATE INDEX I_contact_created_at ON T_contact (created_at);
