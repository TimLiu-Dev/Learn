-- 002_add_transfer_memo: an optional note on each transfer ("rent", "pizza").
ALTER TABLE transfers ADD COLUMN memo TEXT CHECK (memo IS NULL OR length(memo) <= 140);
