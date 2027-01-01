package mod.hey.studios.activity.managers.nativelib;

import java.io.File;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;

public final class NativeLibraryInspector {
    private static final int MAX_SECTIONS = 8192;
    private static final int MAX_SYMBOLS_TO_SCAN = 50000;
    private static final int MAX_DISPLAYED_SYMBOLS = 40;

    private NativeLibraryInspector() {
    }

    public static String inspect(File file) {
        if (file == null || !file.isFile()) return "File is unavailable.";
        StringBuilder result = new StringBuilder();
        result.append("Size: ").append(formatSize(file.length())).append('\n');
        result.append("Path: ").append(file.getAbsolutePath()).append('\n');

        try (RandomAccessFile input = new RandomAccessFile(file, "r")) {
            if (input.length() < 20 || input.read() != 0x7f || input.read() != 'E'
                    || input.read() != 'L' || input.read() != 'F') {
                result.append("\nThis file does not have a valid ELF header.");
                return result.toString();
            }

            input.seek(4);
            int elfClass = input.read();
            int dataEncoding = input.read();
            if ((elfClass != 1 && elfClass != 2) || (dataEncoding != 1 && dataEncoding != 2)) {
                result.append("\nUnsupported ELF class or byte order.");
                return result.toString();
            }
            boolean is64Bit = elfClass == 2;
            boolean littleEndian = dataEncoding == 1;
            int machine = readU16(input, 18, littleEndian);
            int type = readU16(input, 16, littleEndian);

            result.append("\nFormat: ELF ").append(is64Bit ? "64-bit" : "32-bit");
            result.append("\nArchitecture: ").append(architecture(machine));
            result.append("\nByte order: ").append(littleEndian ? "Little endian" : "Big endian");
            result.append("\nObject type: ").append(objectType(type));

            long sectionOffset = is64Bit
                    ? readU64(input, 40, littleEndian)
                    : readU32(input, 32, littleEndian);
            int sectionEntrySize = readU16(input, is64Bit ? 58 : 46, littleEndian);
            int sectionCount = readU16(input, is64Bit ? 60 : 48, littleEndian);

            Set<String> exported = readExportedSymbols(input, file.length(), is64Bit,
                    littleEndian, sectionOffset, sectionEntrySize, sectionCount);
            result.append("\n\nExported dynamic symbols (").append(exported.size()).append(" shown):");
            if (exported.isEmpty()) result.append("\nNo exported dynamic symbols were found in the section table.");
            else for (String symbol : exported) result.append("\n• ").append(symbol);
        } catch (IOException | RuntimeException e) {
            result.append("\nCould not fully inspect this library: ").append(e.getMessage());
        }
        return result.toString();
    }

    private static Set<String> readExportedSymbols(RandomAccessFile input, long fileLength,
                                                    boolean is64Bit, boolean littleEndian,
                                                    long sectionOffset, int sectionEntrySize,
                                                    int sectionCount) throws IOException {
        LinkedHashSet<String> symbols = new LinkedHashSet<>();
        int minimumSectionSize = is64Bit ? 64 : 40;
        int symbolEntrySize = is64Bit ? 24 : 16;
        if (sectionOffset <= 0 || sectionEntrySize < minimumSectionSize
                || sectionCount <= 0 || sectionCount > MAX_SECTIONS
                || sectionOffset > fileLength) return symbols;
        if ((long) sectionEntrySize * sectionCount > fileLength - sectionOffset) return symbols;

        for (int i = 0; i < sectionCount; i++) {
            long header = sectionOffset + (long) i * sectionEntrySize;
            long sectionType = readU32(input, header + 4, littleEndian);
            if (sectionType != 11) continue;
            long sectionFileOffset = is64Bit ? readU64(input, header + 24, littleEndian) : readU32(input, header + 16, littleEndian);
            long sectionSize = is64Bit ? readU64(input, header + 32, littleEndian) : readU32(input, header + 20, littleEndian);
            long stringSectionIndex = readU32(input, header + (is64Bit ? 40 : 24), littleEndian);
            long entrySize = is64Bit ? readU64(input, header + 56, littleEndian) : readU32(input, header + 36, littleEndian);

            if (sectionFileOffset < 0 || sectionSize < 0 || stringSectionIndex >= sectionCount
                    || sectionFileOffset > fileLength || sectionSize > fileLength - sectionFileOffset) continue;
            if (entrySize < symbolEntrySize || entrySize > 256) entrySize = symbolEntrySize;
            long symbolCount = Math.min(sectionSize / entrySize, MAX_SYMBOLS_TO_SCAN);

            long stringHeader = sectionOffset + stringSectionIndex * sectionEntrySize;
            long stringOffset = is64Bit ? readU64(input, stringHeader + 24, littleEndian) : readU32(input, stringHeader + 16, littleEndian);
            long stringSize = is64Bit ? readU64(input, stringHeader + 32, littleEndian) : readU32(input, stringHeader + 20, littleEndian);
            if (stringOffset < 0 || stringSize < 0 || stringOffset > fileLength
                    || stringSize > fileLength - stringOffset) continue;

            for (long symbolIndex = 0; symbolIndex < symbolCount; symbolIndex++) {
                long symbol = sectionFileOffset + symbolIndex * entrySize;
                long nameOffset = readU32(input, symbol, littleEndian);
                int info = readU8(input, symbol + (is64Bit ? 4 : 12));
                int visibility = readU8(input, symbol + (is64Bit ? 5 : 13)) & 3;
                int sectionIndex = readU16(input, symbol + (is64Bit ? 6 : 14), littleEndian);
                int binding = (info >>> 4) & 0x0f;
                if (nameOffset <= 0 || nameOffset >= stringSize || sectionIndex == 0
                        || (binding != 1 && binding != 2) || visibility == 1 || visibility == 2) continue;
                String name = readCString(input, stringOffset + nameOffset, stringOffset + stringSize);
                if (!name.isEmpty()) symbols.add(name);
                if (symbols.size() >= MAX_DISPLAYED_SYMBOLS) return symbols;
            }
        }
        return symbols;
    }

    private static String readCString(RandomAccessFile input, long offset, long end) throws IOException {
        if (offset < 0 || offset >= end) return "";
        input.seek(offset);
        StringBuilder value = new StringBuilder();
        for (int i = 0; i < 512 && offset + i < end; i++) {
            int b = input.read();
            if (b <= 0) break;
            value.append((char) b);
        }
        return value.toString();
    }

    private static int readU8(RandomAccessFile input, long offset) throws IOException {
        input.seek(offset);
        return input.readUnsignedByte();
    }

    private static int readU16(RandomAccessFile input, long offset, boolean littleEndian) throws IOException {
        input.seek(offset);
        int a = input.readUnsignedByte();
        int b = input.readUnsignedByte();
        return littleEndian ? a | (b << 8) : (a << 8) | b;
    }

    private static long readU32(RandomAccessFile input, long offset, boolean littleEndian) throws IOException {
        input.seek(offset);
        long a = input.readUnsignedByte();
        long b = input.readUnsignedByte();
        long c = input.readUnsignedByte();
        long d = input.readUnsignedByte();
        return littleEndian ? a | (b << 8) | (c << 16) | (d << 24)
                : (a << 24) | (b << 16) | (c << 8) | d;
    }

    private static long readU64(RandomAccessFile input, long offset, boolean littleEndian) throws IOException {
        input.seek(offset);
        long value = 0;
        if (littleEndian) {
            for (int i = 0; i < 8; i++) value |= (long) input.readUnsignedByte() << (i * 8);
        } else {
            for (int i = 0; i < 8; i++) value = (value << 8) | input.readUnsignedByte();
        }
        return value;
    }

    private static String architecture(int machine) {
        return switch (machine) {
            case 3 -> "x86";
            case 40 -> "ARM";
            case 62 -> "x86_64";
            case 183 -> "AArch64 / arm64-v8a";
            case 243 -> "RISC-V";
            default -> "Unknown (e_machine=" + machine + ")";
        };
    }

    private static String objectType(int type) {
        return switch (type) {
            case 1 -> "Relocatable";
            case 2 -> "Executable";
            case 3 -> "Shared object";
            case 4 -> "Core";
            default -> "Unknown (" + type + ")";
        };
    }

    private static String formatSize(long bytes) {
        if (bytes < 1024) return bytes + " B";
        if (bytes < 1024L * 1024L) return String.format(Locale.ROOT, "%.1f KB", bytes / 1024d);
        return String.format(Locale.ROOT, "%.1f MB", bytes / (1024d * 1024d));
    }
}
