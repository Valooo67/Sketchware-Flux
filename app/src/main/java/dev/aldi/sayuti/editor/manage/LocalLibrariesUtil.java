package dev.aldi.sayuti.editor.manage;

import static pro.sketchware.utility.FileUtil.deleteFile;
import static pro.sketchware.utility.FileUtil.getExternalStorageDir;
import static pro.sketchware.utility.FileUtil.isExistFile;
import static pro.sketchware.utility.FileUtil.listDirAsFile;
import static pro.sketchware.utility.FileUtil.readFile;
import static pro.sketchware.utility.FileUtil.writeFile;

import com.google.gson.Gson;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;

import mod.hey.studios.util.Helper;
import org.cosmic.ide.dependency.resolver.api.Artifact;

public class LocalLibrariesUtil {
    private static final String localLibsPath = getExternalStorageDir().concat("/.sketchware/libs/local_libs/");

    public static List<LocalLibrary> getAllLocalLibraries() {
        ArrayList<File> localLibraryFiles = new ArrayList<>();
        listDirAsFile(localLibsPath, localLibraryFiles);
        localLibraryFiles.sort(new LocalLibrariesComparator());

        List<LocalLibrary> localLibraries = new LinkedList<>();
        for (File libraryFile : localLibraryFiles) {
            if (libraryFile.isDirectory()) {
                localLibraries.add(LocalLibrary.fromFile(libraryFile));
            }
        }

        return localLibraries;
    }

    public static ArrayList<HashMap<String, Object>> getLocalLibraries(String scId) {
        ArrayList<HashMap<String, Object>> libraries = readLocalLibraries(getLocalLibFile(scId));
        return libraries == null ? new ArrayList<>() : libraries;
    }

    /**
     * Returns null only when an existing manifest is malformed. Callers that
     * mutate dependency ownership must then leave it untouched rather than
     * silently rewriting it as an empty list.
     */
    private static ArrayList<HashMap<String, Object>> readLocalLibraries(File file) {
        if (!file.isFile()) return new ArrayList<>();
        String content = readFile(file.getAbsolutePath());
        if (content == null || content.trim().isEmpty()) return new ArrayList<>();
        try {
            ArrayList<HashMap<String, Object>> libraries =
                    new Gson().fromJson(content, Helper.TYPE_MAP_LIST);
            return libraries == null ? new ArrayList<>() : libraries;
        } catch (RuntimeException error) {
            return null;
        }
    }

    public static void deleteSelectedLocalLibraries(String scId, List<LocalLibrary> localLibraries, ArrayList<HashMap<String, Object>> projectUsedLibs) {
        localLibraries.removeIf(library -> {
            if (library.isSelected()) {
                String libraryName = library.getName();
                if (!isUsedByAnotherProject(scId, libraryName)) {
                    deleteFile(localLibsPath.concat(libraryName));
                }
                if (projectUsedLibs != null) {
                    int indexToRemove = -1;
                    for (int i = 0; i < projectUsedLibs.size(); i++) {
                        Map<String, Object> libraryMap = projectUsedLibs.get(i);
                        Object usedName = libraryMap.get("name");
                        if (usedName instanceof String && libraryName.equals(usedName)) {
                            indexToRemove = i;
                            break;
                        }
                    }
                    if (indexToRemove != -1) {
                        projectUsedLibs.remove(indexToRemove);
                    }
                }
                return true;
            }
            return false;
        });
        if (projectUsedLibs != null)
            rewriteLocalLibFile(scId, new Gson().toJson(projectUsedLibs));
    }

    /**
     * Local library files are shared on disk by every project. Removing a
     * project's reference must not delete an artifact another project still uses.
     * If another project's manifest is unreadable, keep the shared files as the
     * safe fallback.
     */
    private static boolean isUsedByAnotherProject(String currentScId, String libraryName) {
        File projectsDirectory = new File(getExternalStorageDir() + "/.sketchware/data");
        if (!projectsDirectory.exists()) return false;
        if (!projectsDirectory.isDirectory()) return true;
        File[] projects = projectsDirectory.listFiles();
        if (projects == null) return true;

        Gson gson = new Gson();
        for (File projectDirectory : projects) {
            if (!projectDirectory.isDirectory()
                    || projectDirectory.getName().equals(currentScId)) continue;

            File manifest = new File(projectDirectory, "local_library");
            if (!manifest.isFile()) continue;

            String content = readFile(manifest.getAbsolutePath());
            if (content == null || content.trim().isEmpty()) continue;
            try {
                ArrayList<HashMap<String, Object>> libraries =
                        gson.fromJson(content, Helper.TYPE_MAP_LIST);
                if (libraries == null) continue;
                for (HashMap<String, Object> library : libraries) {
                    if (library != null && libraryName.equals(library.get("name"))) return true;
                }
            } catch (RuntimeException unreadableManifest) {
                return true;
            }
        }
        return false;
    }

    public static File getLocalLibFile(String scId) {
        return new File(getExternalStorageDir().concat("/.sketchware/data/").concat(scId.concat("/local_library")));
    }

    public static void rewriteLocalLibFile(String scId, String newContent) {
        writeFile(getLocalLibFile(scId).getAbsolutePath(), newContent);
    }

    public static HashMap<String, Object> createLibraryMap(String name, String dependency) {
        String configPath = localLibsPath + name + "/config";
        String resPath = localLibsPath + name + "/res";
        String jarPath = localLibsPath + name + "/classes.jar";
        String dexPath = localLibsPath + name + "/classes.dex";
        String manifestPath = localLibsPath + name + "/AndroidManifest.xml";
        String pgRulesPath = localLibsPath + name + "/proguard.txt";
        String assetsPath = localLibsPath + name + "/assets";

        HashMap<String, Object> localLibrary = new HashMap<>();
        localLibrary.put("name", name);
        if (dependency != null) {
            localLibrary.put("dependency", dependency);
        }
        if (isExistFile(configPath)) {
            localLibrary.put("packageName", readFile(configPath));
        }
        if (isExistFile(resPath)) {
            localLibrary.put("resPath", resPath);
        }
        if (isExistFile(jarPath)) {
            localLibrary.put("jarPath", jarPath);
        }
        if (isExistFile(dexPath)) {
            localLibrary.put("dexPath", dexPath);
        }
        if (isExistFile(manifestPath)) {
            localLibrary.put("manifestPath", manifestPath);
        }
        if (isExistFile(pgRulesPath)) {
            localLibrary.put("pgRulesPath", pgRulesPath);
        }
        if (isExistFile(assetsPath)) {
            localLibrary.put("assetsPath", assetsPath);
        }
        return localLibrary;
    }
    /**
     * Registers the resolved artifacts of a root dependency while retaining
     * shared transitive artifacts for every enabled root that needs them.
     * Each physical artifact is represented only once in the project manifest,
     * so D8 does not receive duplicate copies of the same classes.dex.
     */
    public static void registerDependencyGroup(String localLibFile, String dependency,
                                                List<String> resolvedLibraryNames) {
        registerDependencyGroup(localLibFile, dependency, resolvedLibraryNames, null);
    }

    /**
     * Registers one root and its resolved artifacts. Coordinates are retained so
     * independently installed Compose libraries can share one compatible version
     * of each transitive artifact instead of shipping duplicate classes.dex files.
     */
    public static void registerDependencyGroup(String localLibFile, String dependency,
                                                List<String> resolvedLibraryNames,
                                                List<Artifact> resolvedArtifacts) {
        String content = readFile(localLibFile);
        ArrayList<HashMap<String, Object>> current =
                content == null || content.trim().isEmpty()
                        ? new ArrayList<>()
                        : new Gson().fromJson(content, Helper.TYPE_MAP_LIST);
        if (current == null) current = new ArrayList<>();

        LinkedHashMap<String, HashMap<String, Object>> byName = new LinkedHashMap<>();

        // Merge duplicate entries left by older versions of the dependency manager.
        for (HashMap<String, Object> library : current) {
            if (library == null) continue;
            Object value = library.get("name");
            if (!(value instanceof String)) continue;
            String name = value.toString();

            LinkedHashSet<String> owners = getDependencyOwners(library);
            if (owners.isEmpty()) library.put("manual", true);

            HashMap<String, Object> existing = byName.get(name);
            if (existing == null) {
                byName.put(name, library);
            } else {
                LinkedHashSet<String> merged = getDependencyOwners(existing);
                merged.addAll(owners);
                if (Boolean.TRUE.equals(library.get("manual"))
                        || Boolean.TRUE.equals(existing.get("manual"))) {
                    existing.put("manual", true);
                }
                setDependencyOwners(existing, merged);
                mergeArtifactMetadata(existing, library);
            }
        }

        // Reinstalling a root replaces its previous ownership.
        for (HashMap<String, Object> library : byName.values()) {
            LinkedHashSet<String> owners = getDependencyOwners(library);
            if (owners.remove(dependency)) setDependencyOwners(library, owners);
        }
        byName.values().removeIf(library ->
                getDependencyOwners(library).isEmpty()
                        && !Boolean.TRUE.equals(library.get("manual")));

        if (resolvedArtifacts == null || resolvedArtifacts.size() != resolvedLibraryNames.size()) {
            // Keep compatibility with callers that only provide directory names.
            for (String name : resolvedLibraryNames) {
                if (name == null || name.trim().isEmpty()) continue;
                HashMap<String, Object> library = byName.get(name);
                if (library == null) {
                    library = createLibraryMap(name, dependency);
                    byName.put(name, library);
                }
                LinkedHashSet<String> owners = getDependencyOwners(library);
                owners.add(dependency);
                setDependencyOwners(library, owners);
            }
        } else {
            for (int i = 0; i < resolvedArtifacts.size(); i++) {
                Artifact artifact = resolvedArtifacts.get(i);
                String name = resolvedLibraryNames.get(i);
                if (artifact == null || name == null || name.trim().isEmpty()) continue;

                HashMap<String, Object> candidate = byName.get(name);
                if (candidate == null) candidate = createLibraryMap(name, dependency);
                candidate.put("groupId", artifact.getGroupId());
                candidate.put("artifactId", artifact.getArtifactId());
                candidate.put("version", artifact.getVersion());

                String groupId = artifact.getGroupId();
                String artifactId = artifact.getArtifactId();
                String version = artifact.getVersion();

                ArrayList<HashMap<String, Object>> conflicts = new ArrayList<>();
                HashMap<String, Object> selected = candidate;
                String selectedName = name;
                String selectedVersion = version;
                String selectedGroupId = groupId;
                String selectedArtifactId = artifactId;

                for (Map.Entry<String, HashMap<String, Object>> entry : byName.entrySet()) {
                    HashMap<String, Object> existing = entry.getValue();
                    if (existing == candidate) continue;

                    String existingGroup = String.valueOf(existing.get("groupId"));
                    String existingArtifact = String.valueOf(existing.get("artifactId"));
                    String existingVersion = existing.get("version") == null
                            ? legacyArtifactVersion(entry.getKey())
                            : String.valueOf(existing.get("version"));
                    boolean sameComposeArtifactFamily =
                            isComposeGroup(groupId) && isComposeGroup(existingGroup);
                    boolean sameCoordinate = artifactId.equals(existingArtifact)
                            && (groupId.equals(existingGroup) || sameComposeArtifactFamily);
                    // Migrate entries created by the older artifactId-only cache naming.
                    if (!sameCoordinate && existing.get("groupId") == null) {
                        sameCoordinate = artifactId.equals(legacyArtifactId(entry.getKey()));
                    }
                    if (!sameCoordinate || existingVersion == null) continue;

                    conflicts.add(existing);
                    if (compareVersions(existingVersion, selectedVersion) > 0) {
                        selected = existing;
                        selectedName = entry.getKey();
                        selectedVersion = existingVersion;
                        selectedGroupId = existingGroup;
                        selectedArtifactId = existingArtifact;
                    }
                }

                // Merge every owner of every version into the selected version.
                // Start with the candidate so owners are retained even when an
                // already-installed higher version wins the conflict.
                LinkedHashSet<String> owners = getDependencyOwners(candidate);
                boolean manual = Boolean.TRUE.equals(candidate.get("manual"));
                for (HashMap<String, Object> conflict : conflicts) {
                    owners.addAll(getDependencyOwners(conflict));
                    manual |= Boolean.TRUE.equals(conflict.get("manual"));
                }
                owners.add(dependency);
                selected.put("groupId", "null".equals(selectedGroupId) ? groupId : selectedGroupId);
                selected.put("artifactId", selectedArtifactId);
                selected.put("version", selectedVersion);
                if (manual) selected.put("manual", true);
                setDependencyOwners(selected, owners);

                for (HashMap<String, Object> conflict : conflicts) {
                    byName.values().remove(conflict);
                }
                byName.values().remove(candidate);
                byName.put(selectedName, selected);
            }
        }

        writeFile(localLibFile, new Gson().toJson(new ArrayList<>(byName.values())));
    }

    private static boolean isComposeGroup(String groupId) {
        return groupId != null
                && (groupId.startsWith("androidx.compose.")
                    || groupId.startsWith("org.jetbrains.compose."));
    }

    private static String legacyArtifactId(String name) {
        int versionMarker = name.lastIndexOf("-v");
        int apiMarker = name.lastIndexOf("-api");
        if (versionMarker <= 0 || apiMarker <= versionMarker + 2) return null;
        String version = name.substring(versionMarker + 2, apiMarker);
        if (version.isEmpty() || !Character.isDigit(version.charAt(0))) return null;
        return name.substring(0, versionMarker);
    }

    private static String legacyArtifactVersion(String name) {
        int versionMarker = name.lastIndexOf("-v");
        int apiMarker = name.lastIndexOf("-api");
        if (versionMarker <= 0 || apiMarker <= versionMarker + 2) return null;
        String version = name.substring(versionMarker + 2, apiMarker);
        return !version.isEmpty() && Character.isDigit(version.charAt(0)) ? version : null;
    }

    private static void mergeArtifactMetadata(Map<String, Object> target,
                                              Map<String, Object> source) {
        for (String key : new String[]{"groupId", "artifactId", "version"}) {
            if (!target.containsKey(key) && source.containsKey(key)) {
                target.put(key, source.get(key));
            }
        }
    }

    /** Compares Maven-style numeric versions, including simple prerelease suffixes. */
    private static int compareVersions(String left, String right) {
        String[] a = left.replaceFirst("^[vV]", "").split("[._+\\-]");
        String[] b = right.replaceFirst("^[vV]", "").split("[._+\\-]");
        int length = Math.max(a.length, b.length);
        for (int i = 0; i < length; i++) {
            if (i >= a.length) return isNumeric(b[i]) ? -1 : 1;
            if (i >= b.length) return isNumeric(a[i]) ? 1 : -1;

            boolean numericA = isNumeric(a[i]);
            boolean numericB = isNumeric(b[i]);
            int comparison;
            if (numericA && numericB) {
                comparison = new java.math.BigInteger(a[i]).compareTo(new java.math.BigInteger(b[i]));
            } else if (numericA != numericB) {
                comparison = numericA ? 1 : -1;
            } else {
                comparison = a[i].compareToIgnoreCase(b[i]);
            }
            if (comparison != 0) return comparison;
        }
        return 0;
    }

    private static boolean isNumeric(String value) {
        if (value == null || value.isEmpty()) return false;
        for (int i = 0; i < value.length(); i++) {
            if (!Character.isDigit(value.charAt(i))) return false;
        }
        return true;
    }
    /**
     * Removes one root dependency without removing transitive artifacts that
     * are still referenced by another enabled root dependency.
     */
    public static void removeDependencyGroup(String scId, String dependency) {
        if (dependency == null || dependency.trim().isEmpty()) return;
        ArrayList<HashMap<String, Object>> libraries =
                readLocalLibraries(getLocalLibFile(scId));
        if (libraries == null) return;
        Iterator<HashMap<String, Object>> iterator = libraries.iterator();
        while (iterator.hasNext()) {
            HashMap<String, Object> library = iterator.next();
            LinkedHashSet<String> owners = getDependencyOwners(library);
            if (!owners.remove(dependency)) continue;

            if (owners.isEmpty()) {
                setDependencyOwners(library, owners);
                if (!Boolean.TRUE.equals(library.get("manual"))) {
                    iterator.remove();
                }
            } else {
                setDependencyOwners(library, owners);
            }
        }
        rewriteLocalLibFile(scId, new Gson().toJson(libraries));
    }

    private static LinkedHashSet<String> getDependencyOwners(Map<String, Object> library) {
        LinkedHashSet<String> owners = new LinkedHashSet<>();
        Object primary = library.get("dependency");
        if (primary instanceof String && !((String) primary).isEmpty()) {
            owners.add((String) primary);
        }
        Object values = library.get("dependencies");
        if (values instanceof Iterable<?>) {
            for (Object value : (Iterable<?>) values) {
                if (value instanceof String && !((String) value).isEmpty()) {
                    owners.add((String) value);
                }
            }
        }
        return owners;
    }

    private static void setDependencyOwners(Map<String, Object> library,
                                             LinkedHashSet<String> owners) {
        if (owners.isEmpty()) {
            library.remove("dependency");
            library.remove("dependencies");
            return;
        }
        ArrayList<String> values = new ArrayList<>(owners);
        library.put("dependency", values.get(0));
        library.put("dependencies", values);
    }

}
