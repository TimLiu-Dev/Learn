DROP TABLE IF EXISTS p4_accounts;
CREATE TABLE p4_accounts (id int PRIMARY KEY, balance bigint NOT NULL);
INSERT INTO p4_accounts SELECT g, 10000 FROM generate_series(1, 10) g;
\o /dev/null
SELECT pg_stat_reset();
\o
