plugins {
    java
    id("org.springframework.boot")
}

dependencies {
    implementation(platform(org.springframework.boot.gradle.plugin.SpringBootPlugin.BOM_COORDINATES))
    implementation("org.springframework.boot:spring-boot-starter-webmvc")
    implementation("org.springframework.boot:spring-boot-starter-jdbc")
    implementation("org.springframework.boot:spring-boot-starter-security")
    implementation("org.springframework.boot:spring-boot-starter-flyway")
    runtimeOnly("org.flywaydb:flyway-database-postgresql")
    runtimeOnly("org.postgresql:postgresql")

    testImplementation("org.springframework.boot:spring-boot-starter-webmvc-test")
    testImplementation("org.springframework.boot:spring-boot-starter-security-test")
    // A real PostgreSQL that needs no Docker. At work you will more often see Testcontainers (Lesson 38).
    testImplementation("io.zonky.test:embedded-postgres:2.2.3")
    testRuntimeOnly("io.zonky.test.postgres:embedded-postgres-binaries-darwin-arm64v8:18.7.0")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

sourceSets {
    main {
        java.srcDir("../backend-shared/java")
        resources.srcDir("../backend-shared/resources")
    }
    test { java.srcDir("../backend-tests") }
}

tasks.withType<JavaCompile>().configureEach { options.release = 25 }

// ./gradlew :backend-solution:run starts the API with a throwaway database
tasks.register<JavaExec>("run") {
    classpath = sourceSets["test"].runtimeClasspath
    mainClass = "payvault.LocalPostgres"
}
