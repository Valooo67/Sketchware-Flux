package pro.sketchware.nativebuild;

import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Runs CMake or ndk-build against a locally installed Android NDK.
 * The output is first built and validated in a private staging directory;
 * existing project libraries are replaced only after every requested ABI
 * has produced valid ELF shared libraries.
 */
public final class NativeBuildRunner {
    private NativeBuildRunner() {
    }

    public enum BuildSystem {
        AUTO,
        CMAKE,
        NDK_BUILD
    }

    public interface LogListener {
        void onLog(String line);
    }

    public static BuildResult build(
            File sourceDirectory,
            File javaSourceDirectory,
            String projectPackage,
            File nativeLibrariesDirectory,
            File workDirectory,
            NativeToolchainLocator.Result toolchain,
            BuildSystem buildSystem,
            List<String> requestedAbis,
            int minimumSdk,
            LogListener listener
    ) throws IOException, InterruptedException {
        if (sourceDirectory == null || !sourceDirectory.isDirectory()) {
            throw new IOException("Native source directory does not exist: "
                    + (sourceDirectory == null ? "(null)" : sourceDirectory.getAbsolutePath()));
        }
        if (toolchain == null) throw new IOException("Native toolchain detection has not run.");
        if (requestedAbis == null || requestedAbis.isEmpty()) {
            throw new IOException("Select at least one Android ABI.");
        }

        BuildSystem selectedSystem = resolveBuildSystem(sourceDirectory, buildSystem);
        if (selectedSystem == BuildSystem.CMAKE && !toolchain.canBuildWithCmake()) {
            throw new IOException("CMake build requires an accessible CMake executable and the Android NDK CMake toolchain.");
        }
        if (selectedSystem == BuildSystem.NDK_BUILD && !toolchain.canBuildWithNdkBuild()) {
            throw new IOException("ndk-build is not available in the configured local Android NDK.");
        }

        List<String> abis = new ArrayList<>();
        for (String abi : requestedAbis) {
            if (!NativeLibraryInspector.isSupportedAbi(abi) || "armeabi".equals(abi)) {
                throw new IOException("Unsupported or obsolete target ABI: " + abi);
            }
            if (!abis.contains(abi)) abis.add(abi);
        }

        if (!workDirectory.exists() && !workDirectory.mkdirs()) {
            throw new IOException("Cannot create native build staging directory: " + workDirectory.getAbsolutePath());
        }

        File headerDirectory = new File(workDirectory, "jni-headers");
        clearDirectory(headerDirectory);
        JniHeaderGenerator.Result generatedHeaders = JniHeaderGenerator.generate(
                javaSourceDirectory, headerDirectory, projectPackage);
        log(listener, "Generated " + generatedHeaders.getNativeMethodCount()
                + " JNI declaration(s) for the current project package.");
        for (File header : generatedHeaders.getHeaders()) {
            log(listener, "JNI header: " + header.getName());
        }
        for (String warning : generatedHeaders.getWarnings()) {
            log(listener, "JNI warning: " + warning);
        }

        Map<String, List<File>> stagedLibraries = new LinkedHashMap<>();
        for (String abi : abis) {
            log(listener, "===== Building " + abi + " =====");
            File buildDirectory = new File(workDirectory, "build/" + selectedSystem.name().toLowerCase() + "/" + abi);
            File outputDirectory = new File(workDirectory, "output/" + abi);
            clearDirectory(buildDirectory);
            clearDirectory(outputDirectory);
            if (!buildDirectory.mkdirs() && !buildDirectory.isDirectory()) {
                throw new IOException("Cannot create build directory: " + buildDirectory.getAbsolutePath());
            }
            if (!outputDirectory.mkdirs() && !outputDirectory.isDirectory()) {
                throw new IOException("Cannot create output directory: " + outputDirectory.getAbsolutePath());
            }

            if (selectedSystem == BuildSystem.CMAKE) {
                runCmake(sourceDirectory, buildDirectory, outputDirectory, headerDirectory,
                        abi, minimumSdk, toolchain, listener);
            } else {
                runNdkBuild(sourceDirectory, buildDirectory, outputDirectory, headerDirectory,
                        abi, minimumSdk, toolchain, listener);
            }

            List<File> outputs = findSharedLibraries(outputDirectory);
            if (outputs.isEmpty()) {
                outputs = findSharedLibraries(buildDirectory);
            }
            if (outputs.isEmpty()) {
                throw new IOException("Build completed for " + abi
                        + " but produced no .so files. Check that the native project defines at least one shared library.");
            }

            List<File> validated = new ArrayList<>();
            for (File output : outputs) {
                NativeLibraryInspector.LibraryInfo info = NativeLibraryInspector.inspect(output);
                if (!NativeLibraryInspector.isCompatibleWithAbi(info, abi)) {
                    throw new IOException(output.getName() + " is " + info.getArchitecture()
                            + " but the build target is " + abi + ".");
                }
                validated.add(output);
                log(listener, "Validated " + output.getName() + " (" + info.getArchitecture() + ").");
            }
            stagedLibraries.put(abi, validated);
        }

        NativeLibraryInspector.ensureAbiDirectories(nativeLibrariesDirectory);
        int copiedCount = 0;
        List<File> installedFiles = new ArrayList<>();
        for (Map.Entry<String, List<File>> entry : stagedLibraries.entrySet()) {
            File abiDirectory = new File(nativeLibrariesDirectory, entry.getKey());
            for (File stagedFile : entry.getValue()) {
                File destination = new File(abiDirectory, stagedFile.getName());
                File temporary = new File(abiDirectory, stagedFile.getName() + ".flux-tmp");
                Files.copy(stagedFile.toPath(), temporary.toPath(), StandardCopyOption.REPLACE_EXISTING);
                try {
                    Files.move(temporary.toPath(), destination.toPath(),
                            StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
                } catch (IOException atomicMoveNotSupported) {
                    Files.move(temporary.toPath(), destination.toPath(), StandardCopyOption.REPLACE_EXISTING);
                }
                installedFiles.add(destination);
                copiedCount++;
                log(listener, "Installed " + destination.getAbsolutePath());
            }
        }

        NativeLibraryInspector.Inspection finalInspection =
                NativeLibraryInspector.inspectDirectory(nativeLibrariesDirectory);
        if (!finalInspection.isValid()) {
            throw new IOException("Native libraries failed final ABI validation:\n"
                    + finalInspection.getErrorSummary());
        }
        return new BuildResult(selectedSystem, copiedCount, installedFiles,
                generatedHeaders.getNativeMethodCount(), generatedHeaders.getWarnings());
    }

    private static BuildSystem resolveBuildSystem(File sourceDirectory, BuildSystem requested) throws IOException {
        if (requested != null && requested != BuildSystem.AUTO) {
            if (requested == BuildSystem.CMAKE && !new File(sourceDirectory, "CMakeLists.txt").isFile()) {
                throw new IOException("CMakeLists.txt was not found in " + sourceDirectory.getAbsolutePath());
            }
            if (requested == BuildSystem.NDK_BUILD && !findAndroidMk(sourceDirectory).isFile()) {
                throw new IOException("Android.mk was not found in the source directory or its jni/ folder.");
            }
            return requested;
        }
        if (new File(sourceDirectory, "CMakeLists.txt").isFile()) return BuildSystem.CMAKE;
        if (findAndroidMk(sourceDirectory).isFile()) return BuildSystem.NDK_BUILD;
        throw new IOException("No CMakeLists.txt or Android.mk was found in the native source directory.");
    }

    private static File findAndroidMk(File sourceDirectory) {
        File root = new File(sourceDirectory, "Android.mk");
        if (root.isFile()) return root;
        return new File(new File(sourceDirectory, "jni"), "Android.mk");
    }

    private static void runCmake(
            File sourceDirectory, File buildDirectory, File outputDirectory, File headerDirectory,
            String abi, int minimumSdk, NativeToolchainLocator.Result toolchain, LogListener listener
    ) throws IOException, InterruptedException {
        File cmakeInclude = new File(buildDirectory, "flux-jni-headers.cmake");
        String escapedHeaderPath = headerDirectory.getAbsolutePath().replace(File.separatorChar, '/');
        Files.write(cmakeInclude.toPath(),
                ("add_compile_options(\\\"" + "-I" + escapedHeaderPath + "\\")\\n")
                        .getBytes(StandardCharsets.UTF_8));

        List<String> configure = new ArrayList<>();
        configure.add(toolchain.getCmake().getAbsolutePath());
        configure.add("-S");
        configure.add(sourceDirectory.getAbsolutePath());
        configure.add("-B");
        configure.add(buildDirectory.getAbsolutePath());
        configure.add("-DCMAKE_TOOLCHAIN_FILE=" + toolchain.getCmakeToolchain().getAbsolutePath());
        configure.add("-DANDROID_NDK=" + toolchain.getNdkRoot().getAbsolutePath());
        configure.add("-DANDROID_ABI=" + abi);
        configure.add("-DANDROID_PLATFORM=android-" + Math.max(21, minimumSdk));
        configure.add("-DANDROID_STL=c++_shared");
        configure.add("-DCMAKE_LIBRARY_OUTPUT_DIRECTORY=" + outputDirectory.getAbsolutePath());
        configure.add("-DCMAKE_RUNTIME_OUTPUT_DIRECTORY=" + outputDirectory.getAbsolutePath());
        configure.add("-DCMAKE_PROJECT_INCLUDE=" + cmakeInclude.getAbsolutePath());
        runCommand(configure, sourceDirectory, toolchain, listener);

        List<String> build = new ArrayList<>();
        build.add(toolchain.getCmake().getAbsolutePath());
        build.add("--build");
        build.add(buildDirectory.getAbsolutePath());
        build.add("--parallel");
        build.add("2");
        runCommand(build, sourceDirectory, toolchain, listener);
    }

    private static void runNdkBuild(
            File sourceDirectory, File buildDirectory, File outputDirectory, File headerDirectory,
            String abi, int minimumSdk, NativeToolchainLocator.Result toolchain, LogListener listener
    ) throws IOException, InterruptedException {
        File androidMk = findAndroidMk(sourceDirectory);
        List<String> command = new ArrayList<>();
        command.add(toolchain.getNdkBuild().getAbsolutePath());
        command.add("NDK_PROJECT_PATH=" + sourceDirectory.getAbsolutePath());
        command.add("APP_BUILD_SCRIPT=" + androidMk.getAbsolutePath());
        command.add("APP_ABI=" + abi);
        command.add("APP_PLATFORM=android-" + Math.max(21, minimumSdk));
        command.add("NDK_OUT=" + new File(buildDirectory, "obj").getAbsolutePath());
        command.add("NDK_LIBS_OUT=" + outputDirectory.getAbsolutePath());
        command.add("APP_CPPFLAGS+=-I" + headerDirectory.getAbsolutePath());

        File applicationMk = new File(sourceDirectory, "Application.mk");
        if (!applicationMk.isFile()) {
            applicationMk = new File(new File(sourceDirectory, "jni"), "Application.mk");
        }
        if (applicationMk.isFile()) {
            command.add("NDK_APPLICATION_MK=" + applicationMk.getAbsolutePath());
        }
        runCommand(command, sourceDirectory, toolchain, listener);
    }

    private static void runCommand(
            List<String> command, File workingDirectory, NativeToolchainLocator.Result toolchain,
            LogListener listener
    ) throws IOException, InterruptedException {
        log(listener, "$ " + String.join(" ", command));
        ProcessBuilder builder = new ProcessBuilder(command)
                .directory(workingDirectory)
                .redirectErrorStream(true);
        if (toolchain.getNdkRoot() != null) {
            builder.environment().put("ANDROID_NDK_ROOT", toolchain.getNdkRoot().getAbsolutePath());
            builder.environment().put("ANDROID_NDK_HOME", toolchain.getNdkRoot().getAbsolutePath());
        }

        Process process;
        try {
            process = builder.start();
        } catch (IOException e) {
            throw new IOException("Cannot execute the local native toolchain. "
                    + "Check that the configured binaries are runnable on this Android device: "
                    + e.getMessage(), e);
        }

        final IOException[] outputError = new IOException[1];
        Thread outputReader = new Thread(() -> {
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    log(listener, line);
                }
            } catch (IOException e) {
                outputError[0] = e;
            }
        }, "Flux-NativeBuild-Output");
        outputReader.setDaemon(true);
        outputReader.start();

        boolean finished = process.waitFor(30, TimeUnit.MINUTES);
        if (!finished) {
            process.destroyForcibly();
            process.waitFor();
            outputReader.join();
            throw new IOException("Native build timed out after 30 minutes.");
        }
        outputReader.join();
        if (outputError[0] != null) {
            throw new IOException("Failed while reading native build output.", outputError[0]);
        }

        int exitCode = process.exitValue();
        if (exitCode != 0) {
            throw new IOException("Native build command failed with exit code " + exitCode + ".");
        }
    }

    private static List<File> findSharedLibraries(File directory) throws IOException {
        if (directory == null || !directory.isDirectory()) return Collections.emptyList();
        try (Stream<java.nio.file.Path> stream = Files.walk(directory.toPath())) {
            return stream.filter(Files::isRegularFile)
                    .filter(path -> path.getFileName().toString().toLowerCase().endsWith(".so"))
                    .map(java.nio.file.Path::toFile)
                    .sorted(Comparator.comparing(File::getName))
                    .collect(Collectors.toList());
        }
    }

    private static void clearDirectory(File directory) throws IOException {
        if (!directory.exists()) return;
        try (Stream<java.nio.file.Path> stream = Files.walk(directory.toPath())) {
            List<java.nio.file.Path> paths = stream.sorted(Comparator.reverseOrder())
                    .collect(Collectors.toList());
            for (java.nio.file.Path path : paths) {
                Files.deleteIfExists(path);
            }
        }
    }

    private static void log(LogListener listener, String line) {
        if (listener != null && line != null) listener.onLog(line);
    }

    public static final class BuildResult {
        private final BuildSystem buildSystem;
        private final int libraryCount;
        private final List<File> installedFiles;
        private final int nativeMethodCount;
        private final List<String> warnings;

        private BuildResult(BuildSystem buildSystem, int libraryCount, List<File> installedFiles,
                            int nativeMethodCount, List<String> warnings) {
            this.buildSystem = buildSystem;
            this.libraryCount = libraryCount;
            this.installedFiles = Collections.unmodifiableList(new ArrayList<>(installedFiles));
            this.nativeMethodCount = nativeMethodCount;
            this.warnings = Collections.unmodifiableList(new ArrayList<>(warnings));
        }

        public BuildSystem getBuildSystem() {
            return buildSystem;
        }

        public int getLibraryCount() {
            return libraryCount;
        }

        public List<File> getInstalledFiles() {
            return installedFiles;
        }

        public int getNativeMethodCount() {
            return nativeMethodCount;
        }

        public List<String> getWarnings() {
            return warnings;
        }
    }
}
