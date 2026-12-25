package com.splitsafe.api

import org.springframework.boot.CommandLineRunner
import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication
import org.springframework.core.io.ClassPathResource
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder
import org.springframework.stereotype.Component
import javax.sql.DataSource

@SpringBootApplication
class Application

fun main(args: Array<String>) {
    runApplication<Application>(*args)
}

val passwords = BCryptPasswordEncoder(10)

/** Test data. The judge calls [reset] before each check. Passwords are "name-demo". */
@Component
class Seed(private val db: JdbcTemplate, private val dataSource: DataSource) : CommandLineRunner {
    private val hashes = listOf("ana", "ben", "cleo", "dora", "sam").associateWith { passwords.encode("$it-demo") }

    override fun run(vararg args: String) = reset()

    fun reset() {
        ResourceDatabasePopulator(ClassPathResource("schema.sql")).execute(dataSource)
        hashes.entries.forEachIndexed { i, (name, hash) ->
            val role = if (name == "sam") "SUPPORT" else "USER"
            db.update("INSERT INTO users VALUES (?, ?, ?, ?, ?, ?)", i + 1, "$name@splitsafe.test", name.replaceFirstChar(Char::uppercase), role, hash, 10_000)
        }
        db.update("INSERT INTO groups VALUES (7, 'Berlin trip', 1), (8, 'Flat', 3)")
        db.update("INSERT INTO members VALUES (7, 1), (7, 2), (8, 3), (8, 4)")
        db.update(
            """INSERT INTO receipts VALUES (1001, 7, 1, 'Hotel', 'Two nights', 18000, FALSE), (1002, 7, 2, 'Bakery', 'Breakfast', 1250, FALSE),
               (1003, 8, 3, 'Pharmacy', 'For Cleo', 1899, FALSE), (1004, 7, 2, 'Museum', 'Tickets', 3600, TRUE)""",
        )
    }
}
