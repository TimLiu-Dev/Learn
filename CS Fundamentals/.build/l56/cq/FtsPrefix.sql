CREATE TABLE notes (id INTEGER PRIMARY KEY, body TEXT);
INSERT INTO notes (body) VALUES ('Dragons of autumn'), ('a snapdragon seed'), ('the dragon''s hoard'), ('drag racing');
CREATE VIRTUAL TABLE notes_fts USING fts5(body, content='notes', content_rowid='id');
INSERT INTO notes_fts(notes_fts) VALUES ('rebuild');
SELECT (SELECT count(*) FROM notes WHERE body LIKE '%dragon%'),
       (SELECT count(*) FROM notes_fts WHERE notes_fts MATCH 'dragon'),
       (SELECT count(*) FROM notes_fts WHERE notes_fts MATCH 'drag*');
