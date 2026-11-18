package academy.incidentradar.mandatory.mr2;

import static org.assertj.core.api.Assertions.assertThat;

import academy.incidentradar.model.DateRange;
import academy.incidentradar.support.CliRunner;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Обязательные тесты: фильтрация по датам. */
@DisplayName("MR2. Фильтр по датам")
class DateFilterTest {

    private static final Path SAMPLES = Path.of("samples", "logs");

    private static final ObjectMapper MAPPER = new ObjectMapper();

    @TempDir
    Path tempDir;

    @Test
    @DisplayName("Без --from и --to обрабатываются все записи")
    void noFilterKeepsEverything() throws IOException {
        long total = totalRequests(
                "no-filter", "--path", SAMPLES.resolve("access-*.log").toString());

        assertThat(total).isEqualTo(3000);
    }

    @Test
    @DisplayName("Только --from: открытая правая граница")
    void onlyFromIsOpenEnded() throws IOException {
        long total =
                totalRequests("from", "--path", SAMPLES.resolve("access-*.log").toString(), "--from", "2025-03-02");

        assertThat(total).isEqualTo(1500);
    }

    @Test
    @DisplayName("Только --to: открытая левая граница")
    void onlyToIsOpenEnded() throws IOException {
        long total =
                totalRequests("to", "--path", SAMPLES.resolve("access-*.log").toString(), "--to", "2025-03-01");

        assertThat(total).isEqualTo(1500);
    }

    @Test
    @DisplayName("Обе границы: период включительно")
    void bothBoundsAreInclusive() throws IOException {
        long total = totalRequests(
                "both",
                "--path",
                SAMPLES.resolve("access-*.log").toString(),
                "--from",
                "2025-03-01",
                "--to",
                "2025-03-02");

        assertThat(total).isEqualTo(3000);

        DateRange range = new DateRange(LocalDate.of(2025, 3, 1), LocalDate.of(2025, 3, 2));
        assertThat(range.includes(LocalDate.of(2025, 3, 1))).isTrue();
        assertThat(range.includes(LocalDate.of(2025, 3, 2))).isTrue();
        assertThat(range.includes(LocalDate.of(2025, 2, 28))).isFalse();
        assertThat(range.includes(LocalDate.of(2025, 3, 3))).isFalse();
    }

    /** Запускает CLI с JSON-отчётом во временной директории и возвращает число обработанных запросов. */
    private long totalRequests(String reportName, String... args) throws IOException {
        Path report = tempDir.resolve(reportName + ".json");
        List<String> command = new ArrayList<>(List.of(args));
        command.add("--output-format");
        command.add("json");
        command.add("--output-path");
        command.add(report.toString());

        var result = CliRunner.run(command.toArray(String[]::new));

        assertThat(result.exitCode()).as("CLI завершился с ошибкой: %s", result).isZero();
        return MAPPER.readTree(Files.readString(report))
                .get("totalRequestsCount")
                .asLong();
    }
}
