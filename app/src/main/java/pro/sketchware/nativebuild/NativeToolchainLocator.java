package pro.sketchware.nativebuild;

import android.content.Context;
import android.os.Environment;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * Finds native build tools that are already installed and accessible to Flux.
 * This class never downloads or installs a toolchain.
 */
public final class NativeToolchainLocator {
    private NativeToolchainLocator() {
    }

    public static Result detect(Context context, String configuredNdk, String configuredCmake) {
        File ndkRoot = findNdkRoot(context, configuredNdk);
        File cmake = findCmake(context, configuredCmake);
        File ndkBuild = ndkRoot == null ? null : new File(ndkRoot, "ndk-build");
        File cmakeToolchain = ndkRoot == null ? null
                : new File(ndkRoot, "build/cmake/android.toolchain.cmake");

        if (ndkBuild != null && !ndkBuild.isFile()) ndkBuild = null;
        if (cmakeToolchain != null && !cmakeToolchain.isFile()) cmakeToolchain = null;

        return new Result(ndkRoot, ndkBuild, cmake, cmakeToolchain);
    }

    private static File findNdkRoot(Context context, String configuredPath) {
        List<File> candidates = new ArrayList<>();
        addCandidate(candidates, configuredPath);
        addCandidate(candidates, System.getenv("ANDROID_NDK_HOME"));
        addCandidate(candidates, System.getenv("ANDROID_NDK_ROOT"));
        addCandidate(candidates, System.getenv("NDK_HOME"));

        addNdkVersions(candidates, System.getenv("ANDROID_HOME"));
        addNdkVersions(candidates, System.getenv("ANDROID_SDK_ROOT"));
        addNdkVersions(candidates, new File(Environment.getExternalStorageDirectory(),
                "Android/Sdk").getAbsolutePath());

        if (context != null) {
            addCandidate(candidates, new File(context.getFilesDir(), "toolchains/android-ndk").getAbsolutePath());
            addCandidate(candidates, new File(context.getFilesDir(), "toolchains/ndk").getAbsolutePath());
        }

        List<String> hostTags = getHostTags();
        for (File candidate : candidates) {
            if (candidate == null || !candidate.isDirectory()) continue;
            File toolchain = new File(candidate, "build/cmake/android.toolchain.cmake");
            File ndkBuild = new File(candidate, "ndk-build");
            boolean hasCmakeToolchain = toolchain.isFile();
            boolean hasNdkBuild = ndkBuild.isFile();
            for (String hostTag : hostTags) {
                File hostTools = new File(candidate, "toolchains/llvm/prebuilt/" + hostTag);
                boolean hasNativeCompiler = new File(hostTools, "bin/clang++").isFile();
                if ((hasCmakeToolchain || hasNdkBuild) && hasNativeCompiler) {
                    return candidate;
                }
            }
        }
        return null;
    }

    private static void addNdkVersions(List<File> candidates, String sdkPath) {
        if (sdkPath == null || sdkPath.trim().isEmpty()) return;
        File ndkDirectory = new File(sdkPath, "ndk");
        if (!ndkDirectory.isDirectory()) return;
        File[] versions = ndkDirectory.listFiles(File::isDirectory);
        if (versions != null) {
            Arrays.sort(versions, Comparator.comparing(File::getName).reversed());
            candidates.addAll(Arrays.asList(versions));
        }
    }

    private static File findCmake(Context context, String configuredPath) {
        List<File> candidates = new ArrayList<>();
        addCandidate(candidates, configuredPath);
        addCandidate(candidates, System.getenv("CMAKE_EXECUTABLE"));
        addCmakeVersionCandidates(candidates, System.getenv("ANDROID_HOME"));
        addCmakeVersionCandidates(candidates, System.getenv("ANDROID_SDK_ROOT"));
        addCmakeVersionCandidates(candidates,
                new File(Environment.getExternalStorageDirectory(), "Android/Sdk").getAbsolutePath());

        String path = System.getenv("PATH");
        if (path != null) {
            for (String directory : path.split(File.pathSeparator)) {
                if (!directory.trim().isEmpty()) {
                    candidates.add(new File(directory, "cmake"));
                }
            }
        }

        if (context != null) {
            candidates.add(new File(context.getFilesDir(), "toolchains/bin/cmake"));
        }

        for (File candidate : candidates) {
            if (candidate == null) continue;
            File executable = candidate.isDirectory() ? new File(candidate, "bin/cmake") : candidate;
            if (executable.isFile() && executable.canRead() && executable.canExecute()) return executable;
        }
        return null;
    }

    private static void addCmakeVersionCandidates(List<File> candidates, String sdkPath) {
        if (sdkPath == null || sdkPath.trim().isEmpty()) return;
        File cmakeDirectory = new File(sdkPath, "cmake");
        if (!cmakeDirectory.isDirectory()) return;
        File[] versions = cmakeDirectory.listFiles(File::isDirectory);
        if (versions != null) {
            Arrays.sort(versions, Comparator.comparing(File::getName).reversed());
            candidates.addAll(Arrays.asList(versions));
        }
    }

    private static void addCandidate(List<File> candidates, String path) {
        if (path == null || path.trim().isEmpty()) return;
        candidates.add(new File(path.trim()));
    }

    private static List<String> getHostTags() {
        String architecture = System.getProperty("os.arch", "").toLowerCase();
        List<String> tags = new ArrayList<>();
        if (architecture.contains("aarch64") || architecture.contains("arm64")) {
            tags.add("linux-aarch64");
            tags.add("linux-x86_64");
        } else if (architecture.contains("x86_64") || architecture.contains("amd64")) {
            tags.add("linux-x86_64");
            tags.add("linux-aarch64");
        } else if (architecture.contains("x86")) {
            tags.add("linux-x86");
            tags.add("linux-x86_64");
        } else {
            tags.add("linux-" + architecture);
            tags.add("linux-x86_64");
            tags.add("linux-aarch64");
        }
        return tags;
    }

    public static final class Result {
        private final File ndkRoot;
        private final File ndkBuild;
        private final File cmake;
        private final File cmakeToolchain;

        private Result(File ndkRoot, File ndkBuild, File cmake, File cmakeToolchain) {
            this.ndkRoot = ndkRoot;
            this.ndkBuild = ndkBuild;
            this.cmake = cmake;
            this.cmakeToolchain = cmakeToolchain;
        }

        public File getNdkRoot() {
            return ndkRoot;
        }

        public File getNdkBuild() {
            return ndkBuild;
        }

        public File getCmake() {
            return cmake;
        }

        public File getCmakeToolchain() {
            return cmakeToolchain;
        }

        public boolean canBuildWithCmake() {
            return ndkRoot != null && cmake != null && cmakeToolchain != null;
        }

        public boolean canBuildWithNdkBuild() {
            return ndkRoot != null && ndkBuild != null;
        }

        public String getSummary() {
            StringBuilder summary = new StringBuilder();
            summary.append("Android NDK: ")
                    .append(ndkRoot == null ? "not found" : ndkRoot.getAbsolutePath())
                    .append('\n');
            summary.append("CMake: ")
                    .append(cmake == null ? "not found" : cmake.getAbsolutePath())
                    .append('\n');
            summary.append("CMake Android toolchain: ")
                    .append(cmakeToolchain == null ? "not found" : "available")
                    .append('\n');
            summary.append("ndk-build: ")
                    .append(ndkBuild == null ? "not found" : "available");
            if (!canBuildWithCmake() && !canBuildWithNdkBuild()) {
                summary.append("\nNo compatible local native toolchain was detected. "
                        + "Configure an already installed toolchain; Flux will not download one.");
            }
            return summary.toString();
        }
    }
}
