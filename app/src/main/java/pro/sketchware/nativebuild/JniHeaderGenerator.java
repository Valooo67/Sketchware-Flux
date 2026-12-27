package pro.sketchware.nativebuild;

import com.github.javaparser.JavaParser;
import com.github.javaparser.ParseResult;
import com.github.javaparser.ParserConfiguration;
import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.Modifier;
import com.github.javaparser.ast.Node;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.body.Parameter;
import com.github.javaparser.ast.body.TypeDeclaration;
import com.github.javaparser.ast.type.ArrayType;
import com.github.javaparser.ast.type.Type;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Generates JNI headers from the Java declarations in a Sketchware project.
 *
 * Header symbols are derived from the actual source package/class names, so
 * rebuilding native code uses the destination project's package instead of
 * a stale package name copied from another application.
 */
public final class JniHeaderGenerator {
    private static final List<String> JAVA_LANG_TYPES = Arrays.asList(
            "Object", "String", "Class", "Throwable", "Boolean", "Byte", "Character",
            "Short", "Integer", "Long", "Float", "Double", "Void"
    );

    private JniHeaderGenerator() {
    }

    public static Result generate(File javaSourceRoot, File outputDirectory, String fallbackPackage)
            throws IOException {
        if (!outputDirectory.exists() && !outputDirectory.mkdirs()) {
            throw new IOException("Cannot create JNI header directory: " + outputDirectory.getAbsolutePath());
        }
        if (!outputDirectory.isDirectory()) {
            throw new IOException("JNI header output path is not a directory: " + outputDirectory.getAbsolutePath());
        }

        List<String> warnings = new ArrayList<>();
        List<NativeMethod> nativeMethods = new ArrayList<>();
        Map<String, List<NativeMethod>> methodsByClass = new HashMap<>();

        if (javaSourceRoot != null && javaSourceRoot.isDirectory()) {
            ParserConfiguration configuration = new ParserConfiguration()
                    .setLanguageLevel(ParserConfiguration.LanguageLevel.JAVA_17);
            JavaParser parser = new JavaParser(configuration);
            try (Stream<java.nio.file.Path> stream = Files.walk(javaSourceRoot.toPath())) {
                List<java.nio.file.Path> javaFiles = stream
                        .filter(Files::isRegularFile)
                        .filter(path -> path.getFileName().toString().endsWith(".java"))
                        .sorted()
                        .collect(Collectors.toList());

                for (java.nio.file.Path javaFile : javaFiles) {
                    ParseResult<CompilationUnit> parsed = parser.parse(javaFile);
                    Optional<CompilationUnit> parsedUnit = parsed.getResult();
                    if (parsedUnit.isEmpty()) {
                        warnings.add("Could not parse " + javaFile.getFileName()
                                + ": " + parsed.getProblems().stream()
                                .map(problem -> problem.getMessage())
                                .collect(Collectors.joining("; ")));
                        continue;
                    }

                    CompilationUnit unit = parsedUnit.get();
                    String packageName = unit.getPackageDeclaration()
                            .map(declaration -> declaration.getNameAsString())
                            .filter(value -> !value.isEmpty())
                            .orElse(fallbackPackage == null ? "" : fallbackPackage);

                    for (MethodDeclaration method : unit.findAll(MethodDeclaration.class)) {
                        boolean isNative = method.getModifiers().stream()
                                .anyMatch(modifier -> modifier.getKeyword() == Modifier.Keyword.NATIVE);
                        if (!isNative) continue;

                        TypeDeclaration<?> owner = method.findAncestor(TypeDeclaration.class).orElse(null);
                        if (owner == null) {
                            warnings.add("Native method without a containing class: " + method.getNameAsString()
                                    + " in " + javaFile.getFileName());
                            continue;
                        }

                        String binaryClassName = getBinaryClassName(owner, packageName);
                        NativeMethod nativeMethod = new NativeMethod(binaryClassName, method, unit, packageName,
                                descriptor(method, unit, packageName), method.getNameAsString());
                        nativeMethods.add(nativeMethod);
                        methodsByClass.computeIfAbsent(binaryClassName, ignored -> new ArrayList<>()).add(nativeMethod);
                    }
                }
            }
        }

        List<File> generatedHeaders = new ArrayList<>();
        for (Map.Entry<String, List<NativeMethod>> entry : methodsByClass.entrySet()) {
            String binaryClassName = entry.getKey();
            List<NativeMethod> classMethods = entry.getValue();
            Map<String, Long> overloadCounts = classMethods.stream()
                    .collect(Collectors.groupingBy(method -> method.methodName, Collectors.counting()));

            String classSymbol = mangle(binaryClassName);
            String guard = "_FLUX_JNI_" + classSymbol.toUpperCase(Locale.ROOT) + "_H_";
            StringBuilder header = new StringBuilder();
            header.append("#pragma once\n#include <jni.h>\n\n");
            header.append("#ifndef ").append(guard).append("\n#define ").append(guard).append("\n\n");
            header.append("#ifdef __cplusplus\nextern \"C\" {\n#endif\n\n");

            for (NativeMethod nativeMethod : classMethods) {
                String symbol = "Java_" + classSymbol + "_" + mangle(nativeMethod.methodName);
                if (overloadCounts.get(nativeMethod.methodName) > 1) {
                    String parameters = nativeMethod.descriptor.substring(1,
                            nativeMethod.descriptor.indexOf(')'));
                    symbol += "__" + mangle(parameters);
                }
                header.append("/* ").append(nativeMethod.methodName).append(" ")
                        .append(nativeMethod.descriptor).append(" */\n");
                header.append("JNIEXPORT ").append(jniType(nativeMethod.method.getType(), nativeMethod.unit, nativeMethod.packageName))
                        .append(" JNICALL ").append(symbol).append("\n    (JNIEnv *env, ")
                        .append(nativeMethod.method.isStatic() ? "jclass clazz" : "jobject thiz");
                for (int i = 0; i < nativeMethod.method.getParameters().size(); i++) {
                    Parameter parameter = nativeMethod.method.getParameter(i);
                    Type parameterType = parameter.isVarArgs()
                            ? new ArrayType(parameter.getType()) : parameter.getType();
                    header.append(", ").append(jniType(parameterType, nativeMethod.unit, nativeMethod.packageName))
                            .append(" arg").append(i);
                }
                header.append(");\n\n");
            }

            header.append("#ifdef __cplusplus\n}\n#endif\n\n#endif\n");
            File headerFile = new File(outputDirectory, classSymbol + ".h");
            Files.write(headerFile.toPath(), header.toString().getBytes(StandardCharsets.UTF_8));
            generatedHeaders.add(headerFile);
        }

        StringBuilder index = new StringBuilder();
        index.append("Generated JNI headers for package-aware native builds.\n");
        index.append("Native methods: ").append(nativeMethods.size()).append("\n");
        for (File header : generatedHeaders) {
            index.append(header.getName()).append("\n");
        }
        for (String warning : warnings) {
            index.append("WARNING: ").append(warning).append("\n");
        }
        Files.write(new File(outputDirectory, "jni-headers-index.txt").toPath(),
                index.toString().getBytes(StandardCharsets.UTF_8));

        return new Result(generatedHeaders, nativeMethods.size(), warnings);
    }

    private static String getBinaryClassName(TypeDeclaration<?> type, String fallbackPackage) {
        Deque<String> names = new ArrayDeque<>();
        Node current = type;
        while (current instanceof TypeDeclaration<?>) {
            TypeDeclaration<?> declaration = (TypeDeclaration<?>) current;
            names.addFirst(declaration.getNameAsString());
            current = declaration.getParentNode().orElse(null);
        }
        String localName = String.join("$", names);
        return fallbackPackage == null || fallbackPackage.isEmpty()
                ? localName : fallbackPackage + "." + localName;
    }

    private static String descriptor(MethodDeclaration method, CompilationUnit unit, String packageName) {
        StringBuilder descriptor = new StringBuilder("(");
        for (Parameter parameter : method.getParameters()) {
            Type type = parameter.isVarArgs() ? new ArrayType(parameter.getType()) : parameter.getType();
            descriptor.append(typeDescriptor(type, unit, packageName));
        }
        return descriptor.append(')').append(typeDescriptor(method.getType(), unit, packageName)).toString();
    }

    private static String typeDescriptor(Type type, CompilationUnit unit, String packageName) {
        if (type.isVoidType()) return "V";
        if (type.isPrimitiveType()) {
            switch (type.asPrimitiveType().asString()) {
                case "boolean": return "Z";
                case "byte": return "B";
                case "char": return "C";
                case "short": return "S";
                case "int": return "I";
                case "long": return "J";
                case "float": return "F";
                case "double": return "D";
                default: return "Ljava/lang/Object;";
            }
        }
        if (type.isArrayType()) {
            return "[" + typeDescriptor(type.asArrayType().getComponentType(), unit, packageName);
        }
        if (type.isWildcardType() || type.isIntersectionType() || type.isUnionType()) {
            return "Ljava/lang/Object;";
        }
        if (type.isClassOrInterfaceType()) {
            String resolvedName = resolveClassName(type.asClassOrInterfaceType().getNameWithScope(),
                    unit, packageName);
            return "L" + resolvedName.replace('.', '/') + ";";
        }
        return "Ljava/lang/Object;";
    }

    private static String resolveClassName(String typeName, CompilationUnit unit, String packageName) {
        String simpleName = typeName;
        int genericStart = simpleName.indexOf('<');
        if (genericStart >= 0) simpleName = simpleName.substring(0, genericStart);
        if (simpleName.contains(".")) return simpleName;

        if (unit != null) {
            for (com.github.javaparser.ast.ImportDeclaration importDeclaration : unit.getImports()) {
                if (importDeclaration.isStatic() || importDeclaration.isAsterisk()) continue;
                String imported = importDeclaration.getNameAsString();
                if (imported.endsWith("." + simpleName)) return imported;
            }
        }
        if (JAVA_LANG_TYPES.contains(simpleName)) return "java.lang." + simpleName;
        return packageName == null || packageName.isEmpty()
                ? simpleName : packageName + "." + simpleName;
    }

    private static String jniType(Type type, CompilationUnit unit, String packageName) {
        if (type.isVoidType()) return "void";
        if (type.isPrimitiveType()) {
            switch (type.asPrimitiveType().asString()) {
                case "boolean": return "jboolean";
                case "byte": return "jbyte";
                case "char": return "jchar";
                case "short": return "jshort";
                case "int": return "jint";
                case "long": return "jlong";
                case "float": return "jfloat";
                case "double": return "jdouble";
                default: return "jobject";
            }
        }
        if (type.isArrayType()) {
            Type component = type.asArrayType().getComponentType();
            if (!component.isPrimitiveType()) return "jobjectArray";
            switch (component.asPrimitiveType().asString()) {
                case "boolean": return "jbooleanArray";
                case "byte": return "jbyteArray";
                case "char": return "jcharArray";
                case "short": return "jshortArray";
                case "int": return "jintArray";
                case "long": return "jlongArray";
                case "float": return "jfloatArray";
                case "double": return "jdoubleArray";
                default: return "jobjectArray";
            }
        }
        if (type.isClassOrInterfaceType()) {
            String name = resolveClassName(type.asClassOrInterfaceType().getNameWithScope(), unit, packageName);
            if (name.equals("java.lang.String")) return "jstring";
            if (name.equals("java.lang.Class")) return "jclass";
        }
        return "jobject";
    }

    public static String getMangledClassSymbol(String binaryClassName) {
        return mangle(binaryClassName);
    }

    private static String mangle(String value) {
        StringBuilder encoded = new StringBuilder();
        for (int i = 0; i < value.length(); i++) {
            char character = value.charAt(i);
            if ((character >= 'A' && character <= 'Z') || (character >= 'a' && character <= 'z')
                    || (character >= '0' && character <= '9')) {
                encoded.append(character);
            } else if (character == '/' || character == '.') {
                encoded.append('_');
            } else if (character == '_') {
                encoded.append("_1");
            } else if (character == ';') {
                encoded.append("_2");
            } else if (character == '[') {
                encoded.append("_3");
            } else {
                encoded.append("_0").append(String.format(Locale.ROOT, "%04x", (int) character));
            }
        }
        return encoded.toString();
    }

    public static final class Result {
        private final List<File> headers;
        private final int nativeMethodCount;
        private final List<String> warnings;

        private Result(List<File> headers, int nativeMethodCount, List<String> warnings) {
            this.headers = Collections.unmodifiableList(new ArrayList<>(headers));
            this.nativeMethodCount = nativeMethodCount;
            this.warnings = Collections.unmodifiableList(new ArrayList<>(warnings));
        }

        public List<File> getHeaders() {
            return headers;
        }

        public int getNativeMethodCount() {
            return nativeMethodCount;
        }

        public List<String> getWarnings() {
            return warnings;
        }
    }

    private static final class NativeMethod {
        private final String className;
        private final MethodDeclaration method;
        private final CompilationUnit unit;
        private final String packageName;
        private final String descriptor;
        private final String methodName;

        private NativeMethod(String className, MethodDeclaration method, CompilationUnit unit,
                             String packageName, String descriptor, String methodName) {
            this.className = className;
            this.method = method;
            this.unit = unit;
            this.packageName = packageName;
            this.descriptor = descriptor;
            this.methodName = methodName;
        }
    }
}
