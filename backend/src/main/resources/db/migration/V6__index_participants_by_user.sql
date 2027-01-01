-- The history looks for the meetings an account took part in
CREATE INDEX ix_participants_user_id ON participants (user_id);
