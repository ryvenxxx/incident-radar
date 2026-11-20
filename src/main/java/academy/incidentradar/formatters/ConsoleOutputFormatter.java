package academy.incidentradar.formatters;

import academy.incidentradar.model.Statistics;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Отчёт для терминала: те же данные, что в JSON и Markdown, но простым текстом. */
public class ConsoleOutputFormatter implements OutputFormatter {

    private static final String NO_DATA = "  нет данных\n";

    @Override
    public String format(Statistics stat, List<String> files) {
        StringBuilder sb = new StringBuilder("Отчёт Incident Radar\n");
        sb.append("====================\n\n");

        appendFiles(sb, files);
        appendSummary(sb, stat);
        appendResponseCodes(sb, stat.codesDistribution());
        appendTopResources(sb, stat.top10());

        return sb.toString();
    }

    private void appendFiles(StringBuilder sb, List<String> files) {
        sb.append("Файлы:\n");
        if (files.isEmpty()) {
            sb.append(NO_DATA);
        } else {
            files.forEach(file -> sb.append("  - ").append(file).append('\n'));
        }
        sb.append('\n');
    }

    private void appendSummary(StringBuilder sb, Statistics stat) {
        sb.append("Всего запросов: ").append(stat.totalRequestsCount()).append("\n\n");

        sb.append("Размер ответа, байт:\n");
        sb.append("  средний: ")
                .append(String.format(Locale.ROOT, "%.2f", stat.averageResponseSize()))
                .append('\n');
        sb.append("  максимум: ").append(stat.maxResponseSize()).append('\n');
        sb.append("  p95: ").append(stat.p95ResponseSize()).append("\n\n");
    }

    private void appendResponseCodes(StringBuilder sb, Map<Integer, Long> codes) {
        sb.append("Коды ответа:\n");
        if (codes.isEmpty()) {
            sb.append(NO_DATA);
        } else {
            codes.entrySet().stream()
                    .sorted(Map.Entry.comparingByKey())
                    .forEach(entry -> sb.append("  ")
                            .append(entry.getKey())
                            .append(": ")
                            .append(entry.getValue())
                            .append('\n'));
        }
        sb.append('\n');
    }

    private void appendTopResources(StringBuilder sb, List<Map.Entry<String, Long>> topResources) {
        sb.append("Топ-10 ресурсов:\n");
        if (topResources.isEmpty()) {
            sb.append(NO_DATA);
        } else {
            for (int i = 0; i < topResources.size(); i++) {
                Map.Entry<String, Long> entry = topResources.get(i);

                sb.append("  ")
                        .append(i + 1)
                        .append(". ")
                        .append(entry.getKey())
                        .append(" — ")
                        .append(entry.getValue())
                        .append('\n');
            }
        }
    }
}
