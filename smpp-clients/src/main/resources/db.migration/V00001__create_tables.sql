CREATE TABLE smpp_clients
(
    id         BIGINT AUTO_INCREMENT PRIMARY KEY,
    name       VARCHAR(255)                        NOT NULL UNIQUE,
    smsc_name  VARCHAR(50)                         NOT NULL,
    bind_type  VARCHAR(50)                         NOT NULL,
    data       TEXT                                NOT NULL, -- SMPP client configuration in JSON format
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP NOT NULL,
    updated_at TIMESTAMP,
    created_by BIGINT                              NOT NULL
);