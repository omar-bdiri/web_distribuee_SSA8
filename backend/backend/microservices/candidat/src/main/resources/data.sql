-- Demo data. Each instance has its own in-memory H2 database, so all of them start with the same rows.
INSERT INTO address (street, house_number, zip_code) VALUES ('Avenue Habib Bourguiba', '12', '1001');
INSERT INTO candidate (firstname, lastname, email, address_id) VALUES ('Leila', 'Demo', 'leila.demo@example.com', 1);
INSERT INTO candidate (firstname, lastname, email) VALUES ('Karim', 'Demo', 'karim.demo@example.com');
-- Same email as the candidate account of the web site (Keycloak)
INSERT INTO candidate (firstname, lastname, email) VALUES ('Casey', 'Candidate', 'candidate@jobboard.local');
