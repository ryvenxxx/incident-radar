package academy.incidentradar.mandatory.mr1;

import static org.assertj.core.api.Assertions.assertThat;

import academy.incidentradar.support.CliRunner;
import java.nio.file.Path;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

/** Обязательные тесты: валидация аргументов командной строки. */
@DisplayName("MR1. Валидация аргументов CLI")
class CliValidationTest {
    private static final Path SAMPLES = Path.of("samples", "logs");

    @Test
    @DisplayName("Не передан обязательный --path -> exit code 2")
    void missingPathExitsWithTwo() {
        var result = CliRunner.run("--path");

        assertThat(result.exitCode()).isEqualTo(2);
    }

    @ParameterizedTest
    @ValueSource(strings = {"xml", "csv", "txt"})
    @DisplayName("Неподдерживаемый --output-format \"{0}\" -> exit code 2")
    void unsupportedOutputFormatExitsWithTwo(String format) {
        var result =
                CliRunner.run("--path", SAMPLES.resolve("access-2025-03-01.log").toString(), "--output-format", format);

        assertThat(result.exitCode()).isEqualTo(2);
    }

    @ParameterizedTest
    @CsvSource({"2025-03-02, 2025-03-01", "2025-03-01, 2025-03-01"})
    @DisplayName("--from больше или равен --to -> exit code 2")
    void fromNotBeforeToExitsWithTwo(String from, String to) {
        var result = CliRunner.run(
                "--path", SAMPLES.resolve("access-2025-03-01.log").toString(), "--from", from, "--to", to);

        assertThat(result.exitCode()).isEqualTo(2);
    }

    @Test
    @DisplayName("Несуществующий локальный файл -> exit code 2")
    void missingLocalFileExitsWithTwo() {
        var result = CliRunner.run("--path", SAMPLES.resolve("not_existing.log").toString());

        assertThat(result.exitCode()).isEqualTo(2);
    }

    @ParameterizedTest
    @CsvSource({"JSON, report.txt", "JSON, report.md", "MARKDOWN, report.json", "MARKDOWN, report.txt"})
    @DisplayName("Расширение файла отчёта не соответствует формату -> exit code 2")
    void outputExtensionMismatchExitsWithTwo(String format, String outputPath) {
        var result = CliRunner.run(
                "--path",
                SAMPLES.resolve("access-2025-03-01.log").toString(),
                "--output-format",
                format,
                "--output-path",
                outputPath);

        assertThat(result.exitCode()).isEqualTo(2);
    }
}
