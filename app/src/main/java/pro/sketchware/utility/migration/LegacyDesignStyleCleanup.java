package pro.sketchware.utility.migration;

import android.util.Log;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.regex.Pattern;

import pro.sketchware.utility.FilePathUtil;
import dev.aldi.sayuti.editor.manage.LocalLibrariesUtil;

/**
 * Removes stale project-level references created by the retired optional Flux
 * design packs. It deliberately targets only Flux-owned style namespaces and
 * leaves Android, AppCompat and Material Components resources untouched.
 */
public final class LegacyDesignStyleCleanup {
    private static final String TAG = "LegacyDesignCleanup";
    private static final Pattern STYLE_ATTRIBUTE = Pattern.compile(
            "\\s+[A-Za-z0-9_:.-]+\\s*=\\s*([\"'])@style/(?:Widget|TextAppearance)\\.Flux[^\"']*\\1");
    private static final Pattern THEME_ATTRIBUTE = Pattern.compile(
            "\\s+android:theme\\s*=\\s*([\"'])@style/Theme\\.Flux[^\"']*\\1");
    private static final Pattern FLUX_STYLE_BLOCK = Pattern.compile(
            "(?s)\\s*<style\\b(?=[^>]*\\bname\\s*=\\s*[\"'](?:Widget|TextAppearance)\\.Flux[^\"']*[\"'])[^>]*>.*?</style>");
    private static final Pattern FLUX_STYLE_PARENT = Pattern.compile(
            "\\s+parent\\s*=\\s*([\"'])@style/(?:Widget|TextAppearance)\\.Flux[^\"']*\\1");
    private static final Pattern FLUX_STYLE_ITEM = Pattern.compile(
            "(?s)\\s*<item\\b[^>]*>\\s*@style/(?:Widget|TextAppearance)\\.Flux[^<]*</item>");

    private LegacyDesignStyleCleanup() {
    }

    public static void clean(String projectId) {
        if (projectId == null || projectId.trim().isEmpty()) return;
        try {
            File resourceRoot = new File(new FilePathUtil().getPathResource(projectId));
            File projectRoot = resourceRoot.getParentFile() == null
                    ? null : resourceRoot.getParentFile().getParentFile();
            if (projectRoot != null) {
                File config = new File(projectRoot, "design_systems.json");
                if (config.isFile() && !config.delete()) {
                    Log.w(TAG, "Could not remove retired design-system config for " + projectId);
                }
            }

            // Remove only the retired packs' project-level dependency ownership.
            // Shared artifacts remain in the common cache and other projects are untouched.
            for (String dependency : new String[] {
                    "com.google.android.material:material:1.14.0",
                    "androidx.compose.material3:material3-android:1.4.0",
                    "io.github.compose-fluent:fluent-android:v0.1.0",
                    "io.github.alexzhirkevich:cupertino-android:0.1.0-alpha04",
                    "io.github.kyant0:backdrop-android:2.0.0",
                    "com.github.Dimezis:BlurView:version-4.0.0"
            }) {
                try {
                    LocalLibrariesUtil.removeDependencyGroup(projectId, dependency);
                } catch (RuntimeException error) {
                    Log.w(TAG, "Could not remove retired dependency " + dependency, error);
                }
            }

            if (resourceRoot.isDirectory()) cleanDirectory(resourceRoot);
        } catch (Exception error) {
            // Cleanup is best-effort. Never make an otherwise valid project unbuildable.
            Log.w(TAG, "Could not clean stale Flux design styles for " + projectId, error);
        }
    }

    private static void cleanDirectory(File directory) throws IOException {
        File[] children = directory.listFiles();
        if (children == null) return;
        for (File child : children) {
            if (child.isDirectory()) {
                cleanDirectory(child);
            } else if (child.isFile() && child.getName().toLowerCase(java.util.Locale.ROOT).endsWith(".xml")) {
                cleanXml(child);
            }
        }
    }

    private static void cleanXml(File file) throws IOException {
        long length = file.length();
        if (length <= 0 || length > 1024L * 1024L) return;
        byte[] bytes;
        try (FileInputStream input = new FileInputStream(file)) {
            bytes = new byte[(int) length];
            int offset = 0;
            while (offset < bytes.length) {
                int count = input.read(bytes, offset, bytes.length - offset);
                if (count < 0) break;
                offset += count;
            }
            if (offset != bytes.length) return;
        }
        String original = new String(bytes, StandardCharsets.UTF_8);
        if (!original.contains("Widget.Flux") && !original.contains("TextAppearance.Flux")
                && !original.contains("Theme.Flux")) return;

        String cleaned = FLUX_STYLE_BLOCK.matcher(original).replaceAll("");
        cleaned = STYLE_ATTRIBUTE.matcher(cleaned).replaceAll("");
        cleaned = THEME_ATTRIBUTE.matcher(cleaned).replaceAll("");
        cleaned = FLUX_STYLE_PARENT.matcher(cleaned).replaceAll("");
        cleaned = FLUX_STYLE_ITEM.matcher(cleaned).replaceAll("");
        if (cleaned.equals(original)) return;

        File temporary = new File(file.getParentFile(), file.getName() + ".flux-clean.tmp");
        try (FileOutputStream output = new FileOutputStream(temporary)) {
            output.write(cleaned.getBytes(StandardCharsets.UTF_8));
            output.flush();
            output.getFD().sync();
        }
        if (!temporary.renameTo(file)) {
            if (file.delete() && temporary.renameTo(file)) return;
            temporary.delete();
            throw new IOException("Could not replace " + file.getAbsolutePath());
        }
    }
}
