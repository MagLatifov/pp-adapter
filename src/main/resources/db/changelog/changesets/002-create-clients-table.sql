CREATE TABLE IF NOT EXISTS clients (
     id BIGINT PRIMARY KEY DEFAULT nextval('client_seq'),
     full_name VARCHAR(255),
     phone VARCHAR(255),
     birthday DATE,
     message_send BOOLEAN DEFAULT FALSE
);