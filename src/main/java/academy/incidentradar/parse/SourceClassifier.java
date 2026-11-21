package academy.incidentradar.parse;

import academy.incidentradar.exception.UsageException;
import academy.incidentradar.model.FileSource;
import academy.incidentradar.model.GlobSource;
import academy.incidentradar.model.LinkSource;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.Locale;
import org.jspecify.annotations.Nullable;

public final class SourceClassifier {
    private SourceClassifier() {}

    public static InputSource classify(@Nullable String input) {
        if (input == null || input.isBlank()) {
            throw new UsageException("Пустой путь до файла недопустим");
        }

        if (isUrl(input)) {
            return new LinkSource(createUri(input));
        }

        if (hasSupportedExtension(input)) {
            // Существующий файл важнее маски: в имени может встретиться '[' или '{'.
            if (isGlob(input) && !isExistingFile(input)) {
                return new GlobSource(input);
            }
            return new FileSource(Path.of(input));
        }

        if (isGlob(input)) {
            return new GlobSource(input);
        }

        throw new UsageException("Неподдерживаемый тип файла: " + input);
    }

    private static URI createUri(String input) {
        try {
            return URI.create(input);
        } catch (IllegalArgumentException e) {
            throw new UsageException("Некорректный URL: " + input);
        }
    }

    private static boolean isUrl(String input) {
        return input.startsWith("http://") || input.startsWith("https://");
    }

    private static boolean isExistingFile(String input) {
        try {
            return Files.isRegularFile(Path.of(input));
        } catch (InvalidPathException e) {
            return false;
        }
    }

    private static boolean isGlob(String input) {
        return input.contains("*") || input.contains("?") || input.contains("[") || input.contains("{");
    }

    private static boolean hasSupportedExtension(String input) {
        String normalized = input.toLowerCase(Locale.ROOT);
        return normalized.endsWith(".log") || normalized.endsWith(".txt");
    }
}
