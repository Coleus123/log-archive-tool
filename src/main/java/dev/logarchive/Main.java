package dev.logarchive;

import dev.logarchive.cli.Arguments;
import dev.logarchive.service.ArchiveService;
import dev.logarchive.service.LogScanner;
import dev.logarchive.util.SizeFormatter;

import java.io.IOException;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.List;

/** Точка входа в консольное приложение. */
public final class Main {

    private Main() {
    }

    /** Разбирает аргументы и запускает архивацию. */
    public static void main(String[] args) {
        try {
            Arguments options = Arguments.parse(args);
            if (options.help()) {
                Arguments.printHelp();
                return;
            }
            LogScanner scanner = new LogScanner();
            List<Path> files = scanner.findOldFiles(
                    options.source(),
                    options.pattern(),
                    Duration.ofMillis(options.olderThan().toMillis()),
                    Instant.now()
            );
            System.out.println("Log Archive Tool");
            System.out.println("----------------");
            System.out.println("Source:      " + options.source());
            System.out.println("Destination: " + options.destination());
            System.out.println("Pattern:     " + options.pattern());
            System.out.println("Older than:  " + options.olderThan());
            System.out.println("Found files: " + files.size());
            if (files.isEmpty()) {
                System.out.println("Nothing to archive.");
                return;
            }
            ArchiveService service = new ArchiveService();
            ArchiveService.Result result = service.archive(
                    options.source(),
                    options.destination(),
                    files,
                    options.deleteSource()
            );
            System.out.println("Archive:     " + result.archive());
            System.out.println("Files:       " + result.fileCount());
            System.out.println("Original:    " + SizeFormatter.format(result.originalBytes()));
            System.out.println("Archive:     " + SizeFormatter.format(result.archiveBytes()));
            System.out.println("Saved:       " + SizeFormatter.format(
                    Math.max(0, result.originalBytes() - result.archiveBytes())
            ));
        } catch (IllegalArgumentException e) {
            System.err.println("Error: " + e.getMessage());
            System.exit(2);
        } catch (IOException e) {
            System.err.println("I/O error: " + e.getMessage());
            System.exit(1);
        }
    }
}
