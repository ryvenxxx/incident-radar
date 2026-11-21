package academy.incidentradar.parse;

import academy.incidentradar.exception.InputReadException;
import academy.incidentradar.model.FileSource;
import academy.incidentradar.model.GlobSource;
import academy.incidentradar.model.LinkSource;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.stream.Stream;

public final class InputResolver {
    public static final int TIMEOUT_SEC = 10;

    /** Ответ 2xx — источник доступен, остальное — ошибка использования. */
    private static final int HTTP_SUCCESS_MIN = 200;

    private static final int HTTP_SUCCESS_MAX = 299;

    private static final HttpClient CLIENT = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(TIMEOUT_SEC))
            .build();

    private InputResolver() {}

    /**
     * Открывает поток строк источника. Список файлов передаётся снаружи, чтобы glob-маска раскрывалась ровно один раз —
     * он же потом попадает в отчёт.
     */
    public static Stream<String> resolve(InputSource inputSource, List<String> files) {
        if (inputSource instanceof LinkSource(URI uri)) {
            return resolveLink(uri);
        }
        if (inputSource instanceof GlobSource(String pattern)) {
            return resolveGlob(pattern, files);
        }
        if (inputSource instanceof FileSource(Path path)) {
            return resolveFile(path);
        }

        throw new IllegalStateException("Неизвестный источник: " + inputSource);
    }

    private static Stream<String> resolveGlob(String pattern, List<String> files) {
        if (files.isEmpty()) {
            throw new InputReadException("По маске <<" + pattern + ">> не найдено файлов");
        }
        return files.stream().map(Path::of).flatMap(InputResolver::resolveFile);
    }

    @SuppressWarnings("StreamResourceLeak")
    private static Stream<String> resolveFile(Path file) {
        try {
            return Files.lines(file);
        } catch (IOException e) {
            throw new InputReadException("Не удалось прочитать файл: " + file, e);
        }
    }

    private static Stream<String> resolveLink(URI uri) {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(uri)
                .timeout(Duration.ofSeconds(TIMEOUT_SEC))
                .build();

        HttpResponse<Stream<String>> response;
        try {
            response = CLIENT.send(request, HttpResponse.BodyHandlers.ofLines());
        } catch (InterruptedException e) {
            throw new InputReadException("Чтение " + uri + "прервано", e);
        } catch (IOException e) {
            throw new InputReadException("Не удалось прочитать " + uri, e);
        }

        int status = response.statusCode();
        if (status < HTTP_SUCCESS_MIN || status > HTTP_SUCCESS_MAX) {
            response.body().close();
            throw new InputReadException("Сервер ответил кодом " + status + " на запрос " + uri);
        }

        return response.body();
    }
}
