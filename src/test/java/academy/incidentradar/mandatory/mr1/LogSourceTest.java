package academy.incidentradar.mandatory.mr1;

import static org.assertj.core.api.Assertions.assertThat;

import academy.incidentradar.support.CliRunner;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Обязательные тесты: источники логов. */
@DisplayName("MR1. Источники логов")
class LogSourceTest {

    private static final Path SAMPLES = Path.of("samples", "logs");

    /** Тело успешного ответа тестового сервера — две строки лога. */
    private static final String REMOTE_LOG = """
            93.180.71.3 - - [01/Mar/2025:12:00:20 +0000] "POST /api/v1/accounts HTTP/1.1" 404 3922 "-" "TBankMobile/7.12.0 (iOS 18.1)"
            5.83.131.103 - - [01/Mar/2025:12:00:40 +0000] "GET /api/v1/cards HTTP/1.1" 200 500 "-" "kube-probe/1.30"
            """;

    private HttpServer server;

    @AfterEach
    void stopServer() {
        if (server != null) {
            server.stop(0);
        }
    }

    @Test
    @DisplayName("Локальный файл читается")
    void readsLocalFile() throws IOException {
        Path file = SAMPLES.resolve("reference-codes.log");

        var result = CliRunner.run("--path", file.toString());

        assertThat(result.exitCode()).isZero();
        assertThat(logLines(result)).isEqualTo(Files.readAllLines(file));
    }

    @Test
    @DisplayName("Glob-маска: читаются все подошедшие файлы")
    void readsFilesByGlob() throws IOException {
        Path firstDay = SAMPLES.resolve("access-2025-03-01.log");
        Path secondDay = SAMPLES.resolve("access-2025-03-02.log");
        int linesInBothFiles = Files.readAllLines(firstDay).size()
                + Files.readAllLines(secondDay).size();

        var result = CliRunner.run("--path", SAMPLES.resolve("access-*.log").toString());

        assertThat(result.exitCode()).isZero();
        assertThat(logLines(result)).hasSize(linesInBothFiles);
    }

    @Test
    @DisplayName("Лог читается по URL")
    void readsRemoteFile() throws IOException {
        var result = CliRunner.run("--path", serve(200, REMOTE_LOG));

        assertThat(result.exitCode()).isZero();
        assertThat(logLines(result)).isEqualTo(REMOTE_LOG.lines().toList());
    }

    @Test
    @DisplayName("URL вернул 404 -> exit code 2")
    void remote404ExitsWithTwo() throws IOException {
        var result = CliRunner.run("--path", serve(404, "<html>Not Found</html>"));

        assertThat(result.exitCode()).isEqualTo(2);
        assertThat(logLines(result)).isEmpty();
    }

    /** Поднимает тестовый сервер на свободном порту и возвращает URL: на любой запрос отдаёт заданный код и тело. */
    private String serve(int status, String body) throws IOException {
        HttpServer httpServer = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        httpServer.createContext("/", exchange -> {
            byte[] response = body.getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(status, response.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(response);
            }
        });
        httpServer.start();
        server = httpServer;
        return "http://127.0.0.1:" + httpServer.getAddress().getPort();
    }

    /** Строки лога из вывода: строка лога начинается с IP-адреса, остальные строки — служебные. */
    private static List<String> logLines(CliRunner.Result result) {
        return result.stdout()
                .lines()
                .filter(line -> line.matches("\\d{1,3}(\\.\\d{1,3}){3} .*"))
                .toList();
    }
}
