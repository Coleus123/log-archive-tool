package dev.logarchive.util;

/** Форматирует размер в байтах для вывода в консоль. */
public final class SizeFormatter {

    private SizeFormatter() {
    }

    /** Преобразует количество байт в удобный для чтения формат. */
    public static String format(long bytes) {
        if (bytes < 1024) {
            return bytes + " B";
        }
        double value = bytes;
        String[] units = {"KB", "MB", "GB", "TB"};
        for (String unit : units) {
            value /= 1024.0;
            if (value < 1024.0 || unit.equals("TB")) {
                return String.format("%.2f %s", value, unit);
            }
        }
        return bytes + " B";
    }
}
