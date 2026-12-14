-- Every email must look like one: a CHECK constraint, so rebuild the table (steps 4-8).
CREATE TABLE new_members (
  id     INTEGER PRIMARY KEY,
  name   TEXT NOT NULL,
  email  TEXT NOT NULL UNIQUE CHECK (email LIKE '%_@_%'),
  joined TEXT
);
INSERT INTO new_members (id, name, email, joined)
  SELECT id, name, email, joined FROM members;
DROP TABLE members;
ALTER TABLE new_members RENAME TO members;
