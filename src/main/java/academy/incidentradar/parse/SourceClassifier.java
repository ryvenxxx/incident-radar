package academy.incidentradar.parse;

import academy.incidentradar.model.FileSource;
import academy.incidentradar.model.GlobSource;
import academy.incidentradar.model.LinkSource;
import java.net.URI;
import java.nio.file.Path;
import org.jspecify.annotations.Nullable;

public final class SourceClassifier {
    private SourceClassifier() {}

    public static InputSource classify(@Nullable String input) {
        if (input == null || input.isEmpty()) {
            throw new IllegalArgumentException("Пустой путь до файла недопустим");
        }

        if (isUrl(input)) {
            return new LinkSource(URI.create(input));
        }

        if (isGlob(input)) {
            return new GlobSource(input);
        }

        if (isFile(input)) {
            return new FileSource(Path.of(input));
        }

        throw new IllegalArgumentException("Неподдерживаемый тип файла: " + input);
    }

    private static boolean isUrl(String input) {
        return input.startsWith("http://") || input.startsWith("https://");
    }

    private static boolean isGlob(String input) {
        return input.contains("*") || input.contains("?") || input.contains("[") || input.contains("{");
    }

    private static boolean isFile(String input) {
        return input.endsWith(".log") || input.endsWith(".txt");
    }
}
