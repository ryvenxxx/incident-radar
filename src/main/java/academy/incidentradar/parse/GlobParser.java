package academy.incidentradar.parse;

import academy.incidentradar.exception.InputReadException;
import java.io.File;
import java.io.IOException;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.PathMatcher;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

public final class GlobParser {
    private static final Set<String> SUPPORTED_EXTENSIONS = Set.of(".log", ".txt");

    private GlobParser() {}

    public static List<Path> matchingFiles(String pattern) {
        Path base = baseDirectory(pattern);
        PathMatcher matcher = FileSystems.getDefault().getPathMatcher("glob:" + remainder(pattern));

        try (Stream<Path> walk = Files.walk(base, depthOf(pattern))) {
            return walk.filter(Files::isRegularFile)
                    .filter(path -> matcher.matches(base.relativize(path)))
                    .filter(GlobParser::hasSupportedExtension)
                    .sorted()
                    .toList();
        } catch (IOException e) {
            throw new InputReadException("Не удалось обойти каталог " + base, e);
        }
    }

    /** Каталог, с которого начинается обход: всё до последнего разделителя перед первым спецсимволом. */
    private static Path baseDirectory(String pattern) {
        int slash = lastSeparator(pattern);
        if (slash < 0) {
            return Path.of(".");
        }
        String dir = pattern.substring(0, slash);
        return dir.isEmpty() ? Path.of("/") : Path.of(dir);
    }

    /** Хвост маски относительно каталога-базы: из "samples/logs/access-*.log" -> "access-*.log". */
    private static String remainder(String pattern) {
        int slash = lastSeparator(pattern);
        return slash < 0 ? pattern : pattern.substring(slash + 1);
    }

    private static int lastSeparator(String pattern) {
        int wildcard = wildcardIndex(pattern);
        int end = wildcard < 0 ? pattern.length() : wildcard;
        return Math.max(pattern.lastIndexOf('/', end), pattern.lastIndexOf(File.separatorChar, end));
    }

    private static int wildcardIndex(String pattern) {
        for (int i = 0; i < pattern.length(); i++) {
            char c = pattern.charAt(i);
            if (c == '*' || c == '?' || c == '[' || c == '{') {
                return i;
            }
        }
        return -1;
    }

    /** Без "**" глубина известна заранее — не сканируем весь проект ради "*.log". */
    private static int depthOf(String pattern) {
        String rest = remainder(pattern);
        if (rest.contains("**")) {
            return Integer.MAX_VALUE;
        }
        return (int) rest.chars().filter(c -> c == '/').count() + 1;
    }

    private static boolean hasSupportedExtension(Path path) {
        String name = path.getFileName().toString();
        return SUPPORTED_EXTENSIONS.stream().anyMatch(name::endsWith);
    }
}
