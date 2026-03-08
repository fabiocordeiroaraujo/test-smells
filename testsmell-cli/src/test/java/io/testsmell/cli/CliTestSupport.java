package io.testsmell.cli;

import picocli.CommandLine;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintWriter;
import java.nio.file.Files;
import java.nio.file.Path;

final class CliTestSupport {

    private CliTestSupport() {
    }

    static CommandLine newCommandLine(ByteArrayOutputStream out, ByteArrayOutputStream err) {
        CommandLine commandLine = new CommandLine(new TestSmellCLI());
        commandLine.setOut(new PrintWriter(out, true));
        commandLine.setErr(new PrintWriter(err, true));
        return commandLine;
    }

    static Path createProjectWithTest(Path baseDir, String className) throws IOException {
        Path projectDir = baseDir.resolve("sample-project");
        Path testDir = projectDir.resolve("src/test/java/com/acme");
        Path mainDir = projectDir.resolve("src/main/java/com/acme");

        Files.createDirectories(testDir);
        Files.createDirectories(mainDir);

        String productionClassName = className.replace("Test", "");
        Path productionFile = mainDir.resolve(productionClassName + ".java");
        Files.writeString(productionFile, """
                package com.acme;

                class %s {
                    int value() {
                        return 1;
                    }
                }
                """.formatted(productionClassName));

        Path testFile = testDir.resolve(className + ".java");
        Files.writeString(testFile, """
                package com.acme;

                import org.junit.jupiter.api.Test;

                import static org.junit.jupiter.api.Assertions.assertEquals;

                class %s {

                    @Test
                    void verifiesBehavior() {
                        %s production = new %s();
                        assertEquals(1, production.value());
                    }
                }
                """.formatted(className, productionClassName, productionClassName));

        return projectDir;
    }

    static Path createProjectWithoutTests(Path baseDir) throws IOException {
        Path projectDir = baseDir.resolve("empty-project");
        Path mainDir = projectDir.resolve("src/main/java/com/acme");
        Files.createDirectories(mainDir);
        Files.writeString(mainDir.resolve("Helper.java"), """
                package com.acme;

                class Helper {
                    int answer() {
                        return 42;
                    }
                }
                """);
        return projectDir;
    }
}
