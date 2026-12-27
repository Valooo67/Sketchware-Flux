package pro.sketchware.nativebuild;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;

import static org.junit.Assert.*;

public class NativeBuildSubsystemTest {
    @Rule
    public final TemporaryFolder temporaryFolder = new TemporaryFolder();

    @Test
    public void inspectorRecognizesArm64ElfAndRejectsWrongAbi() throws Exception {
        File library = createElf("libsample.so", 2, 183);
        NativeLibraryInspector.LibraryInfo info = NativeLibraryInspector.inspect(library);

        assertEquals("AArch64", info.getArchitecture());
        assertTrue(NativeLibraryInspector.isCompatibleWithAbi(info, "arm64-v8a"));
        assertFalse(NativeLibraryInspector.isCompatibleWithAbi(info, "armeabi-v7a"));
    }

    @Test
    public void inspectorRecognizesBothX86Architectures() throws Exception {
        File x86 = createElf("libx86.so", 1, 3);
        File x86_64 = createElf("libx86_64.so", 2, 62);

        assertTrue(NativeLibraryInspector.isCompatibleWithAbi(
                NativeLibraryInspector.inspect(x86), "x86"));
        assertTrue(NativeLibraryInspector.isCompatibleWithAbi(
                NativeLibraryInspector.inspect(x86_64), "x86_64"));
    }

    @Test
    public void inspectorRejectsElfExecutablesMasqueradingAsSharedLibraries() throws Exception {
        File executable = new File(temporaryFolder.getRoot(), "libnotshared.so");
        byte[] header = new byte[64];
        header[0] = 0x7f;
        header[1] = 'E';
        header[2] = 'L';
        header[3] = 'F';
        header[4] = 2;
        header[5] = 1;
        header[6] = 1;
        ByteBuffer fields = ByteBuffer.wrap(header).order(ByteOrder.LITTLE_ENDIAN);
        fields.putShort(16, (short) 2); // ET_EXEC, not ET_DYN.
        fields.putShort(18, (short) 183);
        fields.putInt(20, 1);
        fields.putShort(52, (short) 64);
        try (FileOutputStream output = new FileOutputStream(executable)) {
            output.write(header);
        }

        try {
            NativeLibraryInspector.inspect(executable);
            fail("Expected executable ELF to be rejected as a .so.");
        } catch (IOException expected) {
            assertTrue(expected.getMessage().contains("ET_DYN"));
        }
    }

    @Test
    public void inspectorRejectsFilesThatAreNotAndroidSharedLibraries() throws Exception {
        File invalid = new File(temporaryFolder.getRoot(), "libbroken.so");
        try (FileOutputStream output = new FileOutputStream(invalid)) {
            output.write("not an ELF library".getBytes(StandardCharsets.UTF_8));
        }

        try {
            NativeLibraryInspector.inspect(invalid);
            fail("Expected malformed ELF input to be rejected.");
        } catch (IOException expected) {
            assertTrue(expected.getMessage().contains("ELF"));
        }
    }

    @Test
    public void abiDirectoryInspectionReportsMisplacedLibraries() throws Exception {
        File root = temporaryFolder.newFolder("native-libs");
        File wrongAbi = new File(root, "x86");
        assertTrue(wrongAbi.mkdirs());
        createElf(wrongAbi, "libwrong.so", 2, 183);

        NativeLibraryInspector.Inspection inspection =
                NativeLibraryInspector.inspectDirectory(root);

        assertFalse(inspection.isValid());
        assertTrue(inspection.getErrorSummary().contains("x86"));
    }

    @Test
    public void ensureAbiDirectoriesIncludesX8664() throws Exception {
        File root = new File(temporaryFolder.getRoot(), "native-libs");
        NativeLibraryInspector.ensureAbiDirectories(root);

        assertTrue(new File(root, "arm64-v8a").isDirectory());
        assertTrue(new File(root, "armeabi-v7a").isDirectory());
        assertTrue(new File(root, "x86").isDirectory());
        assertTrue(new File(root, "x86_64").isDirectory());
    }

    @Test
    public void jniHeadersUseTheDestinationProjectsPackageAndJavaTypes() throws Exception {
        File javaRoot = temporaryFolder.newFolder("java");
        File output = temporaryFolder.newFolder("headers");
        File source = new File(javaRoot, "NativeBridge.java");
        String java = "package sample.flux;\n"
                + "public final class NativeBridge {\n"
                + "    public static native String getVersion();\n"
                + "    public native int sum(int left, int right);\n"
                + "}\n";
        try (FileOutputStream stream = new FileOutputStream(source)) {
            stream.write(java.getBytes(StandardCharsets.UTF_8));
        }

        JniHeaderGenerator.Result result =
                JniHeaderGenerator.generate(javaRoot, output, "ignored.package");

        assertEquals(2, result.getNativeMethodCount());
        File header = new File(output, "sample_flux_NativeBridge.h");
        assertTrue(header.isFile());
        String contents = read(header);
        assertTrue(contents.contains("Java_sample_flux_NativeBridge_getVersion"));
        assertTrue(contents.contains("Java_sample_flux_NativeBridge_sum"));
        assertTrue(contents.contains("JNIEXPORT jstring"));
        assertTrue(contents.contains("JNIEXPORT jint"));
    }

    private File createElf(String name, int elfClass, int machine) throws IOException {
        return createElf(temporaryFolder.getRoot(), name, elfClass, machine);
    }

    private File createElf(File directory, String name, int elfClass, int machine) throws IOException {
        File file = new File(directory, name);
        int headerSize = elfClass == 1 ? 52 : 64;
        byte[] header = new byte[headerSize];
        header[0] = 0x7f;
        header[1] = 'E';
        header[2] = 'L';
        header[3] = 'F';
        header[4] = (byte) elfClass;
        header[5] = 1; // Little endian.
        header[6] = 1; // ELF identification version.
        ByteBuffer fields = ByteBuffer.wrap(header).order(ByteOrder.LITTLE_ENDIAN);
        fields.putShort(16, (short) 3); // ET_DYN: shared object.
        fields.putShort(18, (short) machine);
        fields.putInt(20, 1); // ELF header version.
        fields.putShort(elfClass == 1 ? 40 : 52, (short) headerSize);
        try (FileOutputStream output = new FileOutputStream(file)) {
            output.write(header);
        }
        return file;
    }

    private String read(File file) throws IOException {
        byte[] content = new byte[(int) file.length()];
        try (java.io.FileInputStream input = new java.io.FileInputStream(file)) {
            int offset = 0;
            while (offset < content.length) {
                int count = input.read(content, offset, content.length - offset);
                if (count < 0) break;
                offset += count;
            }
        }
        return new String(content, StandardCharsets.UTF_8);
    }
}
