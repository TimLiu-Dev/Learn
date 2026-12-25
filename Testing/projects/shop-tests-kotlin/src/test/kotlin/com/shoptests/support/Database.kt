package com.shoptests.support

import java.sql.Connection
import java.sql.DriverManager

/** The database of the running dev server. */
private val dbUrl = System.getenv("DB_URL") ?: "jdbc:postgresql://localhost:56418/postgres"

/**
 * Runs one query. Each row is a map from column name to value.
 * Every ? in the SQL is filled with one of the arguments. Never build SQL by gluing texts together:
 * it breaks on a quote sign, and in a real app it lets attackers in (SQL injection).
 */
fun query(sql: String, vararg args: Any): List<Map<String, Any?>> =
    DriverManager.getConnection(dbUrl, "postgres", "").use { it.rows(sql, *args) }

fun Connection.rows(sql: String, vararg args: Any): List<Map<String, Any?>> =
    prepareStatement(sql).use { statement ->
        args.forEachIndexed { i, arg -> statement.setObject(i + 1, arg) }
        val result = statement.executeQuery()
        val columns = (1..result.metaData.columnCount).map { result.metaData.getColumnLabel(it) }
        buildList { while (result.next()) add(columns.associateWith { result.getObject(it) }) }
    }
