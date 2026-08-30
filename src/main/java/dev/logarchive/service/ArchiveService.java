package dev.logarchive.service;

import dev.logarchive.archive.TarGzWriter;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/** Создаёт архивы tar.gz и при необходимости удаляет исходные файлы. */
public final class ArchiveService {

    private static final DateTimeFormatter NAME_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss");

    /** Архивирует файлы и удаляет их только после успешного создания архива. */
    public Result archive(
            Path sourceRoot,
            Path destination,
            List<Path> files,
            boolean deleteSource
    ) throws IOException {
        Files.createDirectories(destination);
        String archiveName = "logs-" + LocalDateTime.now().format(NAME_FORMAT) + ".tar.gz";
        Path archive = destination.resolve(archiveName);
        long originalBytes = files.stream()
                .mapToLong(path -> {
                    try {
                        return Files.size(path);
                    } catch (IOException e) {
                        throw new SizeException(path, e);
                    }
                })
                .sum();
        try {
            TarGzWriter.write(archive, sourceRoot, files);
        } catch (IOException | RuntimeException e) {
            Files.deleteIfExists(archive);
            if (e instanceof SizeException sizeException) {
                throw sizeException.ioException;
            }
            throw e;
        }

        if (deleteSource) {
            for (Path file : files) {
                Files.deleteIfExists(file);
            }
        }

        return new Result(
                archive,
                files.size(),
                originalBytes,
                Files.size(archive)
        );
    }

    /** Содержит статистику операции архивации. */
    public record Result(
            Path archive,
            int fileCount,
            long originalBytes,
            long archiveBytes
    ) {
    }

    private static final class SizeException extends RuntimeException {
        private final IOException ioException;

        private SizeException(Path path, IOException cause) {
            super(cause);
            this.ioException = new IOException("Cannot read size of " + path, cause);
        }
    }
}
