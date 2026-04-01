package org.mcscanx.integration;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mcscanx.MCScanX;
import org.mcscanx.config.InputFiles;
import org.mcscanx.config.OutputOptions;
import org.mcscanx.enums.SimilarityFileType;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ReferenceParityTest {

    private static final Path PROJECT_ROOT = Path.of("").toAbsolutePath();
    private static final Path C_SOURCE_DIR = PROJECT_ROOT.resolve("program/MCScanX-master");
    private static final Path DATA_DIR = C_SOURCE_DIR.resolve("data");

    @TempDir
    Path tempDir;

    @Test
    void bundledDatasetsMatchReferenceCOutputs() throws Exception {
        Path binary = tempDir.resolve("MCScanX");

        compileReferenceBinary(binary);
        for (String dataset : List.of("at", "example", "os_sb")) {
            Path cppDir = Files.createDirectories(tempDir.resolve(dataset).resolve("cpp"));
            Path javaDir = Files.createDirectories(tempDir.resolve(dataset).resolve("java"));

            copyDataset(dataset, cppDir);
            runReferenceBinary(binary, cppDir.resolve(dataset));
            runJavaImplementation(dataset, javaDir.resolve(dataset));

            assertFileEquals(cppDir.resolve(dataset + ".collinearity"), javaDir.resolve(dataset + ".collinearity"));
            assertFileEquals(cppDir.resolve(dataset + ".tandem"), javaDir.resolve(dataset + ".tandem"));
            assertDirectoryEquals(cppDir.resolve(dataset + ".html"), javaDir.resolve(dataset + ".html"));
        }
    }

    private static void compileReferenceBinary(Path binary) throws Exception {
        List<String> command = new ArrayList<>();
        command.add("g++");
        command.add(C_SOURCE_DIR.resolve("struct.cc").toString());
        command.add(C_SOURCE_DIR.resolve("mcscan.cc").toString());
        command.add(C_SOURCE_DIR.resolve("read_data.cc").toString());
        command.add(C_SOURCE_DIR.resolve("out_utils.cc").toString());
        command.add(C_SOURCE_DIR.resolve("dagchainer.cc").toString());
        command.add(C_SOURCE_DIR.resolve("msa.cc").toString());
        command.add(C_SOURCE_DIR.resolve("permutation.cc").toString());
        command.add("-o");
        command.add(binary.toString());
        runCommand(command);
        assertTrue(Files.exists(binary), "Expected reference binary to be compiled");
    }

    private void copyDataset(String prefix, Path targetDir) throws IOException {
        Files.copy(DATA_DIR.resolve(prefix + ".gff"), targetDir.resolve(prefix + ".gff"));
        Files.copy(DATA_DIR.resolve(prefix + ".blast"), targetDir.resolve(prefix + ".blast"));
    }

    private static void runReferenceBinary(Path binary, Path prefix) throws Exception {
        runCommand(List.of(binary.toString(), prefix.toString()));
    }

    private static void runJavaImplementation(String dataset, Path outputPrefix) throws Exception {
        MCScanX mcscanx = new MCScanX();
        mcscanx.run(
                InputFiles.builder()
                        .gffFile(DATA_DIR.resolve(dataset + ".gff").toString())
                        .similarityFile(DATA_DIR.resolve(dataset + ".blast").toString())
                        .similarityType(SimilarityFileType.BLAST)
                        .build(),
                OutputOptions.builder()
                        .collinearityFile(outputPrefix + ".collinearity")
                        .htmlDirectory(outputPrefix + ".html")
                        .build()
        );
    }

    private static void assertDirectoryEquals(Path expectedDir, Path actualDir) throws IOException {
        List<Path> expectedFiles = listRelativeFiles(expectedDir);
        List<Path> actualFiles = listRelativeFiles(actualDir);

        assertEquals(expectedFiles, actualFiles, "HTML file set differs");
        for (Path relativePath : expectedFiles) {
            assertFileEquals(expectedDir.resolve(relativePath), actualDir.resolve(relativePath));
        }
    }

    private static List<Path> listRelativeFiles(Path dir) throws IOException {
        try (Stream<Path> paths = Files.walk(dir)) {
            return paths
                    .filter(Files::isRegularFile)
                    .map(dir::relativize)
                    .sorted(Comparator.naturalOrder())
                    .collect(Collectors.toList());
        }
    }

    private static void assertFileEquals(Path expected, Path actual) throws IOException {
        assertArrayEquals(Files.readAllBytes(expected), Files.readAllBytes(actual),
                "File mismatch: " + expected.getFileName());
    }

    private static void runCommand(List<String> command) throws Exception {
        ProcessBuilder processBuilder = new ProcessBuilder(command);
        processBuilder.directory(PROJECT_ROOT.toFile());
        processBuilder.redirectErrorStream(true);
        Process process = processBuilder.start();

        ByteArrayOutputStream output = new ByteArrayOutputStream();
        try (InputStream stream = process.getInputStream()) {
            stream.transferTo(output);
        }

        int exitCode = process.waitFor();
        String commandOutput = output.toString();
        assertEquals(0, exitCode,
                "Command failed: " + String.join(" ", command) + System.lineSeparator() + commandOutput);
    }
}
