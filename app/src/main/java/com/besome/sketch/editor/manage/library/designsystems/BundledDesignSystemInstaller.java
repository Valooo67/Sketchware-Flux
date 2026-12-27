package com.besome.sketch.editor.manage.library.designsystems;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import com.android.tools.r8.CompilationMode;
import com.android.tools.r8.D8;
import com.android.tools.r8.D8Command;
import com.android.tools.r8.OutputMode;
import com.google.gson.Gson;

import org.cosmic.ide.dependency.resolver.api.Artifact;
import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.JarOutputStream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipInputStream;

import dev.aldi.sayuti.editor.manage.LocalLibrariesUtil;
import mod.hey.studios.build.BuildSettings;
import mod.hey.studios.project.ProjectSettings;
import mod.jbk.build.BuiltInLibraries;
import pro.sketchware.utility.FileUtil;

/**
 * Installs optional design-system artifacts from files bundled into the APK.
 * No repository lookup, Maven request, or network fallback is performed here.
 */
public final class BundledDesignSystemInstaller {
    private static final String TAG = "FluxBundledLibraries";
    private static final String INDEX_ASSET = "design-system-libs/index.json";
    private static final String LIBRARIES_DIRECTORY = ".sketchware/libs/local_libs";
    private static final long MAX_ASSET_BYTES = 96L * 1024L * 1024L;
    private static final ExecutorService EXECUTOR = Executors.newSingleThreadExecutor();
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    public interface Callback {
        void onInstalled();
        void onError(Exception error);
    }

    private BundledDesignSystemInstaller() {
    }

    public static void install(Context context, String projectId, String systemId,
                               String expectedRootCoordinate, Callback callback) {
        Context appContext = context.getApplicationContext();
        EXECUTOR.execute(() -> {
            Exception failure = null;
            try {
                installNow(appContext, projectId, systemId, expectedRootCoordinate);
            } catch (Exception error) {
                failure = error;
                Log.e(TAG, "Bundled installation failed for " + systemId, error);
            }
            Exception result = failure;
            MAIN.post(() -> {
                if (result == null) callback.onInstalled();
                else callback.onError(result);
            });
        });
    }

    private static void installNow(Context context, String projectId, String systemId,
                                   String expectedRootCoordinate) throws Exception {
        if (projectId == null || projectId.trim().isEmpty()) {
            throw new IOException("Project id is missing");
        }
        if (expectedRootCoordinate == null || expectedRootCoordinate.trim().isEmpty()) {
            throw new IOException("This design system has no bundled dependency");
        }

        JSONObject index;
        try (InputStream input = context.getAssets().open(INDEX_ASSET)) {
            index = new JSONObject(new String(readLimited(input, 2 * 1024 * 1024),
                    StandardCharsets.UTF_8));
        }

        JSONObject systems = index.getJSONObject("systems");
        if (!systems.has(systemId)) {
            throw new IOException("The APK does not contain the bundled dependency set for " + systemId);
        }

        JSONArray artifacts = systems.getJSONArray(systemId);
        if (artifacts.length() == 0) {
            throw new IOException("The bundled dependency set is empty for " + systemId);
        }

        int minApi = Math.max(21, new ProjectSettings(projectId).getMinSdkVersion());
        String[] coordinateParts = expectedRootCoordinate.split(":", -1);
        if (coordinateParts.length != 3) {
            throw new IOException("Invalid root dependency coordinate: " + expectedRootCoordinate);
        }

        File external = new File(FileUtil.getExternalStorageDir());
        File librariesRoot = new File(external, LIBRARIES_DIRECTORY);
        if (!librariesRoot.isDirectory() && !librariesRoot.mkdirs()) {
            throw new IOException("Cannot create the local library cache: " + librariesRoot);
        }

        ArrayList<InstalledArtifact> installed = new ArrayList<>();
        boolean foundRoot = false;

        for (int i = 0; i < artifacts.length(); i++) {
            JSONObject item = artifacts.getJSONObject(i);
            String groupId = required(item, "groupId");
            String artifactId = required(item, "artifactId");
            String version = required(item, "version");
            String extension = required(item, "extension").toLowerCase(java.util.Locale.ROOT);
            String assetPath = required(item, "assetPath");

            if (!"aar".equals(extension) && !"jar".equals(extension)) {
                throw new IOException("Unsupported bundled artifact type: " + extension);
            }
            if (!assetPath.startsWith("design-system-libs/artifacts/")
                    || assetPath.contains("..") || assetPath.startsWith("/")) {
                throw new IOException("Unsafe bundled asset path: " + assetPath);
            }

            if (groupId.equals(coordinateParts[0])
                    && artifactId.equals(coordinateParts[1])
                    && version.equals(coordinateParts[2])) {
                foundRoot = true;
            }

            String directoryName = groupId + "-" + artifactId + "-v" + version + "-api" + minApi;
            File targetDirectory = new File(librariesRoot, directoryName);
            File classesJar = new File(targetDirectory, "classes.jar");
            File classesDex = new File(targetDirectory, "classes.dex");

            if (!classesJar.isFile() || !classesDex.isFile()) {
                File staging = new File(librariesRoot,
                        directoryName + ".installing-" + Thread.currentThread().getId());
                deleteRecursively(staging);
                if (!staging.mkdirs()) {
                    throw new IOException("Cannot create staging directory for " + directoryName);
                }

                try {
                    if ("aar".equals(extension)) {
                        File archive = new File(staging, "classes.aar");
                        copyAsset(context, assetPath, archive);
                        unzipAar(archive, staging);
                        if (!archive.delete()) archive.deleteOnExit();
                    } else {
                        copyAsset(context, assetPath, new File(staging, "classes.jar"));
                    }

                    classesJar = new File(staging, "classes.jar");
                    if (!classesJar.isFile()) createEmptyJar(classesJar);
                    if ("aar".equals(extension)) {
                        writePackageName(staging, groupId);
                    }

                    if (targetDirectory.exists() && !deleteRecursively(targetDirectory)) {
                        throw new IOException("Cannot replace incomplete cached artifact " + directoryName);
                    }
                    if (!staging.renameTo(targetDirectory)) {
                        throw new IOException("Cannot move bundled artifact into the local cache: " + directoryName);
                    }
                } catch (Exception error) {
                    deleteRecursively(staging);
                    throw error;
                }
            }

            installed.add(new InstalledArtifact(groupId, artifactId, version, extension,
                    directoryName, targetDirectory, new File(targetDirectory, "classes.jar")));
        }

        if (!foundRoot) {
            throw new IOException("The APK bundle for " + systemId
                    + " does not contain its declared root " + expectedRootCoordinate);
        }

        compileArtifacts(installed, projectId, minApi);

        ArrayList<String> names = new ArrayList<>();
        ArrayList<Artifact> metadata = new ArrayList<>();
        for (InstalledArtifact item : installed) {
            names.add(item.directoryName);
            metadata.add(new Artifact(item.groupId, item.artifactId, item.version,
                    null, item.extension));
        }

        LocalLibrariesUtil.registerDependencyGroup(
                LocalLibrariesUtil.getLocalLibFile(projectId).getAbsolutePath(),
                expectedRootCoordinate, names, metadata);

        boolean rootRegistered = false;
        String expectedRootName = coordinateParts[0] + "-" + coordinateParts[1]
                + "-v" + coordinateParts[2] + "-api" + minApi;
        for (java.util.HashMap<String, Object> library : LocalLibrariesUtil.getLocalLibraries(projectId)) {
            if (expectedRootName.equals(library.get("name"))) {
                rootRegistered = true;
                break;
            }
        }
        if (!rootRegistered) {
            throw new IOException("Bundled files were prepared, but the project library manifest was not updated");
        }
    }

    private static void compileArtifacts(List<InstalledArtifact> artifacts,
                                         String projectId, int minApi) throws Exception {
        BuildSettings settings = new BuildSettings(projectId);
        ArrayList<Path> libraryJars = new ArrayList<>();
        File assetsDirectory = BuiltInLibraries.EXTRACTED_COMPILE_ASSETS_PATH;
        File lambdaStubs = new File(assetsDirectory, "core-lambda-stubs.jar");
        String androidJarPath = settings.getValue(
                BuildSettings.SETTING_ANDROID_JAR_PATH,
                new File(assetsDirectory, "android.jar").getAbsolutePath());
        File androidJar = new File(androidJarPath);

        if (!lambdaStubs.isFile()) {
            throw new IOException("The bundled core-lambda-stubs.jar is missing");
        }
        if (!androidJar.isFile()) {
            throw new IOException("The Android platform android.jar is missing: " + androidJar);
        }
        libraryJars.add(lambdaStubs.toPath());
        libraryJars.add(androidJar.toPath());

        ArrayList<Path> classpath = new ArrayList<>();
        String projectClasspath = settings.getValue(BuildSettings.SETTING_CLASSPATH, "");
        if (projectClasspath != null && !projectClasspath.trim().isEmpty()) {
            for (String entry : projectClasspath.split(":")) {
                if (entry == null || entry.trim().isEmpty()) continue;
                File file = new File(entry.trim());
                if (file.isFile()) classpath.add(file.toPath());
            }
        }

        for (InstalledArtifact item : artifacts) {
            if (!item.classesJar.isFile()) {
                throw new IOException("Bundled artifact has no classes.jar: " + item.directoryName);
            }
            classpath.add(item.classesJar.toPath());
        }

        for (InstalledArtifact item : artifacts) {
            File dex = new File(item.directory, "classes.dex");
            if (dex.isFile()) continue;

            ArrayList<Path> dependencyClasspath = new ArrayList<>(classpath);
            dependencyClasspath.remove(item.classesJar.toPath());

            File[] oldDexFiles = item.directory.listFiles(file ->
                    file.getName().matches("classes[0-9]*\\.dex"));
            if (oldDexFiles != null) {
                for (File oldDex : oldDexFiles) {
                    if (!oldDex.delete()) {
                        throw new IOException("Cannot replace stale DEX file: " + oldDex);
                    }
                }
            }

            D8.run(D8Command.builder()
                    .setIntermediate(true)
                    .setMode(CompilationMode.RELEASE)
                    .setMinApiLevel(minApi)
                    .addProgramFiles(item.classesJar.toPath())
                    .addLibraryFiles(libraryJars)
                    .addClasspathFiles(dependencyClasspath)
                    .setOutput(item.directory.toPath(), OutputMode.DexIndexed)
                    .build());

            if (!dex.isFile()) {
                throw new IOException("D8 did not produce classes.dex for " + item.directoryName);
            }
        }
    }

    private static String required(JSONObject item, String key) throws IOException {
        String value = item.optString(key, "");
        if (value.trim().isEmpty() || "null".equals(value)) {
            throw new IOException("Bundled dependency index is missing '" + key + "'");
        }
        return value;
    }

    private static byte[] readLimited(InputStream input, int maxBytes) throws IOException {
        java.io.ByteArrayOutputStream output = new java.io.ByteArrayOutputStream();
        byte[] buffer = new byte[8192];
        int total = 0;
        int count;
        while ((count = input.read(buffer)) != -1) {
            total += count;
            if (total > maxBytes) throw new IOException("Bundled dependency index is too large");
            output.write(buffer, 0, count);
        }
        return output.toByteArray();
    }

    private static void copyAsset(Context context, String assetPath, File destination) throws IOException {
        File parent = destination.getParentFile();
        if (parent == null || (!parent.exists() && !parent.mkdirs())) {
            throw new IOException("Cannot create destination directory for " + destination);
        }
        try (InputStream input = context.getAssets().open(assetPath);
             FileOutputStream output = new FileOutputStream(destination)) {
            byte[] buffer = new byte[8192];
            int count;
            long total = 0;
            while ((count = input.read(buffer)) != -1) {
                total += count;
                if (total > MAX_ASSET_BYTES) {
                    throw new IOException("Bundled artifact exceeds the safety limit: " + assetPath);
                }
                output.write(buffer, 0, count);
            }
            output.flush();
            output.getFD().sync();
        }
    }

    private static void unzipAar(File archive, File destination) throws IOException {
        Path root = destination.toPath().toAbsolutePath().normalize();
        try (ZipInputStream input = new ZipInputStream(Files.newInputStream(archive.toPath()))) {
            ZipEntry entry;
            byte[] buffer = new byte[8192];
            long total = 0;
            while ((entry = input.getNextEntry()) != null) {
                Path outputPath = root.resolve(entry.getName()).normalize();
                if (!outputPath.startsWith(root)) {
                    throw new IOException("Unsafe path in bundled AAR: " + entry.getName());
                }
                File output = outputPath.toFile();
                if (entry.isDirectory()) {
                    if (!output.isDirectory() && !output.mkdirs()) {
                        throw new IOException("Cannot create AAR directory: " + output);
                    }
                } else {
                    File parent = output.getParentFile();
                    if (parent == null || (!parent.exists() && !parent.mkdirs())) {
                        throw new IOException("Cannot create AAR extraction directory: " + output);
                    }
                    try (FileOutputStream stream = new FileOutputStream(output)) {
                        int count;
                        while ((count = input.read(buffer)) != -1) {
                            total += count;
                            if (total > 256L * 1024L * 1024L) {
                                throw new IOException("Bundled AAR expands beyond 256 MB");
                            }
                            stream.write(buffer, 0, count);
                        }
                    }
                }
                input.closeEntry();
            }
        }
    }

    private static void writePackageName(File directory, String fallback) throws IOException {
        File manifest = new File(directory, "AndroidManifest.xml");
        String packageName = fallback;
        if (manifest.isFile()) {
            String content = new String(Files.readAllBytes(manifest.toPath()), StandardCharsets.UTF_8);
            Matcher matcher = Pattern.compile("<manifest[^>]*\\bpackage\\s*=\\s*[\"']([^\"']+)[\"']",
                    Pattern.CASE_INSENSITIVE | Pattern.DOTALL).matcher(content);
            if (matcher.find()) packageName = matcher.group(1);
        }
        Files.write(new File(directory, "config").toPath(),
                packageName.getBytes(StandardCharsets.UTF_8));
    }

    private static void createEmptyJar(File file) throws IOException {
        try (JarOutputStream ignored = new JarOutputStream(new FileOutputStream(file))) {
            // Resource-only AARs still need an empty program JAR for the shared D8 pipeline.
        }
    }

    private static boolean deleteRecursively(File file) {
        if (!file.exists()) return true;
        if (file.isDirectory()) {
            File[] children = file.listFiles();
            if (children == null) return false;
            for (File child : children) {
                if (!deleteRecursively(child)) return false;
            }
        }
        return file.delete();
    }

    private static final class InstalledArtifact {
        final String groupId;
        final String artifactId;
        final String version;
        final String extension;
        final String directoryName;
        final File directory;
        final File classesJar;

        InstalledArtifact(String groupId, String artifactId, String version,
                          String extension, String directoryName,
                          File directory, File classesJar) {
            this.groupId = groupId;
            this.artifactId = artifactId;
            this.version = version;
            this.extension = extension;
            this.directoryName = directoryName;
            this.directory = directory;
            this.classesJar = classesJar;
        }
    }
}
