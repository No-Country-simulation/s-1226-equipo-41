ALTER TABLE participants
    ADD COLUMN joined_at        timestamptz,
    ADD COLUMN left_at          timestamptz,
    -- Set while the participant is in RECONNECTING
    ADD COLUMN disconnected_at  timestamptz,
    -- LiveKit session (sid) of the last connection
    ADD COLUMN media_session_id varchar(64);

CREATE INDEX ix_participants_disconnected_at ON participants (disconnected_at) WHERE status = 'RECONNECTING';
