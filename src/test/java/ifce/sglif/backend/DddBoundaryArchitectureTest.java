package ifce.sglif.backend;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.lang.classfile.ClassFile;
import java.lang.classfile.ClassModel;
import java.lang.classfile.constantpool.ClassEntry;
import java.lang.classfile.constantpool.PoolEntry;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

class DddBoundaryArchitectureTest {

    private static final Pattern IMPORT_PATTERN = Pattern.compile("^\\s*import\\s+(?:static\\s+)?([a-zA-Z0-9_.*]+)\\s*;", Pattern.MULTILINE);

    private static final List<String> FORBIDDEN_DOMAIN_PREFIXES = List.of(
            "org.springframework.",
            "jakarta.servlet.",
            "jakarta.persistence.",
            "org.hibernate.",
            "tools.jackson.",
            "com.fasterxml.jackson.");

    private static final List<String> FORBIDDEN_DOMAIN_LAYERS = List.of(
            ".infrastructure.",
            ".interfaces.",
            ".application.");

    private static final List<String> FORBIDDEN_APPLICATION_PREFIXES = List.of(
            "org.springframework.web.",
            "jakarta.servlet.",
            "jakarta.persistence.");

    @Test
    void domainLayerMustNotDependOnFrameworksOrOuterLayersInSource() throws IOException {
        Path root = resolveSourceRoot();
        List<String> violations = new ArrayList<>();

        try (Stream<Path> paths = Files.walk(root)) {
            List<Path> domainFiles = paths
                    .filter(Files::isRegularFile)
                    .filter(p -> p.toString().endsWith(".java"))
                    .filter(p -> p.toString().replace('\\', '/').contains("/domain/"))
                    .toList();

            assertThat(domainFiles).isNotEmpty();

            for (Path file : domainFiles) {
                String content = Files.readString(file);
                Matcher matcher = IMPORT_PATTERN.matcher(content);
                while (matcher.find()) {
                    String imported = matcher.group(1);
                    for (String forbidden : FORBIDDEN_DOMAIN_PREFIXES) {
                        if (imported.startsWith(forbidden)) {
                            violations.add(file + " -> forbidden import: " + imported);
                        }
                    }
                    for (String layer : FORBIDDEN_DOMAIN_LAYERS) {
                        if (imported.contains(layer)) {
                            violations.add(file + " -> outer layer import: " + imported);
                        }
                    }
                }
                for (String forbidden : FORBIDDEN_DOMAIN_PREFIXES) {
                    if (content.contains(forbidden)) {
                        violations.add(file + " -> direct reference to " + forbidden);
                    }
                }
            }
        }

        assertThat(violations).isEmpty();
    }

    @Test
    void domainBytecodeMustNotReferenceWebServletJpaOrOuterLayers() throws IOException {
        Path classesRoot = resolveClassesRoot();
        if (!Files.exists(classesRoot)) {
            return;
        }
        List<String> violations = new ArrayList<>();
        ClassFile classFile = ClassFile.of();

        try (Stream<Path> paths = Files.walk(classesRoot)) {
            List<Path> domainClasses = paths
                    .filter(Files::isRegularFile)
                    .filter(p -> p.toString().endsWith(".class"))
                    .filter(p -> p.toString().replace('\\', '/').contains("/domain/"))
                    .toList();

            assertThat(domainClasses).isNotEmpty();

            for (Path clazz : domainClasses) {
                ClassModel model = classFile.parse(Files.readAllBytes(clazz));
                for (PoolEntry entry : model.constantPool()) {
                    if (entry instanceof ClassEntry classEntry) {
                        String internal = classEntry.asInternalName().replace('/', '.');
                        for (String forbidden : FORBIDDEN_DOMAIN_PREFIXES) {
                            if (internal.startsWith(forbidden)) {
                                violations.add(clazz + " -> bytecode ref: " + internal);
                            }
                        }
                        for (String layer : FORBIDDEN_DOMAIN_LAYERS) {
                            if (internal.contains(layer)) {
                                violations.add(clazz + " -> outer bytecode ref: " + internal);
                            }
                        }
                    }
                }
            }
        }

        assertThat(violations).isEmpty();
    }

    @Test
    void applicationLayerMustNotDependOnInterfacesWebOrServlet() throws IOException {
        Path root = resolveSourceRoot();
        List<String> violations = new ArrayList<>();

        try (Stream<Path> paths = Files.walk(root)) {
            List<Path> appFiles = paths
                    .filter(Files::isRegularFile)
                    .filter(p -> p.toString().endsWith(".java"))
                    .filter(p -> p.toString().replace('\\', '/').contains("/application/"))
                    .toList();

            assertThat(appFiles).isNotEmpty();

            for (Path file : appFiles) {
                String content = Files.readString(file);
                Matcher matcher = IMPORT_PATTERN.matcher(content);
                while (matcher.find()) {
                    String imported = matcher.group(1);
                    for (String forbidden : FORBIDDEN_APPLICATION_PREFIXES) {
                        if (imported.startsWith(forbidden)) {
                            violations.add(file + " -> forbidden import: " + imported);
                        }
                    }
                    if (imported.contains(".interfaces.")) {
                        violations.add(file + " -> interfaces layer import: " + imported);
                    }
                }
            }
        }

        assertThat(violations).isEmpty();
    }

    private Path resolveSourceRoot() {
        Path direct = Path.of("src/main/java/ifce/sglif/backend");
        if (Files.exists(direct)) {
            return direct;
        }
        return Path.of("backend/src/main/java/ifce/sglif/backend");
    }

    private Path resolveClassesRoot() {
        Path direct = Path.of("target/classes/ifce/sglif/backend");
        if (Files.exists(direct)) {
            return direct;
        }
        return Path.of("backend/target/classes/ifce/sglif/backend");
    }
}
