package academy.incidentradar.mandatory.mr2;

import static org.assertj.core.api.Assertions.assertThat;

import academy.incidentradar.model.LogRecord;
import academy.incidentradar.parse.LogParser;
import academy.incidentradar.support.CliRunner;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.OffsetDateTime;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Обязательные тесты: разбор строки лога. */
@DisplayName("MR2. Парсер строки лога")
class LogParsingTest {

    private static final Path SAMPLES = Path.of("samples", "logs");

    private static final String REFERENCE_LINE =
            "93.180.71.3 - - [17/May/2015:08:05:32 +0000] \"GET /downloads/product_1 HTTP/1.1\" 304 0 \"-\" \"Debian APT-HTTP/1.3\"";

    private static final ObjectMapper MAPPER = new ObjectMapper();

    @TempDir
    Path tempDir;

    @Test
    @DisplayName("Эталонная строка разбирается на корректные поля")
    void referenceLineIsParsedCorrectly() {
        LogRecord record = LogParser.parse(REFERENCE_LINE).orElseThrow();

        assertThat(record.remoteAddr()).isEqualTo("93.180.71.3");
        assertThat(record.remoteUser()).isEqualTo("-");
        assertThat(record.timestamp()).isEqualTo(OffsetDateTime.parse("2015-05-17T08:05:32Z"));
        assertThat(record.method()).isEqualTo("GET");
        assertThat(record.resource()).isEqualTo("/downloads/product_1");
        assertThat(record.protocol()).isEqualTo("HTTP/1.1");
        assertThat(record.statusCode()).isEqualTo(304);
        assertThat(record.bodyBytesSent()).isZero();
        assertThat(record.referer()).isEqualTo("-");
        assertThat(record.userAgent()).isEqualTo("Debian APT-HTTP/1.3");
    }

    @Test
    @DisplayName("Метод, ресурс и протокол разбираются в три отдельных поля")
    void requestIsSplitIntoThreeFields() {
        LogRecord record = LogParser.parse(REFERENCE_LINE).orElseThrow();

        assertThat(record.method()).isEqualTo("GET");
        assertThat(record.resource()).isEqualTo("/downloads/product_1");
        assertThat(record.protocol()).isEqualTo("HTTP/1.1");
        assertThat(record.method() + " " + record.resource() + " " + record.protocol())
                .isEqualTo("GET /downloads/product_1 HTTP/1.1");
    }

    @Test
    @DisplayName("Битая строка пропускается с warning'ом, программа не падает")
    void malformedLineIsSkippedWithWarning() throws IOException {
        assertThat(LogParser.parse("это вообще не лог")).isEmpty();
        assertThat(LogParser.parse(
                        "93.180.71.3 - - [НЕ-ДАТА] \"GET /api/v1/cards HTTP/1.1\" 200 512 \"-\" \"curl/8.7.1\""))
                .isEmpty();

        Path report = tempDir.resolve("malformed.json");

        var result = CliRunner.run(
                "--path",
                SAMPLES.resolve("malformed.log").toString(),
                "--output-format",
                "json",
                "--output-path",
                report.toString());

        assertThat(result.exitCode()).isZero();
        assertThat(result.stderr()).containsIgnoringCase("skipped malformed log line");
        assertThat(MAPPER.readTree(Files.readString(report))
                        .get("totalRequestsCount")
                        .asLong())
                .isEqualTo(7);
    }
}
