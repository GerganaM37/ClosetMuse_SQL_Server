package com.closetmuse.util;

import java.io.File;
import java.nio.file.Path;

/** Resolves image paths saved as either absolute paths or project-relative paths. */
public final class ImagePathResolver {

    private ImagePathResolver() {
    }

    public static File resolve(String imagePath) {
        if (imagePath == null || imagePath.isBlank()) {
            return null;
        }

        try {
            Path path = Path.of(imagePath);
            if (path.isAbsolute()) {
                return path.toFile();
            }
            return Path.of(System.getProperty("user.dir"))
                    .resolve(path).normalize().toFile();
        } catch (RuntimeException e) {
            return new File(imagePath);
        }
    }
}
