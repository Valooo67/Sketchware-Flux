package mod.pranav.dependency.resolver

import android.os.Environment
import com.android.tools.r8.CompilationMode
import com.android.tools.r8.D8
import com.android.tools.r8.D8Command
import com.android.tools.r8.OutputMode
import com.google.gson.Gson
import kotlinx.coroutines.runBlocking
import mod.hey.studios.build.BuildSettings
import mod.hey.studios.util.Helper
import mod.jbk.build.BuiltInLibraries
import org.cosmic.ide.dependency.resolver.api.Artifact
import org.cosmic.ide.dependency.resolver.api.EventReciever
import org.cosmic.ide.dependency.resolver.api.Repository
import org.cosmic.ide.dependency.resolver.eventReciever
import org.cosmic.ide.dependency.resolver.getArtifact
import org.cosmic.ide.dependency.resolver.repositories
import pro.sketchware.utility.FileUtil
import java.io.File
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.Paths
import java.util.regex.Pattern
import java.util.zip.ZipFile
import kotlin.io.path.readText
import kotlin.io.path.writeText

class DependencyResolver(
    private val groupId: String,
    private val artifactId: String,
    private val version: String,
    private val skipDependencies: Boolean,
    private val buildSettings: BuildSettings,
    /** The consuming project's minSdkVersion; drives D8 desugaring of library bytecode. */
    private val minApiLevel: Int = 21
) {
    companion object {
        private const val GOOGLE_MAVEN_URL = "https://dl.google.com/dl/android/maven2"
        private const val JITPACK_URL = "https://jitpack.io"

        private val DEFAULT_REPOS = """
          |[
          |    {"url": "$GOOGLE_MAVEN_URL", "name": "Google Maven"},
          |    {"url": "$JITPACK_URL", "name": "JitPack"},
          |    {"url": "https://repo.hortonworks.com/content/repositories/releases", "name": "HortanWorks"},
          |    {"url": "https://maven.atlassian.com/content/repositories/atlassian-public", "name": "Atlassian"},
          |    {"url": "https://jcenter.bintray.com", "name": "JCenter"},
          |    {"url": "https://oss.sonatype.org/content/repositories/releases", "name": "Sonatype"},
          |    {"url": "https://repo.spring.io/plugins-release", "name": "Spring Plugins"},
          |    {"url": "https://repo.spring.io/libs-milestone", "name": "Spring Milestone"},
          |    {"url": "https://repo.maven.apache.org/maven2", "name": "Apache Maven"}
          |]
        """.trimMargin()
    }

    private val downloadPath: String =
        FileUtil.getExternalStorageDir() + "/.sketchware/libs/local_libs"

    private val repositoriesJson = Paths.get(
        Environment.getExternalStorageDirectory().absolutePath,
        ".sketchware",
        "libs",
        "repositories.json"
    )

    init {
        if (Files.notExists(repositoriesJson)) {
            Files.createDirectories(repositoriesJson.parent)
            repositoriesJson.writeText(DEFAULT_REPOS)
        }
        val configuredRepositories: ArrayList<HashMap<String, Any>> =
            try {
                Gson().fromJson<ArrayList<HashMap<String, Any>>>(
                    repositoriesJson.readText(), Helper.TYPE_MAP_LIST
                ) ?: arrayListOf()
            } catch (_: Exception) {
                // A damaged optional repository list must not crash the library manager.
                arrayListOf()
            }

        var repositoriesUpdated = false
        if (configuredRepositories.none { (it["url"] as? String)?.trimEnd('/') == GOOGLE_MAVEN_URL }) {
            configuredRepositories.add(
                hashMapOf("url" to GOOGLE_MAVEN_URL, "name" to "Google Maven")
            )
            repositoriesUpdated = true
        }
        if (configuredRepositories.none { (it["url"] as? String)?.trimEnd('/') == JITPACK_URL }) {
            configuredRepositories.add(
                hashMapOf("url" to JITPACK_URL, "name" to "JitPack")
            )
            repositoriesUpdated = true
        }
        if (repositoriesUpdated) {
            try {
                repositoriesJson.writeText(Gson().toJson(configuredRepositories))
            } catch (_: Exception) {
                // The in-memory defaults still allow this dependency resolution attempt.
            }
        }

        configuredRepositories.forEach { repository ->
            val configuredUrl = repository["url"] as? String ?: return@forEach
            val normalizedUrl = configuredUrl.trim().trimEnd('/')
            if (normalizedUrl.isEmpty()
                || repositories.any { it.getURL().trimEnd('/') == normalizedUrl }) {
                return@forEach
            }
            repositories.add(object : Repository {
                override fun getName(): String {
                    return repository["name"] as? String ?: normalizedUrl
                }

                override fun getURL(): String = normalizedUrl
            })
        }
    }

    open class DependencyResolverCallback : EventReciever() {
        override fun artifactFound(artifact: Artifact) {}
        override fun onArtifactNotFound(artifact: Artifact) {}
        override fun onFetchingLatestVersion(artifact: Artifact) {}
        override fun onFetchedLatestVersion(artifact: Artifact, version: String) {}
        override fun onResolving(artifact: Artifact, dependency: Artifact) {}
        override fun onResolutionComplete(artifact: Artifact) {}
        override fun onSkippingResolution(artifact: Artifact) {}
        override fun onVersionNotFound(artifact: Artifact) {}
        override fun onDependenciesNotFound(artifact: Artifact) {}
        override fun onInvalidScope(artifact: Artifact, scope: String) {}
        override fun onInvalidPOM(artifact: Artifact) {}
        override fun onDownloadStart(artifact: Artifact) {}
        override fun onDownloadEnd(artifact: Artifact) {}
        override fun onDownloadError(artifact: Artifact, error: Throwable) {}
        open fun unzipping(artifact: Artifact) {}
        open fun dexing(artifact: Artifact) {}
        open fun onTaskCompleted(artifacts: List<String>) {}
        open fun onTaskCompleted(artifacts: List<String>, resolvedArtifacts: List<Artifact>) {
            onTaskCompleted(artifacts)
        }
        open fun dexingFailed(artifact: Artifact, e: Exception) {}
        open fun invalidPackaging(artifact: Artifact) {}
        open fun onResolutionError(error: Exception) {}
    }

    fun resolveDependency(callback: DependencyResolverCallback) = runBlocking {
        var downloadFailed = false
        var resolutionFailed = false
        eventReciever = object : EventReciever() {
            override fun artifactFound(artifact: Artifact) = callback.artifactFound(artifact)
            override fun onArtifactNotFound(artifact: Artifact) {
                resolutionFailed = true
                callback.onArtifactNotFound(artifact)
            }
            override fun onFetchingLatestVersion(artifact: Artifact) = callback.onFetchingLatestVersion(artifact)
            override fun onFetchedLatestVersion(artifact: Artifact, version: String) = callback.onFetchedLatestVersion(artifact, version)
            override fun onResolving(artifact: Artifact, dependency: Artifact) = callback.onResolving(artifact, dependency)
            override fun onResolutionComplete(artifact: Artifact) = callback.onResolutionComplete(artifact)
            override fun onSkippingResolution(artifact: Artifact) = callback.onSkippingResolution(artifact)
            override fun onVersionNotFound(artifact: Artifact) {
                resolutionFailed = true
                callback.onVersionNotFound(artifact)
            }
            override fun onDependenciesNotFound(artifact: Artifact) {
                resolutionFailed = true
                callback.onDependenciesNotFound(artifact)
            }
            override fun onInvalidScope(artifact: Artifact, scope: String) = callback.onInvalidScope(artifact, scope)
            override fun onInvalidPOM(artifact: Artifact) {
                resolutionFailed = true
                callback.onInvalidPOM(artifact)
            }
            override fun onDownloadStart(artifact: Artifact) = callback.onDownloadStart(artifact)
            override fun onDownloadEnd(artifact: Artifact) = callback.onDownloadEnd(artifact)
            override fun onDownloadError(artifact: Artifact, error: Throwable) {
                downloadFailed = true
                callback.onDownloadError(artifact, error)
            }
        }
        val dependency = try {
            getArtifact(groupId, artifactId, version)
        } catch (error: Exception) {
            callback.onResolutionError(error)
            return@runBlocking
        } ?: return@runBlocking

        if (dependency.extension != "jar" && dependency.extension != "aar") {
            callback.invalidPackaging(dependency)
            callback.onResolutionError(
                IllegalArgumentException("Only JAR and AAR artifacts can be installed: $dependency")
            )
            return@runBlocking
        }

        val libraryJars = listOf(
            BuiltInLibraries.EXTRACTED_COMPILE_ASSETS_PATH.toPath()
                .resolve("core-lambda-stubs.jar"), Paths.get(
                buildSettings.getValue(
                    BuildSettings.SETTING_ANDROID_JAR_PATH,
                    BuiltInLibraries.EXTRACTED_COMPILE_ASSETS_PATH.resolve("android.jar").absolutePath
                )
            )
        )
        val dependencyClasspath = mutableListOf<Path>()

        val classpath = buildSettings.getValue(BuildSettings.SETTING_CLASSPATH, "")

        classpath.split(":").forEach {
            if (it.isEmpty()) return@forEach
            dependencyClasspath.add(Paths.get(it))
        }

        try {
            val targetFile = File(downloadPath + "/${dirName(dependency)}/classes.${dependency.extension}")
            targetFile.parentFile?.mkdirs()
            dependency.downloadTo(targetFile)
        } catch (e: Exception) {
            callback.onDownloadError(dependency, e)
            return@runBlocking
        }
        if (downloadFailed) return@runBlocking

        if (dependency.extension == "aar") {
            callback.unzipping(dependency)
            val archive = Paths.get(downloadPath, dirName(dependency), "classes.aar")
            try {
                clearExtractedFiles(archive)
                unzip(archive)
                Files.deleteIfExists(archive)
                val packageName = findPackageName(
                    archive.parent.toAbsolutePath().toString(), dependency.groupId
                )
                archive.parent.resolve("config").writeText(packageName)
            } catch (e: Exception) {
                callback.onResolutionError(e)
                return@runBlocking
            }
        }

        val jar = Paths.get(
            downloadPath,
            "${dirName(dependency)}",
            "classes.jar"
        )

        callback.dexing(dependency)
        try {
            compileJar(jar, dependencyClasspath, libraryJars)
            callback.onResolutionComplete(dependency)
        } catch (e: Exception) {
            callback.dexingFailed(dependency, e)
            return@runBlocking
        }

        if (skipDependencies) {
            callback.onSkippingResolution(dependency)
            callback.onTaskCompleted(listOf(dirName(dependency)), listOf(dependency))
            return@runBlocking
        }
        if (downloadFailed || resolutionFailed) return@runBlocking

        try {
            dependency.resolveDependencyTree()
        } catch (e: Exception) {
            callback.onResolutionError(e)
            return@runBlocking
        }
        if (downloadFailed || resolutionFailed) return@runBlocking

        dependency.getAllDependencies().forEach { dep ->
            println("Resolving dependency: ${dep.artifactId} v${dep.version}")
            if (dep.extension != "jar" && dep.extension != "aar") {
                callback.invalidPackaging(dep)
                callback.onResolutionError(
                    IllegalArgumentException("Unsupported transitive dependency packaging: $dep")
                )
                return@runBlocking
            }

            if (dep.version.isEmpty()) {
                callback.onVersionNotFound(dep)
                return@runBlocking
            }

            val path = Paths.get(
                downloadPath,
                "${dirName(dep)}",
                "classes.${dep.extension}"
            )

            try {
                Files.createDirectories(path.parent)
                dep.downloadTo(File(path.toString()))
            } catch (e: Exception) {
                callback.onDownloadError(dep, e)
                return@runBlocking
            }
            if (downloadFailed) return@runBlocking

            if (dep.extension == "aar") {
                callback.unzipping(dep)
                try {
                    clearExtractedFiles(path)
                    unzip(path)
                    Files.deleteIfExists(path)
                    val packageName = findPackageName(
                        path.parent.toAbsolutePath().toString(), dep.groupId
                    )
                    path.parent.resolve("config").writeText(packageName)
                } catch (e: Exception) {
                    callback.onResolutionError(e)
                    return@runBlocking
                }
            }

            val jar = if (dep.extension == "jar") path else Paths.get(
                downloadPath, "${dirName(dep)}", "classes.jar"
            )
            if (Files.notExists(jar)) {
                callback.onDependenciesNotFound(dep)
                return@runBlocking
            }

            dependencyClasspath.add(jar)
        }

        if (downloadFailed || resolutionFailed) return@runBlocking

        dependency.getAllDependencies().forEach { dep ->
            val jar = Paths.get(downloadPath, "${dirName(dep)}", "classes.jar")

            callback.dexing(dep)
            try {
                compileJar(
                    jar, dependencyClasspath.toMutableList().apply { remove(jar) }, libraryJars
                )
                callback.onResolutionComplete(dep)
            } catch (e: Exception) {
                callback.dexingFailed(dep, e)
                return@runBlocking
            }
        }

        if (downloadFailed || resolutionFailed) return@runBlocking

        callback.onTaskCompleted(
            // Include the requested root and all transitive artifacts. Names must match
            // the -api<min> directories where the resolver downloads and D8-compiles them.
            listOf(dirName(dependency)) + dependency.getAllDependencies().map { dirName(it) })
    }

    private fun findPackageName(path: String, defaultValue: String): String {
        val manifest =
            File(path).walk().filter { it.isFile && it.name == "AndroidManifest.xml" }.firstOrNull()
        val content = manifest?.readText() ?: return defaultValue
        val p = Pattern.compile("<manifest.*package=\"(.*?)\"", Pattern.DOTALL)
        val m = p.matcher(content)
        if (m.find()) {
            return m.group(1)!!
        }

        return defaultValue
    }

    /**
     * Per-project directory name for a resolved artifact. The compiled classes.dex is
     * desugared for [minApiLevel] (the consuming project's minSdk), so the level must be
     * part of the cache path: otherwise a project with a higher minSdk overwrites the
     * DEX a lower-minSdk project still builds against (stale output = runtime crashes
     * on old devices).
     */
    private fun dirName(dep: Artifact) =
        "${dep.groupId}-${dep.artifactId}-v${dep.version}-api$minApiLevel"

    private fun clearExtractedFiles(archive: Path) {
        val directory = archive.parent ?: return
        if (Files.notExists(directory)) return
        Files.list(directory).use { children ->
            children.filter { it != archive }.forEach { child ->
                child.toFile().deleteRecursively()
            }
        }
    }

    private fun unzip(path: Path) {
        val root = path.parent?.normalize()
            ?: throw IllegalArgumentException("Archive has no parent directory: $path")
        ZipFile(path.toFile()).use { zip ->
            zip.entries().asSequence().forEach { entry ->
                val entryDestination = root.resolve(entry.name).normalize()
                if (!entryDestination.startsWith(root)) {
                    throw IllegalArgumentException("Unsafe archive entry: ${entry.name}")
                }
                if (entry.isDirectory) {
                    Files.createDirectories(entryDestination)
                } else {
                    Files.createDirectories(entryDestination.parent)
                    zip.getInputStream(entry).use { input ->
                        Files.newOutputStream(entryDestination).use { output ->
                            input.copyTo(output)
                        }
                    }
                }
            }
        }
    }

    private fun compileJar(jarFile: Path, jars: List<Path>, libraryJars: List<Path>) {
        Files.createDirectories(jarFile.parent)
        D8.run(
            D8Command.builder().setIntermediate(true).setMode(CompilationMode.RELEASE)
                .setMinApiLevel(minApiLevel)
                .addProgramFiles(jarFile).addLibraryFiles(libraryJars).addClasspathFiles(jars)
                .setOutput(jarFile.parent, OutputMode.DexIndexed).build()
        )
    }
}
