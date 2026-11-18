package academy.incidentradar.mandatory.mr2;

import static org.assertj.core.api.Assertions.assertThat;

import academy.incidentradar.model.LogRecord;
import academy.incidentradar.model.Statistics;
import academy.incidentradar.parse.LogParser;
import academy.incidentradar.statistics.StatisticCollector;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Обязательные тесты: подсчёт статистики. */
@DisplayName("MR2. Статистика")
class StatisticsTest {

    private static final Path SAMPLES = Path.of("samples", "logs");

    @Test
    @DisplayName("Распределение кодов: 200,200,404,500,500,500 -> 200:2, 404:1, 500:3")
    void responseCodesAreCounted() throws IOException {
        Statistics statistics = collectFrom("reference-codes.log");

        assertThat(statistics.codesDistribution())
                .containsExactlyInAnyOrderEntriesOf(Map.of(200, 2L, 404, 1L, 500, 3L));
    }

    @Test
    @DisplayName("Top-10 ресурсов отсортирован по убыванию количества")
    void topResourcesAreSortedDescending() throws IOException {
        Statistics statistics = collectFrom("access-2025-03-01.log", "access-2025-03-02.log");

        Comparator<Map.Entry<String, Long>> byCountDescending =
                Comparator.comparingLong(Map.Entry<String, Long>::getValue).reversed();

        assertThat(statistics.top10()).hasSize(10);
        assertThat(statistics.top10()).isSortedAccordingTo(byCountDescending);
        assertThat(statistics.top10().get(0).getKey()).isEqualTo("/api/v1/accounts");
        assertThat(statistics.top10().get(0).getValue()).isEqualTo(581L);
        assertThat(statistics.top10().get(1).getKey()).isEqualTo("/api/v1/cards");
        assertThat(statistics.top10().get(1).getValue()).isEqualTo(489L);
    }

    @Test
    @DisplayName("Размеры 100..500: average 300, max 500, p95 500")
    void responseSizeStatistics() throws IOException {
        Statistics statistics = collectFrom("reference-sizes.log");

        assertThat(statistics.averageResponseSize()).isEqualTo(300.0);
        assertThat(statistics.maxResponseSize()).isEqualTo(500L);
        assertThat(statistics.p95ResponseSize()).isEqualTo(500L);
    }

    @Test
    @DisplayName("Дробные значения округляются до 2 знаков после запятой")
    void fractionalValuesAreRoundedToTwoDecimals() {
        Statistics statistics =
                collect(Stream.of(record("/a", 200, 100), record("/b", 200, 200), record("/c", 200, 400)));

        assertThat(statistics.averageResponseSize()).isEqualTo(233.33);
        assertThat(statistics.maxResponseSize()).isEqualTo(400L);
    }

    /**
     * p95 считается методом nearest rank: берётся {@code ceil(0.95 * n)}-й элемент отсортированного по возрастанию ряда
     * (нумерация с единицы). Для {@code n = 100} и значений 1..100 это 95-й элемент, то есть 95; линейная интерполяция
     * дала бы 95.05. Для пяти значений 100..500 nearest rank даёт 500.
     */
    @Test
    @DisplayName("Выбранный метод расчёта p95 зафиксирован и воспроизводим")
    void p95MethodIsDocumentedAndStable() {
        Statistics hundredValues =
                collect(IntStream.rangeClosed(1, 100).mapToObj(size -> record("/resource", 200, size)));
        assertThat(hundredValues.p95ResponseSize()).isEqualTo(95L);

        Statistics fiveValues = collect(Stream.of(
                record("/resource", 200, 100),
                record("/resource", 200, 200),
                record("/resource", 200, 300),
                record("/resource", 200, 400),
                record("/resource", 200, 500)));
        assertThat(fiveValues.p95ResponseSize()).isEqualTo(500L);
    }

    /** Читает указанные файлы сэмплов, разбирает строки и считает статистику. */
    private static Statistics collectFrom(String... fileNames) throws IOException {
        List<String> lines = new ArrayList<>();
        for (String fileName : fileNames) {
            lines.addAll(Files.readAllLines(SAMPLES.resolve(fileName)));
        }

        return collect(lines.stream().map(LogParser::parse).flatMap(parsed -> parsed.stream()));
    }

    private static Statistics collect(Stream<LogRecord> records) {
        return StatisticCollector.collect(records);
    }

    private static LogRecord record(String resource, int statusCode, long bodyBytesSent) {
        return new LogRecord(
                "127.0.0.1",
                "-",
                OffsetDateTime.parse("2025-03-01T12:00:00Z"),
                "GET",
                resource,
                "HTTP/1.1",
                statusCode,
                bodyBytesSent,
                "-",
                "test");
    }
}
