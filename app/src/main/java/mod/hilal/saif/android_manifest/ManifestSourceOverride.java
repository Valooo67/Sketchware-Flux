package mod.hilal.saif.android_manifest;

import java.io.File;

import pro.sketchware.utility.FileUtil;

/**
 * Stores an optional, project-scoped full AndroidManifest.xml source override.
 * The generated manifest remains the default until the user explicitly edits it.
 */
public final class ManifestSourceOverride {
    private static final String FILE_NAME = "AndroidManifest.override.xml";

    private ManifestSourceOverride() {
    }

    public static File getFile(String projectId) {
        if (projectId == null || !projectId.matches("[A-Za-z0-9_-]+")) {
            throw new IllegalArgumentException("Invalid project id");
        }
        String relativePath = ".sketchware/data/" + projectId
                + "/Injection/androidmanifest/" + FILE_NAME;
        return new File(FileUtil.getExternalStorageDir(), relativePath);
    }

    public static boolean hasOverride(String projectId) {
        String source = read(projectId);
        return source != null && !source.trim().isEmpty();
    }

    /**
     * Returns null when no usable custom manifest is present.
     */
    public static String read(String projectId) {
        if (projectId == null || !projectId.matches("[A-Za-z0-9_-]+")) return null;
        File file = getFile(projectId);
        if (!file.isFile() || file.length() == 0L) return null;
        String source = FileUtil.readFile(file.getAbsolutePath());
        return source == null || source.trim().isEmpty() ? null : source;
    }

    /**
     * Seeds the editable file once from the currently generated manifest.
     * Existing user edits are never overwritten.
     */
    public static boolean createIfMissing(String projectId, String generatedSource) {
        if (generatedSource == null || generatedSource.trim().isEmpty()) return false;
        File file = getFile(projectId);
        if (file.isFile() && file.length() > 0L) return true;

        File parent = file.getParentFile();
        if (parent == null || (!parent.exists() && !parent.mkdirs())) return false;

        FileUtil.writeFile(file.getAbsolutePath(), generatedSource);
        if (!file.isFile() || file.length() == 0L) return false;

        String saved = FileUtil.readFile(file.getAbsolutePath());
        return generatedSource.equals(saved);
    }

    public static boolean delete(String projectId) {
        File file = getFile(projectId);
        return !file.exists() || file.delete();
    }
}
