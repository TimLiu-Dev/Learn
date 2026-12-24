import java.io.File
import javax.inject.Inject
import org.gradle.api.DefaultTask
import org.gradle.api.Project
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.DuplicatesStrategy
import org.gradle.api.file.FileSystemOperations
import org.gradle.api.tasks.InputDirectory
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction

/** Copies src/main/kotlin, with the files of one seeded bug replacing the originals. Used by -Pbug=NN. */
abstract class SourcesWithBug : DefaultTask() {
    @get:InputDirectory @get:PathSensitive(PathSensitivity.RELATIVE) abstract val original: DirectoryProperty
    @get:InputDirectory @get:PathSensitive(PathSensitivity.RELATIVE) abstract val replacement: DirectoryProperty
    @get:OutputDirectory abstract val output: DirectoryProperty
    @get:Inject abstract val files: FileSystemOperations

    @TaskAction
    fun copy() {
        files.sync {
            duplicatesStrategy = DuplicatesStrategy.EXCLUDE // the first file wins, and the bug comes first
            from(replacement)
            from(original)
            into(output)
        }
    }
}

/** The bugs/NN-name/<module> folder chosen by -Pbug=NN, or null when no bug touches this module. */
fun Project.seededBugDir(): File? {
    val number = providers.gradleProperty("bug").orNull ?: return null
    val folder = rootDir.resolve("bugs").listFiles().orEmpty().singleOrNull { it.name.startsWith("$number-") }
        ?: error("No single folder bugs/$number-* found. Use two digits, for example -Pbug=03.")
    return folder.resolve(name).takeIf { it.isDirectory }
}
