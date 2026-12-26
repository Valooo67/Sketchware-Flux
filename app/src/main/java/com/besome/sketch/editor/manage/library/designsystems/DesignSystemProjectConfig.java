package com.besome.sketch.editor.manage.library.designsystems;

import org.json.JSONObject;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.OutputStreamWriter;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;

import pro.sketchware.utility.FileUtil;

/** Project-scoped feature switches for optional design-system libraries. */
public final class DesignSystemProjectConfig {
    public static final String MATERIAL3_EXPRESSIVE = "material3-expressive";
    public static final String COMPOSE_MATERIAL3 = "compose-material3";
    public static final String IBM_CARBON = "ibm-carbon";
    public static final String FLUENT_UI = "fluent-ui";
    public static final String CUPERTINO = "cupertino";
    public static final String LIQUID_GLASS = "liquid-glass";
    public static final String NEUMORPHISM = "neumorphism";
    public static final String NEO_BRUTALISM = "neo-brutalism";
    public static final String RETRO_SYNTHWAVE = "retro-synthwave";
    public static final String GLASSMORPHISM = "glassmorphism";
    public static final String FROSTED_GLASS = "frosted-glass";

    private static final String[] COMPOSE_SYSTEMS = {
            COMPOSE_MATERIAL3, FLUENT_UI, CUPERTINO, LIQUID_GLASS
    };

    private DesignSystemProjectConfig() {
    }

    private static File getConfigFile(String projectId) {
        return new File(FileUtil.getExternalStorageDir()
                + "/.sketchware/data/" + projectId + "/design_systems.json");
    }

    private static JSONObject read(String projectId) {
        File file = getConfigFile(projectId);
        if (!file.isFile()) {
            File backup = new File(file.getParentFile(), file.getName() + ".bak");
            if (backup.exists() && !backup.renameTo(file)) return null;
            if (!file.isFile()) return new JSONObject();
        }
        try (FileInputStream input = new FileInputStream(file);
             ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            byte[] buffer = new byte[4096];
            int count;
            int total = 0;
            while ((count = input.read(buffer)) != -1) {
                total += count;
                if (total > 64 * 1024) return null;
                output.write(buffer, 0, count);
            }
            return new JSONObject(new String(output.toByteArray(), StandardCharsets.UTF_8));
        } catch (Exception ignored) {
            // Do not silently replace a damaged configuration with an empty one.
            // Callers can treat null as a failed read and preserve the original file.
            return null;
        }
    }

    public static synchronized boolean isEnabled(String projectId, String id) {
        if (projectId == null || projectId.trim().isEmpty()) return false;
        JSONObject config = read(projectId);
        return config != null && config.optBoolean(id, false);
    }

    public static synchronized boolean hasAnyComposeSystem(String projectId) {
        if (projectId == null || projectId.trim().isEmpty()) return false;
        JSONObject config = read(projectId);
        if (config == null) return false;
        for (String id : COMPOSE_SYSTEMS) {
            if (config.optBoolean(id, false)) return true;
        }
        return false;
    }

    public static synchronized boolean setEnabled(String projectId, String id, boolean enabled) {
        if (projectId == null || projectId.trim().isEmpty()) return false;
        File target = getConfigFile(projectId);
        File parent = target.getParentFile();
        if (parent == null || (!parent.exists() && !parent.mkdirs())) return false;

        JSONObject config = read(projectId);
        if (config == null) return false;
        File backup = new File(parent, target.getName() + ".bak");
        File temporary = new File(parent, target.getName() + ".tmp");
        try {
            if (enabled) {
                config.put(id, true);
            } else {
                config.remove(id);
            }

            if (temporary.exists() && !temporary.delete()) return false;
            if (backup.exists() && !backup.delete()) return false;

            try (FileOutputStream output = new FileOutputStream(temporary);
                 OutputStreamWriter writer = new OutputStreamWriter(output, StandardCharsets.UTF_8)) {
                writer.write(config.toString(2));
                writer.flush();
                output.getFD().sync();
            }

            if (target.exists() && !target.renameTo(backup)) {
                temporary.delete();
                return false;
            }
            if (!temporary.renameTo(target)) {
                temporary.delete();
                if (backup.exists()) backup.renameTo(target);
                return false;
            }
            if (backup.exists()) backup.delete();
            return true;
        } catch (Exception e) {
            temporary.delete();
            if (backup.exists() && !target.exists()) backup.renameTo(target);
            return false;
        }
    }
}
