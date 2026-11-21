package academy.incidentradar.mandatory.mr3;

import static org.assertj.core.api.Assertions.assertThat;

import academy.incidentradar.support.CliRunner;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

@DisplayName("MR3. Отчёты и коды возврата")
class ReportAndExitCodeTest {

    private static final Path SAMPLES = Path.of("samples", "logs");

    private static final String SIZES_LOG = "reference-sizes.log";

    private static final ObjectMapper MAPPER = new ObjectMapper();

    @TempDir
    Path tempDir;

    @Test
    @DisplayName("JSON-отчёт валиден и содержит все обязательные поля")
    void jsonReportIsValidAndComplete() throws IOException {
        Path report = tempDir.resolve("report.json");

        var result = run("--output-format", "json", "--output-path", report.toString());

        assertThat(result.exitCode()).as("CLI завершился с ошибкой: %s", result).isZero();

        JsonNode json = readJson(report);

        List<String> fieldNames = new ArrayList<>();
        json.fieldNames().forEachRemaining(fieldNames::add);
        assertThat(fieldNames)
                .containsExactlyInAnyOrder(
                        "files", "totalRequestsCount", "responseSizeInBytes", "resources", "responseCodes");

        JsonNode files = json.get("files");
        assertThat(files.size()).isEqualTo(1);
        assertThat(files.get(0).asText()).isEqualTo(SAMPLES.resolve(SIZES_LOG).toString());

        assertThat(json.get("totalRequestsCount").asLong()).isEqualTo(5);

        JsonNode responseSize = json.get("responseSizeInBytes");
        assertThat(responseSize.get("average").asDouble()).isEqualTo(300.0);
        assertThat(responseSize.get("max").asLong()).isEqualTo(500);
        assertThat(responseSize.get("p95").asLong()).isEqualTo(500);

        JsonNode resources = json.get("resources");
        assertThat(resources.size()).isEqualTo(1);
        assertThat(resources.get(0).get("resource").asText()).isEqualTo("/api/v1/cards");
        assertThat(resources.get(0).get("requests").asLong()).isEqualTo(5);

        assertThat(json.get("responseCodes").get("200").asLong()).isEqualTo(5);
    }

    @Test
    @DisplayName("Markdown-отчёт содержит заголовок и таблицы")
    void markdownReportHasHeaderAndTables() throws IOException {
        Path report = tempDir.resolve("report.md");

        var result = run("--output-format", "markdown", "--output-path", report.toString());

        assertThat(result.exitCode()).as("CLI завершился с ошибкой: %s", result).isZero();

        String markdown = Files.readString(report);

        assertThat(markdown).startsWith("# ");
        assertThat(markdown).contains("|---");
        assertThat(markdown).contains("Всего запросов");
        assertThat(markdown).contains("300.00");
        assertThat(markdown).contains("500");
        assertThat(markdown).contains("/api/v1/cards");
        assertThat(markdown).contains(SIZES_LOG);
    }

    @Test
    @DisplayName("Существующий файл отчёта не перезаписывается -> ошибка")
    void existingOutputFileIsNotOverwritten() throws IOException {
        Path existing = tempDir.resolve("existing.json");
        Files.writeString(existing, "sentinel");

        var result = run("--output-format", "json", "--output-path", existing.toString());

        assertThat(result.exitCode())
                .as("Существующий output-файл должен давать exit code 2: %s", result)
                .isEqualTo(2);
        assertThat(existing).hasContent("sentinel");
    }

    @Test
    @DisplayName("Успешный запуск -> exit code 0")
    void successfulRunExitsWithZero() throws IOException {
        Path report = tempDir.resolve("success.json");

        var result = run("--output-format", "json", "--output-path", report.toString());

        assertThat(result.exitCode()).as("CLI завершился с ошибкой: %s", result).isZero();
        assertThat(report).exists();
        assertThat(readJson(report).get("totalRequestsCount").asLong()).isEqualTo(5);
    }

    @Test
    @DisplayName("Некорректное использование -> exit code 2, а не 1")
    void misuseExitsWithTwoNotOne() throws IOException {
        Path existing = tempDir.resolve("existing.json");
        Files.writeString(existing, "sentinel");

        assertThat(CliRunner.run().exitCode())
                .as("не передан обязательный --path")
                .isEqualTo(2);

        assertThat(CliRunner.run("--path", SAMPLES.resolve("no-such-file.log").toString())
                        .exitCode())
                .as("несуществующий локальный файл")
                .isEqualTo(2);

        assertThat(run("--from", "2025-03-02", "--to", "2025-03-01").exitCode())
                .as("--from больше --to")
                .isEqualTo(2);

        assertThat(run(
                                "--output-format",
                                "json",
                                "--output-path",
                                tempDir.resolve("report.md").toString())
                        .exitCode())
                .as("расширение отчёта не соответствует формату")
                .isEqualTo(2);

        assertThat(run("--output-format", "json", "--output-path", existing.toString())
                        .exitCode())
                .as("output-файл уже существует")
                .isEqualTo(2);
    }

    @Test
    @DisplayName("Без --output-path консольный отчёт уходит в stdout")
    void consoleReportGoesToStdout() {
        var result = run();

        assertThat(result.exitCode()).as("CLI завершился с ошибкой: %s", result).isZero();
        assertThat(result.stdout()).contains("Всего запросов: 5").contains("средний: 300.00");
        assertThat(result.stderr()).doesNotContain("Exception");
    }

    @Test
    @DisplayName("console вместе с --output-path -> ошибка использования")
    void consoleWithOutputPathIsUsageError() {
        var result = run("--output-path", tempDir.resolve("report.txt").toString());

        assertThat(result.exitCode()).isEqualTo(2);
    }

    @Test
    @DisplayName("Непредвиденная ошибка записи отчёта -> exit code 1, а не 2")
    void writeFailureExitsWithOne() {
        var result = run(
                "--output-format",
                "json",
                "--output-path",
                tempDir.resolve("missing-dir").resolve("report.json").toString());

        assertThat(result.exitCode()).isEqualTo(1);
    }

    /** Запускает CLI на эталонном файле с дополнительными аргументами. */
    private static CliRunner.Result run(String... extraArgs) {
        List<String> args = new ArrayList<>();
        args.add("--path");
        args.add(SAMPLES.resolve(SIZES_LOG).toString());
        args.addAll(List.of(extraArgs));

        return CliRunner.run(args.toArray(String[]::new));
    }

    /** Читает JSON-отчёт, записанный CLI. */
    private static JsonNode readJson(Path report) throws IOException {
        return MAPPER.readTree(Files.readString(report));
    }
}
