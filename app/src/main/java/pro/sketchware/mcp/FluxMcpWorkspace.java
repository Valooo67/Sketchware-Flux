package pro.sketchware.mcp;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import pro.sketchware.utility.FileUtil;

/**
 * Restricted access to the real Sketchware project workspace.
 *
 * MCP paths are relative to .sketchware/data/<id>/files, not to a generated
 * Android Studio/Gradle project. Canonical-path checks keep every operation
 * inside this project's files directory and reject symlink escapes.
 */
public final class FluxMcpWorkspace {
    public static final int MAX_FILE_BYTES = 4 * 1024 * 1024;
    private static final int MAX_TREE_DEPTH = 10;
    private final String projectId;
    private final File projectRoot;
    private final File filesRoot;

    public FluxMcpWorkspace(String projectId) throws IOException {
        this(new File(FileUtil.getExternalStorageDir(),
                ".sketchware/data/" + validateProjectId(projectId)));
    }

    /** Package/test constructor: projectRoot is the .sketchware/data/<id> directory. */
    FluxMcpWorkspace(File projectRoot) throws IOException {
        this.projectRoot = projectRoot.getCanonicalFile();
        this.projectId = this.projectRoot.getName();
        File candidateFilesRoot = new File(this.projectRoot, "files").getAbsoluteFile();
        if (!candidateFilesRoot.getCanonicalFile().equals(candidateFilesRoot)) {
            throw new SecurityException("The Sketchware files root cannot be a symbolic link.");
        }
        this.filesRoot = candidateFilesRoot;
        if (!isInside(this.filesRoot, this.projectRoot)) {
            throw new SecurityException("The Sketchware files directory is outside the project.");
        }
        if (!filesRoot.exists() && !filesRoot.mkdirs()) {
            throw new IOException("Could not create the Sketchware project files directory.");
        }
        verifyCanonical(filesRoot);
    }

    private static String validateProjectId(String value) {
        if (value == null || !value.matches("[A-Za-z0-9_-]{1,64}")) {
            throw new IllegalArgumentException("Invalid Sketchware project ID.");
        }
        return value;
    }

    public String getProjectId() {
        return projectId;
    }

    public JsonObject projectInfo() {
        JsonObject result = new JsonObject();
        result.addProperty("projectId", projectId);
        result.addProperty("projectDataDirectory", ".sketchware/data/" + projectId);
        result.addProperty("editableFilesDirectory", "files");
        result.addProperty("pathScope", "All file paths are relative to the project's files directory.");
        result.addProperty("generatedAndroidProjectAvailable",
                new File(projectRoot.getParentFile().getParentFile(),
                        "mysc/" + projectId).isDirectory());
        JsonArray roots = new JsonArray();
        for (String name : new String[]{"java", "assets", "resource", "service",
                "broadcast", "native_src", "native_libs", "kt_plugins", "library"}) {
            File directory = new File(filesRoot, name);
            JsonObject entry = new JsonObject();
            entry.addProperty("name", name);
            entry.addProperty("exists", directory.isDirectory());
            roots.add(entry);
        }
        result.add("standardSketchwareDirectories", roots);
        return result;
    }

    public JsonArray tree(String relativePath, boolean recursive, int maxEntries) throws IOException {
        int limit = Math.max(1, Math.min(maxEntries, 500));
        File start = resolve(relativePath, true);
        if (!start.isDirectory()) throw new IOException("The requested path is not a directory.");
        JsonArray result = new JsonArray();
        appendTree(start, relativePath == null ? "" : relativePath,
                recursive, 0, limit, result);
        return result;
    }

    private void appendTree(File directory, String relative, boolean recursive,
                            int depth, int limit, JsonArray output) throws IOException {
        if (output.size() >= limit || depth > MAX_TREE_DEPTH) return;
        File[] children = directory.listFiles();
        if (children == null) throw new IOException("Could not list " + relative);
        Arrays.sort(children, Comparator
                .comparing((File file) -> !file.isDirectory())
                .thenComparing(file -> file.getName().toLowerCase(Locale.ROOT)));
        for (File child : children) {
            if (output.size() >= limit) break;
            verifyCanonical(child);
            String childPath = relative.isEmpty() ? child.getName() : relative + "/" + child.getName();
            JsonObject entry = new JsonObject();
            entry.addProperty("path", childPath);
            entry.addProperty("type", child.isDirectory() ? "directory" : "file");
            entry.addProperty("sizeBytes", child.isFile() ? child.length() : 0L);
            entry.addProperty("modifiedAt", child.lastModified());
            output.add(entry);
            if (recursive && child.isDirectory()) {
                appendTree(child, childPath, true, depth + 1, limit, output);
            }
        }
    }

    public String readFile(String path, String encoding) throws IOException {
        File file = resolve(path, false);
        if (!file.isFile()) throw new IOException("The requested path is not a file.");
        if (file.length() > MAX_FILE_BYTES) {
            throw new IOException("File is larger than the 4 MiB MCP read limit.");
        }
        byte[] bytes = readBytes(file);
        if ("base64".equalsIgnoreCase(encoding)) {
            return Base64.getEncoder().encodeToString(bytes);
        }
        if (containsZeroByte(bytes)) {
            throw new IOException("This is a binary file. Read it with encoding=base64.");
        }
        try {
            return StandardCharsets.UTF_8.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(ByteBuffer.wrap(bytes)).toString();
        } catch (CharacterCodingException e) {
            throw new IOException("The file is not valid UTF-8. Read it with encoding=base64.", e);
        }
    }

    public JsonObject writeFile(String path, String content, String encoding,
                                boolean overwrite, boolean createOnly) throws IOException {
        if (content == null) throw new IllegalArgumentException("File content is required.");
        File destination = resolve(path, false);
        if (destination.isDirectory()) throw new IOException("A directory cannot be replaced by a file.");
        if (destination.exists() && (createOnly || !overwrite)) {
            throw new IOException("The destination already exists. Set overwrite=true to replace it.");
        }

        byte[] bytes;
        if ("base64".equalsIgnoreCase(encoding)) {
            try {
                bytes = Base64.getDecoder().decode(content);
            } catch (IllegalArgumentException e) {
                throw new IllegalArgumentException("The content is not valid Base64.", e);
            }
        } else {
            bytes = content.getBytes(StandardCharsets.UTF_8);
        }
        if (bytes.length > MAX_FILE_BYTES) {
            throw new IOException("The 4 MiB MCP write limit was exceeded.");
        }

        String normalized = normalizePath(path);
        if ("AndroidManifest.xml".equals(normalized)) {
            if ("base64".equalsIgnoreCase(encoding)) {
                throw new IOException("AndroidManifest.xml must be written as UTF-8 XML, not Base64.");
            }
            String manifestError = ManifestValidation.validate(content);
            if (manifestError != null) {
                throw new IOException("Manifest validation failed: " + manifestError);
            }
        }

        File parent = destination.getParentFile();
        if (parent == null || (!parent.exists() && !parent.mkdirs())) {
            throw new IOException("Could not create the destination directory.");
        }
        verifyCanonical(parent);
        destination = resolve(path, false);

        File temporary = new File(parent, ".flux-mcp-" + UUID.randomUUID() + ".tmp");
        File backup = new File(parent, ".flux-mcp-" + UUID.randomUUID() + ".bak");
        boolean backedUp = false;
        boolean installed = false;
        try {
            try (FileOutputStream stream = new FileOutputStream(temporary)) {
                stream.write(bytes);
                stream.getFD().sync();
            }
            verifyCanonical(temporary);
            if (destination.exists()) {
                if (!destination.renameTo(backup)) {
                    throw new IOException("Could not preserve the previous file.");
                }
                backedUp = true;
            }
            if (!temporary.renameTo(destination)) {
                if (backedUp && !backup.renameTo(destination)) {
                    throw new IOException("Could not install the new file or restore the previous file. Backup preserved at "
                            + backup.getAbsolutePath());
                }
                backedUp = false;
                throw new IOException("Could not install the new file.");
            }
            installed = true;
        } finally {
            if (temporary.exists()) temporary.delete();
            // Never delete the only remaining copy if rollback itself failed.
            if (installed && backup.exists()) backup.delete();
        }

        JsonObject result = new JsonObject();
        result.addProperty("path", normalized);
        result.addProperty("sizeBytes", bytes.length);
        result.addProperty("encoding", "base64".equalsIgnoreCase(encoding) ? "base64" : "utf8");
        result.addProperty("overwritten", backedUp);
        return result;
    }

    public JsonObject createDirectory(String path) throws IOException {
        File directory = resolve(path, false);
        if (directory.exists()) throw new IOException("The destination already exists.");
        File parent = directory.getParentFile();
        if (parent == null || (!parent.exists() && !parent.mkdirs())) {
            throw new IOException("Could not create the parent directory.");
        }
        verifyCanonical(parent);
        directory = resolve(path, false);
        if (!directory.mkdir()) throw new IOException("Could not create the directory.");
        verifyCanonical(directory);
        JsonObject result = new JsonObject();
        result.addProperty("path", normalizePath(path));
        result.addProperty("created", true);
        return result;
    }

    public JsonObject delete(String path, boolean recursive) throws IOException {
        File target = resolve(path, false);
        if (!target.exists()) throw new IOException("The requested path does not exist.");
        if (target.isDirectory() && !recursive) {
            File[] children = target.listFiles();
            if (children != null && children.length != 0) {
                throw new IOException("Directory is not empty. Set recursive=true to delete its contents.");
            }
        }
        deleteRecursively(target);
        JsonObject result = new JsonObject();
        result.addProperty("path", normalizePath(path));
        result.addProperty("deleted", true);
        return result;
    }

    private void deleteRecursively(File target) throws IOException {
        verifyCanonical(target);
        if (target.isDirectory()) {
            File[] children = target.listFiles();
            if (children == null) throw new IOException("Could not list directory before deletion.");
            for (File child : children) deleteRecursively(child);
        }
        if (!target.delete()) throw new IOException("Could not delete " + target.getName());
    }

    public JsonObject move(String from, String to) throws IOException {
        File source = resolve(from, false);
        if (!source.exists()) throw new IOException("The source path does not exist.");
        File destination = resolve(to, false);
        if (destination.exists()) throw new IOException("The destination already exists.");
        if (source.isDirectory() && isInside(destination, source)) {
            throw new IOException("A directory cannot be moved into itself.");
        }
        File parent = destination.getParentFile();
        if (parent == null || (!parent.exists() && !parent.mkdirs())) {
            throw new IOException("Could not create the destination directory.");
        }
        verifyCanonical(parent);
        destination = resolve(to, false);
        if (!source.renameTo(destination)) {
            throw new IOException("Could not move the file. Source and destination must be on the same storage volume.");
        }
        JsonObject result = new JsonObject();
        result.addProperty("from", normalizePath(from));
        result.addProperty("to", normalizePath(to));
        result.addProperty("moved", true);
        return result;
    }

    public JsonArray search(String query, boolean includeContents, int maxResults) throws IOException {
        if (query == null || query.trim().isEmpty()) {
            throw new IllegalArgumentException("Search query is required.");
        }
        int limit = Math.max(1, Math.min(maxResults, 150));
        String needle = query.toLowerCase(Locale.ROOT);
        JsonArray results = new JsonArray();
        searchDirectory(filesRoot, "", needle, includeContents, limit, 0, results);
        return results;
    }

    private void searchDirectory(File directory, String relative, String query,
                                 boolean includeContents, int limit, int depth,
                                 JsonArray results) throws IOException {
        if (results.size() >= limit || depth > MAX_TREE_DEPTH) return;
        File[] children = directory.listFiles();
        if (children == null) throw new IOException("Could not read the project directory.");
        Arrays.sort(children, Comparator.comparing(file -> file.getName().toLowerCase(Locale.ROOT)));
        for (File child : children) {
            if (results.size() >= limit) return;
            verifyCanonical(child);
            String path = relative.isEmpty() ? child.getName() : relative + "/" + child.getName();
            boolean nameMatch = child.getName().toLowerCase(Locale.ROOT).contains(query);
            String matchedLine = null;
            if (!nameMatch && includeContents && child.isFile() && child.length() <= 512 * 1024) {
                byte[] bytes = readBytes(child);
                if (!containsZeroByte(bytes)) {
                    String text = new String(bytes, StandardCharsets.UTF_8);
                    int index = text.toLowerCase(Locale.ROOT).indexOf(query);
                    if (index >= 0) {
                        int start = Math.max(0, text.lastIndexOf('\n', index));
                        int end = text.indexOf('\n', index);
                        if (end < 0) end = Math.min(text.length(), index + 240);
                        matchedLine = text.substring(start, Math.min(end, start + 300)).trim();
                    }
                }
            }
            if (nameMatch || matchedLine != null) {
                JsonObject item = new JsonObject();
                item.addProperty("path", path);
                item.addProperty("match", nameMatch ? "name" : "contents");
                if (matchedLine != null) item.addProperty("excerpt", matchedLine);
                results.add(item);
            }
            if (child.isDirectory()) {
                searchDirectory(child, path, query, includeContents, limit, depth + 1, results);
            }
        }
    }

    private File resolve(String relativePath, boolean allowRoot) throws IOException {
        String normalized = normalizePath(relativePath);
        if (normalized.isEmpty()) {
            if (allowRoot) return filesRoot;
            throw new IllegalArgumentException("A project file path is required.");
        }
        File file = new File(filesRoot, normalized).getCanonicalFile();
        if (!isInside(file, filesRoot) || file.equals(filesRoot)) {
            throw new SecurityException("Path escapes the Sketchware project files directory.");
        }
        verifyCanonical(file);
        return file;
    }

    private static String normalizePath(String path) {
        if (path == null || path.trim().isEmpty()) return "";
        String value = path.trim();
        if (value.startsWith("/") || value.startsWith("\\")
                || value.contains("\\") || value.contains(":")
                || value.indexOf('\0') >= 0) {
            throw new IllegalArgumentException("Use a relative project path with forward slashes only.");
        }
        String[] parts = value.split("/", -1);
        for (String part : parts) {
            if (part.isEmpty() || ".".equals(part) || "..".equals(part)) {
                throw new IllegalArgumentException("Empty, dot, and parent path segments are not allowed.");
            }
        }
        return String.join("/", parts);
    }

    private void verifyCanonical(File file) throws IOException {
        File canonical = file.getCanonicalFile();
        File absolute = file.getAbsoluteFile();
        if (!canonical.equals(absolute) || !isInside(canonical, filesRoot)) {
            throw new SecurityException("Symlinks and paths outside this project are not allowed.");
        }
    }

    private static boolean isInside(File child, File parent) throws IOException {
        String root = parent.getCanonicalPath();
        String path = child.getCanonicalPath();
        return path.equals(root) || path.startsWith(root + File.separator);
    }

    private static byte[] readBytes(File file) throws IOException {
        try (FileInputStream input = new FileInputStream(file);
             ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            byte[] buffer = new byte[16 * 1024];
            int count;
            while ((count = input.read(buffer)) != -1) {
                if (output.size() + count > MAX_FILE_BYTES) {
                    throw new IOException("File is larger than the 4 MiB MCP limit.");
                }
                output.write(buffer, 0, count);
            }
            return output.toByteArray();
        }
    }

    private static boolean containsZeroByte(byte[] bytes) {
        for (byte value : bytes) if (value == 0) return true;
        return false;
    }

    private static final class ManifestValidation {
        static String validate(String xml) {
            return pro.sketchware.project.ManifestOverrideManager.validate(xml);
        }
    }
}
