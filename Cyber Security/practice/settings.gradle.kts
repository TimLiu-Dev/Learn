rootProject.name = "security-practice"
dependencyResolutionManagement { repositories { mavenCentral() } }

// Every folder exNN with Kotlin code has starter/ (yours) and solution/.
rootDir.listFiles().orEmpty().filter { it.name.matches(Regex("ex\\d\\d")) && it.resolve("starter/src").exists() }.sorted()
    .forEach { include("${it.name}:starter", "${it.name}:solution") }
