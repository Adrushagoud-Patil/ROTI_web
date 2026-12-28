-- ADVANCE = paid before the rotis are given; BALANCE = paid later towards the remaining amount.
-- Both count towards total paid. Existing payments become BALANCE.
ALTER TABLE payments
    ADD COLUMN kind VARCHAR(10) NOT NULL DEFAULT 'BALANCE' CHECK (kind IN ('ADVANCE', 'BALANCE'));
