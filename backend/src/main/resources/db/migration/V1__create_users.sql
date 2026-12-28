CREATE TABLE users (
    id            uuid PRIMARY KEY,
    name          varchar(80)  NOT NULL,
    -- Always stored in lowercase, so the unique constraint is case-insensitive in practice
    email         varchar(254) NOT NULL CONSTRAINT uk_users_email UNIQUE,
    password_hash varchar(100) NOT NULL,
    created_at    timestamptz  NOT NULL
);
