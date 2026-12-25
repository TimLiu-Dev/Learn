package com.shoptests.sql

import com.shoptests.support.rows
import io.zonky.test.db.postgres.embedded.EmbeddedPostgres
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.Assumptions.assumeTrue
import org.junit.jupiter.api.DynamicTest
import org.junit.jupiter.api.DynamicTest.dynamicTest
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.TestFactory
import org.junit.jupiter.api.TestInstance
import java.io.File

/** You do not change this file. Write your queries in sql/1.sql to sql/8.sql, then run ./gradlew sqlTest */
@Tag("sql")
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class SqlExercisesTest {
    private val folder = if (System.getProperty("solution").toBoolean()) "solution/sql" else "sql"
    private val postgres = EmbeddedPostgres.start()

    init {
        postgres.postgresDatabase.connection.use { it.createStatement().execute(File("sql/practice-data.sql").readText()) }
    }

    @AfterAll fun stop() = postgres.close()

    private val expected = mapOf(
        1 to listOf("o-4 | 1348", "o-1 | 900"),
        2 to listOf("Green tea | 1", "Wild honey | 1"),
        3 to listOf("o-7"),
        4 to listOf("bo | k-7 | 2"),
        5 to listOf("o-4 | 1348 | 1349", "o-8 | 2097 | 2198"),
        6 to listOf("MUG-1"),
        7 to listOf("COFFEE-1 | 2", "HONEY-1 | 4", "MUG-1 | 0", "TEA-1 | 3"),
        8 to listOf("ana | o-4", "bo | o-6", "cem | o-8"),
    )
    private val orderMatters = setOf(1, 2, 7, 8)

    @TestFactory
    fun `your queries`(): List<DynamicTest> = expected.map { (task, rows) ->
        dynamicTest("task $task") {
            val sql = File("$folder/$task.sql").readText()
            val empty = sql.lines().all { it.isBlank() || it.trimStart().startsWith("--") }
            assumeTrue(!empty, "sql/$task.sql is still empty") // reported as skipped

            val answer = postgres.postgresDatabase.connection.use { it.rows(sql) }.map { it.values.joinToString(" | ") }

            if (task in orderMatters) assertThat(answer).containsExactlyElementsOf(rows)
            else assertThat(answer).containsExactlyInAnyOrderElementsOf(rows)
        }
    }
}
