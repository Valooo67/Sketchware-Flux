package com.besome.sketch.editor.manage.library.designsystems;

import android.os.Handler;
import android.os.Looper;

import java.io.BufferedInputStream;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

import pro.sketchware.utility.FilePathUtil;
import pro.sketchware.utility.FileUtil;

/**
 * Downloads the Kotlin Compose compiler plug-in separately from the UI AARs.
 * It is activated only after a Compose library has been installed successfully.
 */
public final class ComposeCompilerPluginInstaller {
    public static final String KOTLIN_VERSION = "2.3.21";
    private static final String FILE_NAME = "compose-compiler-" + KOTLIN_VERSION + ".jar";
    private static final String DOWNLOAD_URL =
            "https://repo.maven.apache.org/maven2/org/jetbrains/kotlin/"
                    + "kotlin-compose-compiler-plugin/" + KOTLIN_VERSION + "/"
                    + "kotlin-compose-compiler-plugin-" + KOTLIN_VERSION + ".jar";
    private static final long MAX_BYTES = 20L * 1024L * 1024L;
    private static final Object CACHE_LOCK = new Object();

    public interface Callback {
        void onReady();
        void onError(Exception error);
    }

    private ComposeCompilerPluginInstaller() {
    }

    public static boolean isCurrentPluginFile(File file) {
        return file != null && FILE_NAME.equals(file.getName());
    }

    private static File getCachedFile() {
        // The compiler plugin is a host-side tool shared by all projects. Keep
        // one app-level cache so it is not duplicated inside/exported with projects.
        return new File(FileUtil.getExternalStorageDir()
                + "/.sketchware/cache/kotlin/" + FILE_NAME);
    }

    private static File getActiveFile(String projectId) {
        return new File(new FilePathUtil().getPathKotlinCompilerPlugins(projectId), FILE_NAME);
    }

    public static void ensureCached(String projectId, Callback callback) {
        ExecutorService executor = Executors.newSingleThreadExecutor();
        Handler main = new Handler(Looper.getMainLooper());
        executor.execute(() -> {
            Exception failure = null;
            try {
                synchronized (CACHE_LOCK) {
                File cached = getCachedFile();
                File parent = cached.getParentFile();
                if (parent == null || (!parent.exists() && !parent.mkdirs())) {
                    throw new java.io.IOException("Cannot create the project compiler-plugin cache");
                }

                if (!isValidJar(cached)) {
                    cached.delete();
                    File temporary = new File(parent, FILE_NAME + ".download");
                    HttpURLConnection connection = (HttpURLConnection) new URL(DOWNLOAD_URL).openConnection();
                    try {
                        connection.setRequestMethod("GET");
                        connection.setConnectTimeout(15000);
                        connection.setReadTimeout(30000);
                        connection.setInstanceFollowRedirects(true);
                        connection.setRequestProperty("User-Agent", "Sketchware-Flux");
                        int response = connection.getResponseCode();
                        if (response != HttpURLConnection.HTTP_OK) {
                            throw new java.io.IOException("Compiler plug-in download returned HTTP " + response);
                        }
                        long contentLength = connection.getContentLengthLong();
                        if (contentLength > MAX_BYTES) {
                            throw new java.io.IOException("Compiler plug-in is larger than the allowed limit");
                        }
                        long total = 0;
                        try (InputStream input = new BufferedInputStream(connection.getInputStream());
                             FileOutputStream output = new FileOutputStream(temporary)) {
                            byte[] buffer = new byte[8192];
                            int count;
                            while ((count = input.read(buffer)) != -1) {
                                total += count;
                                if (total > MAX_BYTES) {
                                    throw new java.io.IOException("Compiler plug-in download exceeded the size limit");
                                }
                                output.write(buffer, 0, count);
                            }
                            output.flush();
                            output.getFD().sync();
                        }
                        if (!isValidJar(temporary)) {
                            throw new java.io.IOException("Downloaded compiler plug-in is not a valid JAR");
                        }
                        if (!temporary.renameTo(cached)) {
                            throw new java.io.IOException("Cannot move compiler plug-in into the project cache");
                        }
                    } finally {
                        connection.disconnect();
                        temporary.delete();
                    }
                }
                }
            } catch (Exception error) {
                failure = error;
            }

            Exception result = failure;
            main.post(() -> {
                try {
                    if (result == null) callback.onReady();
                    else callback.onError(result);
                } finally {
                    executor.shutdown();
                }
            });
        });
    }

    public static boolean activate(String projectId) {
        File cached = getCachedFile(projectId);
        if (!isValidJar(cached)) return false;

        // Verify that the registrar is present in the app's DEX, not merely in
        // the downloaded JAR. ART cannot define JVM class files from URLClassLoader.
        String registrarClass = getRegistrarClassName(cached);
        if (registrarClass == null) return false;
        try {
            Class.forName(registrarClass, false,
                    ComposeCompilerPluginInstaller.class.getClassLoader());
        } catch (ClassNotFoundException | LinkageError unavailableOnArt) {
            return false;
        }

        File active = getActiveFile(projectId);
        File parent = active.getParentFile();
        if (parent == null || (!parent.exists() && !parent.mkdirs())) return false;
        File[] stalePlugins = parent.listFiles(file ->
                file.getName().startsWith("compose-compiler-")
                        && file.getName().endsWith(".jar")
                        && !FILE_NAME.equals(file.getName()));
        if (stalePlugins != null) {
            for (File stale : stalePlugins) {
                if (stale.isFile()) stale.delete();
            }
        }
        if (active.isFile() && isValidJar(active)) return true;

        File temporary = new File(parent, FILE_NAME + ".tmp");
        try (java.io.FileInputStream input = new java.io.FileInputStream(cached);
             FileOutputStream output = new FileOutputStream(temporary)) {
            byte[] buffer = new byte[8192];
            int count;
            while ((count = input.read(buffer)) != -1) output.write(buffer, 0, count);
            output.flush();
            output.getFD().sync();
        } catch (Exception e) {
            temporary.delete();
            return false;
        }
        if (active.exists() && !active.delete()) {
            temporary.delete();
            return false;
        }
        return temporary.renameTo(active);
    }

    public static void deactivate(String projectId) {
        File active = getActiveFile(projectId);
        File parent = active.getParentFile();
        if (parent == null || !parent.isDirectory()) return;
        File[] plugins = parent.listFiles(file ->
                file.getName().startsWith("compose-compiler-")
                        && (file.getName().endsWith(".jar") || file.getName().endsWith(".tmp")));
        if (plugins != null) {
            for (File plugin : plugins) {
                if (plugin.isFile()) plugin.delete();
            }
        }
    }

    private static String getRegistrarClassName(File file) {
        try (ZipFile zip = new ZipFile(file)) {
            ZipEntry service = zip.getEntry(
                    "META-INF/services/org.jetbrains.kotlin.compiler.plugin.CompilerPluginRegistrar");
            return service == null ? null : readRegistrarClassName(zip, service);
        } catch (Exception ignored) {
            return null;
        }
    }

    private static String readRegistrarClassName(ZipFile zip, ZipEntry service) throws Exception {
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(
                zip.getInputStream(service), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty() || line.startsWith("#")) continue;
                return line;
            }
        }
        return null;
    }

    private static boolean isValidJar(File file) {
        if (file == null || !file.isFile() || file.length() < 1024 || file.length() > MAX_BYTES) {
            return false;
        }
        boolean hasClass = false;
        boolean hasMetadata = false;
        try (ZipFile zip = new ZipFile(file)) {
            java.util.Enumeration<? extends ZipEntry> entries = zip.entries();
            while (entries.hasMoreElements()) {
                String name = entries.nextElement().getName();
                if (name.endsWith(".class")) hasClass = true;
                if (name.startsWith("META-INF/")) hasMetadata = true;
            }

            // The Kotlin compiler discovers this registrar through ServiceLoader.
            // On ART the descriptor is read from this JAR while the implementation
            // class is resolved from the app's pre-dexed parent classloader.
            ZipEntry registrarService = zip.getEntry(
                    "META-INF/services/org.jetbrains.kotlin.compiler.plugin.CompilerPluginRegistrar");
            if (registrarService == null || registrarService.getSize() <= 0) return false;

            String registrarClass = readRegistrarClassName(zip, registrarService);
            if (registrarClass == null) return false;
            String registrarEntry = registrarClass.replace('.', '/') + ".class";
            if (zip.getEntry(registrarEntry) == null) return false;
        } catch (Exception ignored) {
            return false;
        }
        return hasClass && hasMetadata;
    }
}
