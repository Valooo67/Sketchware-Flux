package pro.sketchware.nativebuild;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * Inspects Android shared libraries before they are copied into an APK.
 *
 * Android expects native libraries under jni/<abi>/lib*.so. A file extension
 * alone is not enough: the ELF class and e_machine fields must agree with the
 * ABI directory or the APK can fail to install or load on the target device.
 */
public final class NativeLibraryInspector {
    public static final List<String> SUPPORTED_ABIS = Collections.unmodifiableList(Arrays.asList(
            "armeabi", "armeabi-v7a", "arm64-v8a", "x86", "x86_64"
    ));

    private static final int EM_386 = 3;
    private static final int EM_ARM = 40;
    private static final int EM_X86_64 = 62;
    private static final int EM_AARCH64 = 183;

    private NativeLibraryInspector() {
    }

    public static boolean isSupportedAbi(String abi) {
        return abi != null && SUPPORTED_ABIS.contains(abi);
    }

    public static void ensureAbiDirectories(File root) throws IOException {
        if (!root.exists() && !root.mkdirs()) {
            throw new IOException("Cannot create native library directory: " + root.getAbsolutePath());
        }
        if (!root.isDirectory()) {
            throw new IOException("Native library path is not a directory: " + root.getAbsolutePath());
        }
        for (String abi : SUPPORTED_ABIS) {
            File directory = new File(root, abi);
            if (!directory.exists() && !directory.mkdirs()) {
                throw new IOException("Cannot create ABI directory: " + directory.getAbsolutePath());
            }
            if (!directory.isDirectory()) {
                throw new IOException("ABI path is not a directory: " + directory.getAbsolutePath());
            }
        }
    }

    public static LibraryInfo inspect(File file) throws IOException {
        if (file == null || !file.isFile()) {
            throw new IOException("Native library does not exist or is not a file.");
        }
        String name = file.getName();
        if (!name.startsWith("lib") || !name.endsWith(".so")) {
            throw new IOException("Android shared-library filename must use the lib*.so form: " + name);
        }
        if (file.length() < 16) {
            throw new IOException("File is too small to contain an ELF identification header: " + name);
        }

        byte[] identification = new byte[16];
        try (FileInputStream input = new FileInputStream(file)) {
            int offset = 0;
            while (offset < identification.length) {
                int count = input.read(identification, offset, identification.length - offset);
                if (count < 0) break;
                offset += count;
            }
            if (offset != identification.length) {
                throw new IOException("Incomplete ELF identification header: " + name);
            }
        }

        if ((identification[0] & 0xff) != 0x7f || identification[1] != 'E'
                || identification[2] != 'L' || identification[3] != 'F') {
            throw new IOException("Not an ELF shared library: " + name);
        }

        int elfClass = identification[4] & 0xff;
        if (elfClass != 1 && elfClass != 2) {
            throw new IOException("Unsupported ELF class in " + name + ": " + elfClass);
        }

        int dataEncoding = identification[5] & 0xff;
        if (dataEncoding != 1) {
            throw new IOException("Android native libraries must use little-endian ELF encoding: " + name);
        }
        if ((identification[6] & 0xff) != 1) {
            throw new IOException("Unsupported ELF identification version in " + name);
        }

        int requiredHeaderSize = elfClass == 1 ? 52 : 64;
        if (file.length() < requiredHeaderSize) {
            throw new IOException("Truncated ELF header in " + name
                    + ": expected at least " + requiredHeaderSize + " bytes.");
        }

        byte[] header = new byte[requiredHeaderSize];
        try (FileInputStream input = new FileInputStream(file)) {
            int offset = 0;
            while (offset < header.length) {
                int count = input.read(header, offset, header.length - offset);
                if (count < 0) break;
                offset += count;
            }
            if (offset != header.length) {
                throw new IOException("Incomplete ELF header: " + name);
            }
        }

        ByteBuffer fields = ByteBuffer.wrap(header).order(ByteOrder.LITTLE_ENDIAN);
        int objectType = fields.getShort(16) & 0xffff;
        if (objectType != 3) {
            throw new IOException("ELF file is not a shared object (ET_DYN): " + name);
        }

        int machine = fields.getShort(18) & 0xffff;
        long elfVersion = fields.getInt(20) & 0xffffffffL;
        if (elfVersion != 1) {
            throw new IOException("Unsupported ELF header version in " + name);
        }

        int declaredHeaderSize = fields.getShort(elfClass == 1 ? 40 : 52) & 0xffff;
        if (declaredHeaderSize < requiredHeaderSize) {
            throw new IOException("Invalid ELF header size in " + name + ": " + declaredHeaderSize);
        }
        return new LibraryInfo(file, elfClass, machine, file.length());
    }

    public static boolean isCompatibleWithAbi(LibraryInfo library, String abi) {
        if (library == null || abi == null) return false;
        switch (abi) {
            case "armeabi":
            case "armeabi-v7a":
                return library.elfClass == 1 && library.machine == EM_ARM;
            case "arm64-v8a":
                return library.elfClass == 2 && library.machine == EM_AARCH64;
            case "x86":
                return library.elfClass == 1 && library.machine == EM_386;
            case "x86_64":
                return library.elfClass == 2 && library.machine == EM_X86_64;
            default:
                return false;
        }
    }

    public static Inspection inspectDirectory(File root) {
        List<LibraryInfo> libraries = new ArrayList<>();
        List<String> errors = new ArrayList<>();
        if (root == null || !root.exists()) {
            return new Inspection(libraries, errors);
        }
        if (!root.isDirectory()) {
            errors.add("Native library path is not a directory: " + root.getAbsolutePath());
            return new Inspection(libraries, errors);
        }

        File[] children = root.listFiles();
        if (children == null) {
            errors.add("Cannot read native library directory: " + root.getAbsolutePath());
            return new Inspection(libraries, errors);
        }

        for (File child : children) {
            if (!child.isDirectory()) {
                if (child.getName().toLowerCase(Locale.ROOT).endsWith(".so")) {
                    errors.add("Library is outside an ABI folder: " + child.getAbsolutePath());
                }
                continue;
            }

            File[] files = child.listFiles();
            if (files == null) {
                errors.add("Cannot read ABI folder: " + child.getAbsolutePath());
                continue;
            }

            boolean containsSharedLibrary = false;
            for (File file : files) {
                if (file.isDirectory() || !file.getName().toLowerCase(Locale.ROOT).endsWith(".so")) {
                    continue;
                }
                containsSharedLibrary = true;
                if (!isSupportedAbi(child.getName())) {
                    errors.add("Unsupported ABI folder '" + child.getName() + "' contains " + file.getName());
                    continue;
                }
                try {
                    LibraryInfo info = inspect(file);
                    if (!isCompatibleWithAbi(info, child.getName())) {
                        errors.add(file.getName() + " is " + info.getArchitecture()
                                + " but is stored under " + child.getName());
                    } else {
                        libraries.add(info);
                    }
                } catch (IOException e) {
                    errors.add(e.getMessage());
                }
            }

            if (containsSharedLibrary && !isSupportedAbi(child.getName())) {
                // The per-file error above is intentionally retained so every invalid input is visible.
            }
        }
        return new Inspection(libraries, errors);
    }

    public static final class LibraryInfo {
        private final File file;
        private final int elfClass;
        private final int machine;
        private final long sizeBytes;

        private LibraryInfo(File file, int elfClass, int machine, long sizeBytes) {
            this.file = file;
            this.elfClass = elfClass;
            this.machine = machine;
            this.sizeBytes = sizeBytes;
        }

        public File getFile() {
            return file;
        }

        public int getElfClass() {
            return elfClass;
        }

        public int getMachine() {
            return machine;
        }

        public long getSizeBytes() {
            return sizeBytes;
        }

        public String getArchitecture() {
            switch (machine) {
                case EM_ARM:
                    return elfClass == 2 ? "ARM64" : "ARM32";
                case EM_AARCH64:
                    return "AArch64";
                case EM_386:
                    return "x86";
                case EM_X86_64:
                    return "x86_64";
                default:
                    return "ELF" + (elfClass == 2 ? "64" : "32") + " machine " + machine;
            }
        }
    }

    public static final class Inspection {
        private final List<LibraryInfo> libraries;
        private final List<String> errors;

        private Inspection(List<LibraryInfo> libraries, List<String> errors) {
            this.libraries = Collections.unmodifiableList(new ArrayList<>(libraries));
            this.errors = Collections.unmodifiableList(new ArrayList<>(errors));
        }

        public List<LibraryInfo> getLibraries() {
            return libraries;
        }

        public List<String> getErrors() {
            return errors;
        }

        public boolean isValid() {
            return errors.isEmpty();
        }

        public String getErrorSummary() {
            return String.join("\n", errors);
        }
    }
}
