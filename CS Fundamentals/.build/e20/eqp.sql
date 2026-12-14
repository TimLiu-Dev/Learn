CREATE TABLE authors (id INTEGER PRIMARY KEY, name TEXT);
CREATE TABLE books (id INTEGER PRIMARY KEY, title TEXT, author_id INTEGER, year INTEGER);
CREATE TABLE reviews (book_title TEXT, stars INTEGER);        -- no index at all
INSERT INTO authors VALUES (1,'Le Guin'),(2,'Herbert'),(3,'Jemisin');
INSERT INTO books VALUES (10,'Dune',2,1965),(11,'The Dispossessed',1,1974),
                         (12,'The Fifth Season',3,2015),(13,'Lavinia',1,2008);
INSERT INTO reviews VALUES ('Dune',5),('Lavinia',4),('Dune',3);

.print '1. one table, a filter'
EXPLAIN QUERY PLAN
SELECT b.title, b.year FROM books b WHERE b.year >= 2000;

.print '2. the join from Volcano'
EXPLAIN QUERY PLAN
SELECT b.title, a.name FROM books b JOIN authors a ON b.author_id = a.id WHERE a.name = 'Le Guin';

.print '3. a join on columns with no index'
EXPLAIN QUERY PLAN
SELECT b.title, r.stars FROM books b JOIN reviews r ON r.book_title = b.title;
