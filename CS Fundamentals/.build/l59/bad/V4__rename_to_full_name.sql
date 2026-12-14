-- The "quick" way: rename in place, deployed together with v3.
ALTER TABLE members RENAME COLUMN name TO full_name;
