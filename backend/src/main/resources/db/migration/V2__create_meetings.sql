CREATE TABLE meetings (
    id           uuid PRIMARY KEY,
    code         varchar(6)   NOT NULL CONSTRAINT uk_meetings_code UNIQUE,
    host_id      uuid         NOT NULL CONSTRAINT fk_meetings_host REFERENCES users (id),
    title        varchar(120) NOT NULL,
    status       varchar(20)  NOT NULL
        CONSTRAINT ck_meetings_status CHECK (status IN ('SCHEDULED', 'WAITING', 'LIVE', 'ENDED', 'CANCELLED')),
    -- Null when the host chose to start right away
    scheduled_at timestamptz,
    started_at   timestamptz,
    ended_at     timestamptz,
    created_at   timestamptz  NOT NULL,
    version      bigint       NOT NULL
);

CREATE INDEX ix_meetings_host_id ON meetings (host_id);
