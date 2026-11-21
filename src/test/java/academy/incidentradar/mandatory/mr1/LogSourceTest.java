package academy.incidentradar.mandatory.mr1;

import static org.assertj.core.api.Assertions.assertThat;

import academy.incidentradar.support.CliRunner;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Обязательные тесты: источники логов. */
@DisplayName("MR1. Источники логов")
class LogSourceTest {

    private static final Path SAMPLES = Path.of("samples", "logs");

    private static final ObjectMapper MAPPER = new ObjectMapper();

    /** Тело успешного ответа тестового сервера — две строки лога. */
    private static final String REMOTE_LOG = """
            93.180.71.3 - - [01/Mar/2025:12:00:20 +0000] "POST /api/v1/accounts HTTP/1.1" 404 3922 "-" "TBankMobile/7.12.0 (iOS 18.1)"
            5.83.131.103 - - [01/Mar/2025:12:00:40 +0000] "GET /api/v1/cards HTTP/1.1" 200 500 "-" "kube-probe/1.30"
            """;

    @TempDir
    Path tempDir;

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
        Path report = tempDir.resolve("reference-codes.json");

        var result =
                CliRunner.run("--path", file.toString(), "--output-format", "json", "--output-path", report.toString());

        assertThat(result.exitCode()).isZero();

        JsonNode json = readJson(report);
        assertThat(json.get("totalRequestsCount").asLong()).isEqualTo(6);
        assertThat(json.get("responseCodes").get("200").asLong()).isEqualTo(2);
        assertThat(json.get("responseCodes").get("404").asLong()).isEqualTo(1);
        assertThat(json.get("responseCodes").get("500").asLong()).isEqualTo(3);
    }

    @Test
    @DisplayName("Glob-маска: читаются все подошедшие файлы")
    void readsFilesByGlob() throws IOException {
        Path report = tempDir.resolve("glob.json");

        var result = CliRunner.run(
                "--path",
                SAMPLES.resolve("access-*.log").toString(),
                "--output-format",
                "json",
                "--output-path",
                report.toString());

        assertThat(result.exitCode()).isZero();
        assertThat(readJson(report).get("totalRequestsCount").asLong()).isEqualTo(3000);
    }

    @Test
    @DisplayName("Лог читается по URL")
    void readsRemoteFile() throws IOException {
        Path report = tempDir.resolve("remote.json");

        var result = CliRunner.run(
                "--path", serve(200, REMOTE_LOG), "--output-format", "json", "--output-path", report.toString());

        assertThat(result.exitCode()).isZero();

        JsonNode json = readJson(report);
        assertThat(json.get("totalRequestsCount").asLong()).isEqualTo(2);
        assertThat(json.get("responseCodes").get("200").asLong()).isEqualTo(1);
        assertThat(json.get("responseCodes").get("404").asLong()).isEqualTo(1);
    }

    @Test
    @DisplayName("URL вернул 404 -> exit code 2")
    void remote404ExitsWithTwo() throws IOException {
        Path report = tempDir.resolve("not-found.json");

        var result = CliRunner.run(
                "--path",
                serve(404, "<html>Not Found</html>"),
                "--output-format",
                "json",
                "--output-path",
                report.toString());

        assertThat(result.exitCode()).isEqualTo(2);
        assertThat(report).doesNotExist();
    }

    @Test
    @DisplayName("URL вернул 500 -> exit code 2")
    void remote500ExitsWithTwo() throws IOException {
        Path report = tempDir.resolve("server-error.json");

        var result = CliRunner.run(
                "--path", serve(500, "boom"), "--output-format", "json", "--output-path", report.toString());

        assertThat(result.exitCode()).isEqualTo(2);
        assertThat(report).doesNotExist();
    }

    @Test
    @DisplayName("Glob-маска без совпадений -> exit code 2")
    void globWithoutMatchesExitsWithTwo() {
        var result = CliRunner.run("--path", SAMPLES.resolve("missing-*.log").toString());

        assertThat(result.exitCode()).isEqualTo(2);
    }

    @Test
    @DisplayName("Файл .txt читается")
    void readsTxtFile() throws IOException {
        Path txt = tempDir.resolve("copy.txt");
        Files.copy(SAMPLES.resolve("reference-codes.log"), txt);
        Path report = tempDir.resolve("txt.json");

        var result =
                CliRunner.run("--path", txt.toString(), "--output-format", "json", "--output-path", report.toString());

        assertThat(result.exitCode()).isZero();
        assertThat(readJson(report).get("totalRequestsCount").asLong()).isEqualTo(6);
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

    /** Читает JSON-отчёт, в который CLI складывает результат обработки источника. */
    private static JsonNode readJson(Path report) throws IOException {
        return MAPPER.readTree(Files.readString(report));
    }
}
