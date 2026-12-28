CREATE TABLE participants (
    id           uuid PRIMARY KEY,
    meeting_id   uuid        NOT NULL CONSTRAINT fk_participants_meeting REFERENCES meetings (id),
    -- Null for guests
    user_id      uuid CONSTRAINT fk_participants_user REFERENCES users (id),
    name         varchar(80) NOT NULL,
    role         varchar(20) NOT NULL
        CONSTRAINT ck_participants_role CHECK (role IN ('HOST', 'PARTICIPANT')),
    status       varchar(20) NOT NULL
        CONSTRAINT ck_participants_status
            CHECK (status IN ('REQUESTED', 'APPROVED', 'REJECTED', 'CONNECTED', 'RECONNECTING', 'LEFT')),
    requested_at timestamptz NOT NULL,
    version      bigint      NOT NULL
);

CREATE INDEX ix_participants_meeting_id ON participants (meeting_id);

-- An account takes part in a meeting once at a time; after leaving or being rejected it can ask again
CREATE UNIQUE INDEX uk_participants_active_user ON participants (meeting_id, user_id)
    WHERE user_id IS NOT NULL AND status NOT IN ('REJECTED', 'LEFT');
