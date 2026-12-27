package pro.sketchware.project;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;

import pro.sketchware.utility.FileUtil;

/**
 * Applies user-maintained files from .sketchware/data/<id>/overrides to the generated
 * Android project after Sketchware has created its default files.
 *
 * The directory mirrors the generated project layout:
 * overrides/build.gradle
 * overrides/app/build.gradle
 * overrides/app/src/main/java/...
 * overrides/app/src/main/res/...
 *
 * AndroidManifest.xml is intentionally excluded because it has its own validated,
 * persistent raw editor and source-generation integration.
 */
public final class ProjectBuildOverrides {
    private static final String OVERRIDE_FOLDER = "overrides";
    private static final String MANIFEST_PATH = "app/src/main/AndroidManifest.xml";

    private ProjectBuildOverrides() {
    }

    public static File getOverrideRoot(String projectId) {
        if (projectId == null || !projectId.matches("[A-Za-z0-9_-]+")) {
            throw new IllegalArgumentException("Invalid project id.");
        }
        return new File(FileUtil.getExternalStorageDir(),
                ".sketchware/data/" + projectId + File.separator + OVERRIDE_FOLDER);
    }

    /**
     * Copies the saved override tree into the generated Android project.
     * Existing generated files are atomically backed up while a replacement is installed.
     */
    public static void applyToGeneratedProject(String projectId, String generatedProjectPath)
            throws IOException {
        File sourceRoot = getOverrideRoot(projectId);
        if (!sourceRoot.isDirectory()) return;

        if (!isSafeEntry(sourceRoot, sourceRoot.getParentFile())) {
            throw new IOException("Build overrides root must not be a symbolic link.");
        }

        File destinationRoot = new File(generatedProjectPath);
        if (!destinationRoot.isDirectory() && !destinationRoot.mkdirs()) {
            throw new IOException("Could not create generated project directory: "
                    + destinationRoot.getAbsolutePath());
        }

        if (!isSafeEntry(destinationRoot, destinationRoot.getParentFile())) {
            throw new IOException("Generated Android project root must not be a symbolic link.");
        }

        File[] children = sourceRoot.listFiles();
        if (children == null) {
            throw new IOException("Could not read build overrides directory.");
        }
        for (File child : children) {
            applyEntry(child, new File(destinationRoot, child.getName()),
                    sourceRoot, destinationRoot);
        }
    }

    /**
     * Returns false for files that must not be copied from the generic override tree.
     * The Manifest has a dedicated editor, while README is documentation for the user.
     */
    static boolean isAllowedOverridePath(String relativePath) {
        if (relativePath == null || relativePath.isEmpty()) return false;
        String normalized = relativePath.replace('\\', '/');
        if (normalized.startsWith("/") || normalized.contains("../")
                || normalized.equals("..") || normalized.contains("/..")) {
            return false;
        }
        if (normalized.equalsIgnoreCase(MANIFEST_PATH)
                || normalized.equalsIgnoreCase("README.md")) {
            return false;
        }
        return true;
    }

    private static void applyEntry(File source, File destination,
                                   File sourceRoot, File destinationRoot) throws IOException {
        if (!isSafeEntry(source, sourceRoot)) {
            throw new IOException("Unsafe build override path: " + source.getAbsolutePath());
        }
        String relative = relativePath(source, sourceRoot);
        if (!isAllowedOverridePath(relative)) return;
        if (!isSafeEntry(destination, destinationRoot)) {
            throw new IOException("Build override destination is unsafe or leaves the generated project.");
        }

        if (source.isDirectory()) {
            if (destination.exists() && !destination.isDirectory()) {
                throw new IOException("A generated file conflicts with override directory: " + relative);
            }
            if (!destination.exists() && !destination.mkdirs()) {
                throw new IOException("Could not create override directory: " + relative);
            }
            File[] children = source.listFiles();
            if (children == null) {
                throw new IOException("Could not read override directory: " + relative);
            }
            for (File child : children) {
                applyEntry(child, new File(destination, child.getName()),
                        sourceRoot, destinationRoot);
            }
            return;
        }

        if (!source.isFile()) return;
        if (destination.exists() && destination.isDirectory()) {
            throw new IOException("A generated directory conflicts with override file: " + relative);
        }
        installFileAtomically(source, destination, destinationRoot);
    }

    private static void installFileAtomically(File source, File destination, File destinationRoot)
            throws IOException {
        File parent = destination.getParentFile();
        if (parent == null || (!parent.exists() && !parent.mkdirs())) {
            throw new IOException("Could not create destination folder for: " + destination.getName());
        }

        String token = Long.toHexString(System.nanoTime());
        File temporary = new File(parent, destination.getName() + ".flux-override-" + token);
        File backup = new File(parent, destination.getName() + ".flux-backup-" + token);
        boolean backedUp = false;

        try {
            copyFile(source, temporary);
            if (!isSafeEntry(temporary, destinationRoot)) {
                throw new IOException("Temporary override file leaves generated project.");
            }

            if (destination.exists()) {
                if (!destination.renameTo(backup)) {
                    throw new IOException("Could not preserve generated file: " + destination.getName());
                }
                backedUp = true;
            }

            if (!temporary.renameTo(destination)) {
                if (backedUp && !backup.renameTo(destination)) {
                    throw new IOException("Could not restore generated file: " + destination.getName());
                }
                backedUp = false;
                throw new IOException("Could not install override file: " + destination.getName());
            }
        } catch (IOException e) {
            if (backedUp && backup.exists() && !destination.exists()) {
                backup.renameTo(destination);
            }
            if (temporary.exists()) {
                try {
                    deleteRecursively(temporary, destinationRoot);
                } catch (IOException ignored) {
                    // Preserve the original installation error.
                }
            }
            throw e;
        }

        // Installation is committed. A stale backup is safe to leave behind if cleanup fails;
        // it must not cause the just-installed override to be rolled back.
        if (backedUp && backup.exists()) {
            try {
                deleteRecursively(backup, destinationRoot);
            } catch (IOException ignored) {
                // A subsequent build or manual inspection can clean up this backup.
            }
        }
    }

    private static void copyFile(File source, File destination) throws IOException {
        try (FileInputStream input = new FileInputStream(source);
             FileOutputStream output = new FileOutputStream(destination)) {
            byte[] buffer = new byte[16 * 1024];
            int count;
            while ((count = input.read(buffer)) != -1) {
                output.write(buffer, 0, count);
            }
            output.flush();
            output.getFD().sync();
        }
    }

    private static void deleteRecursively(File file, File root) throws IOException {
        if (file == null || !file.exists()) return;
        if (!isSafeEntry(file, root)) {
            throw new IOException("Refusing to delete an unsafe generated path.");
        }
        if (file.isDirectory()) {
            File[] children = file.listFiles();
            if (children != null) {
                for (File child : children) deleteRecursively(child, root);
            }
        }
        if (!file.delete()) {
            throw new IOException("Could not remove temporary file: " + file.getAbsolutePath());
        }
    }

    private static String relativePath(File file, File root) throws IOException {
        String base = root.getCanonicalPath();
        String path = file.getCanonicalPath();
        if (path.equals(base)) return "";
        if (!path.startsWith(base + File.separator)) {
            throw new IOException("Override path escapes its root.");
        }
        return path.substring(base.length() + 1);
    }

    private static boolean isSafeEntry(File file, File root) {
        try {
            String canonical = file.getCanonicalPath();
            String absolute = file.getAbsolutePath();
            String rootPath = root.getCanonicalPath();
            return canonical.equals(absolute)
                    && (canonical.equals(rootPath)
                    || canonical.startsWith(rootPath + File.separator));
        } catch (Exception e) {
            return false;
        }
    }

    private static boolean isInsideRoot(File file, File root) {
        try {
            String rootPath = root.getCanonicalPath();
            String path = file.getCanonicalPath();
            return path.equals(rootPath) || path.startsWith(rootPath + File.separator);
        } catch (Exception e) {
            return false;
        }
    }
}