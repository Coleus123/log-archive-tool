package dev.logarchive.cli;

import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

/** Разбирает аргументы командной строки. */
public record Arguments(
        Path source,
        Path destination,
        Duration olderThan,
        String pattern,
        boolean deleteSource,
        boolean help
) {

    /** Разбирает поддерживаемые параметры командной строки. */
    public static Arguments parse(String[] args) {
        if (args.length == 0) {
            throw new IllegalArgumentException("No arguments. Use --help.");
        }
        Path source = null;
        Path destination = null;
        Duration olderThan = null;
        String pattern = "*.log";
        boolean deleteSource = false;
        boolean help = false;
        List<String> values = new ArrayList<>(List.of(args));
        for (int i = 0; i < values.size(); i++) {
            String arg = values.get(i);
            switch (arg) {
                case "--help", "-h" -> help = true;
                case "--delete" -> deleteSource = true;
                case "--source" -> source = Path.of(requireValue(values, ++i, arg));
                case "--destination" -> destination = Path.of(requireValue(values, ++i, arg));
                case "--older-than" -> olderThan = parseDuration(requireValue(values, ++i, arg));
                case "--pattern" -> pattern = requireValue(values, ++i, arg);
                default -> throw new IllegalArgumentException("Unknown option: " + arg);
            }
        }

        if (help) {
            return new Arguments(source, destination, Duration.ZERO, pattern, deleteSource, true);
        }

        if (source == null || destination == null || olderThan == null) {
            throw new IllegalArgumentException(
                    "--source, --destination and --older-than are required"
            );
        }

        if (!olderThan.isPositive()) {
            throw new IllegalArgumentException("--older-than must be greater than zero");
        }
        return new Arguments(source, destination, olderThan, pattern, deleteSource, false);
    }

    /** Выводит справку по использованию программы. */
    public static void printHelp() {
        System.out.println("""
                Log Archive Tool

                Usage:
                  java -jar log-archive-tool-1.0.0.jar [options]

                Required:
                  --source <dir>          Directory containing logs
                  --destination <dir>     Directory for .tar.gz archives
                  --older-than <duration> Archive files older than this value

                Optional:
                  --pattern <glob>        File pattern, default: *.log
                  --delete                Delete source files after successful archive
                  --help                  Show this help

                Duration examples:
                  7d    seven days
                  24h   twenty four hours
                  30m   thirty minutes
                  120s  one hundred twenty seconds

                Example:
                  java -jar log-archive-tool-1.0.0.jar \\
                    --source /var/log/myapp \\
                    --destination /var/log/archive \\
                    --older-than 7d \\
                    --pattern "*.log" \\
                    --delete
                """);
    }

    private static String requireValue(List<String> args, int index, String option) {
        if (index >= args.size()) {
            throw new IllegalArgumentException("Missing value for " + option);
        }
        return args.get(index);
    }

    private static Duration parseDuration(String value) {
        if (value == null || value.length() < 2) {
            throw new IllegalArgumentException("Invalid duration: " + value);
        }
        String unit = value.substring(value.length() - 1).toLowerCase();
        String number = value.substring(0, value.length() - 1);
        try {
            long amount = Long.parseLong(number);
            if (amount <= 0) {
                throw new IllegalArgumentException("Duration must be positive");
            }
            return switch (unit) {
                case "s" -> Duration.ofSeconds(amount);
                case "m" -> Duration.ofMinutes(amount);
                case "h" -> Duration.ofHours(amount);
                case "d" -> Duration.ofDays(amount);
                default -> throw new IllegalArgumentException(
                        "Unsupported duration unit: " + unit
                );
            };
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Invalid duration: " + value);
        }
    }
}
