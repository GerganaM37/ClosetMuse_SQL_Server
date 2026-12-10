package com.closetmuse.service;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public class BackgroundRemovalService {

    private static Path findProjectDirectory() throws IOException {
        Set<Path> candidates = new LinkedHashSet<>();
        Path directory = Path.of(System.getProperty("user.dir")).toAbsolutePath().normalize();

        while (directory != null) {
            candidates.add(directory);
            candidates.add(directory.resolve("closetmuse"));
            directory = directory.getParent();
        }

        List<String> checkedPaths = new ArrayList<>();
        for (Path candidate : candidates) {
            Path script = candidate.resolve("tools/remove_background.py");
            checkedPaths.add(candidate.toString());
            if (Files.isRegularFile(script) && Files.isDirectory(candidate.resolve("src"))) {
                return candidate;
            }
        }

        throw new IOException("Не успях да намеря папката на ClosetMuse. Проверени местоположения:\n"
                + String.join("\n", checkedPaths));
    }

    private static List<String> findPythonCommand(Path projectDirectory) throws IOException {
        List<Path> virtualEnvCandidates = List.of(
                projectDirectory.resolve(".venv/Scripts/python.exe"),
                projectDirectory.resolve(".venv/bin/python")
        );
        for (Path candidate : virtualEnvCandidates) {
            if (Files.isRegularFile(candidate)) {
                return List.of(candidate.toString());
            }
        }

        // Windows Python Launcher is preferred when installed.
        if (isCommandAvailable("py", "-3", "--version")) {
            return List.of("py", "-3");
        }
        if (isCommandAvailable("python", "--version")) {
            return List.of("python");
        }
        if (isCommandAvailable("python3", "--version")) {
            return List.of("python3");
        }

        throw new IOException("Python не е намерен. Инсталирайте Python 3 и изпълнете: "
                + "python -m pip install -r requirements.txt");
    }

    private static boolean isCommandAvailable(String... command) {
        try {
            Process process = new ProcessBuilder(command).redirectErrorStream(true).start();
            return process.waitFor() == 0;
        } catch (IOException e) {
            return false;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }
    }

    public static String removeBackground(File inputFile)
            throws IOException, InterruptedException {
        if (inputFile == null || !inputFile.isFile()) {
            throw new IOException("Избраното изображение не съществува.");
        }

        Path projectDirectory = findProjectDirectory();
        List<String> command = new ArrayList<>(findPythonCommand(projectDirectory));
        Path script = projectDirectory.resolve("tools/remove_background.py");
        String uniqueName = UUID.randomUUID().toString();

        Path originals = projectDirectory.resolve("closetmuse-images/originals");
        Path processed = projectDirectory.resolve("closetmuse-images/processed");
        Files.createDirectories(originals);
        Files.createDirectories(processed);

        Path originalCopy = originals.resolve(uniqueName + "_" + inputFile.getName());
        Path outputFile = processed.resolve(uniqueName + ".png");
        Files.copy(inputFile.toPath(), originalCopy, StandardCopyOption.REPLACE_EXISTING);

        command.add(script.toString());
        command.add(originalCopy.toString());
        command.add(outputFile.toString());

        ProcessBuilder builder = new ProcessBuilder(command);
        builder.directory(projectDirectory.toFile());
        builder.redirectErrorStream(true);
        Process process = builder.start();
        String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        int exitCode = process.waitFor();

        if (exitCode != 0 || !Files.exists(outputFile)) {
            Files.deleteIfExists(outputFile);
            throw new IOException("Неуспешно премахване на фона.\n\nСъобщение:\n" + output
                    + "\n\nИнсталирайте зависимостите с: python -m pip install -r requirements.txt");
        }

        return outputFile.toAbsolutePath().toString();
    }
}
