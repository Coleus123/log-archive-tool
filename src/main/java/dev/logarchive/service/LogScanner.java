package dev.logarchive.service;

import java.io.IOException;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.PathMatcher;
import java.nio.file.attribute.FileTime;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

/** Ищет обычные файлы, подходящие по имени и возрасту. */
public final class LogScanner {

    /** Возвращает файлы старше указанного возраста. Символические ссылки пропускаются. */
    public List<Path> findOldFiles(
            Path source,
            String pattern,
            Duration age,
            Instant now
    ) throws IOException {
        if (!Files.isDirectory(source)) {
            throw new IOException("Source is not a directory: " + source);
        }

        PathMatcher matcher = FileSystems.getDefault().getPathMatcher("glob:" + pattern);
        Instant threshold = now.minus(age);
        List<Path> result = new ArrayList<>();

        try (Stream<Path> stream = Files.walk(source)) {
            stream.filter(Files::isRegularFile)
                    .filter(path -> !Files.isSymbolicLink(path))
                    .filter(path -> matcher.matches(path.getFileName()))
                    .forEach(path -> {
                        try {
                            FileTime modified = Files.getLastModifiedTime(path);
                            if (modified.toInstant().isBefore(threshold)) {
                                result.add(path);
                            }
                        } catch (IOException e) {
                            throw new ScanException(path, e);
                        }
                    });
        } catch (ScanException e) {
            throw e.ioException;
        }

        result.sort(Comparator.naturalOrder());
        return result;
    }

    private static final class ScanException extends RuntimeException {
        private final IOException ioException;

        private ScanException(Path path, IOException cause) {
            super("Cannot inspect " + path, cause);
            this.ioException = new IOException(getMessage(), cause);
        }
    }
}
