package academy.incidentradar.formatters;

import academy.incidentradar.model.Statistics;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class MarkdownOutputFormatter implements OutputFormatter {

    @Override
    public String format(Statistics stat, List<String> files) {
        StringBuilder sb = new StringBuilder();

        sb.append("# Отчёт Incident Radar\n\n");

        sb.append("## Файлы\n\n");
        sb.append("| Файл |\n");
        sb.append("|---|\n");
        if (files.isEmpty()) {
            sb.append("| нет данных |\n");
        } else {
            for (String file : files) {
                sb.append("| ").append(escapeMarkdown(file)).append(" |\n");
            }
        }
        sb.append('\n');

        sb.append("## Общая статистика\n\n");
        sb.append("| Показатель | Значение |\n");
        sb.append("|:---|---:|\n");

        sb.append("| Всего запросов | ").append(stat.totalRequestsCount()).append(" |\n");

        sb.append("| Средний размер ответа | ")
                .append(String.format(Locale.ROOT, "%.2f", stat.averageResponseSize()))
                .append(" байт |\n");

        sb.append("| Максимальный размер ответа | ")
                .append(stat.maxResponseSize())
                .append(" байт |\n");

        sb.append("| 95-й перцентиль размера ответа | ")
                .append(stat.p95ResponseSize())
                .append(" байт |\n\n");

        sb.append("## Распределение кодов ответа\n\n");
        sb.append("| Код ответа | Количество запросов |\n");
        sb.append("|---:|---:|\n");

        stat.codesDistribution().entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .forEach(entry -> sb.append("| ")
                        .append(entry.getKey())
                        .append(" | ")
                        .append(entry.getValue())
                        .append(" |\n"));

        sb.append("\n## Топ-10 запрашиваемых ресурсов\n\n");
        sb.append("| Место | Ресурс | Количество запросов |\n");
        sb.append("|---:|:---|---:|\n");

        for (int i = 0; i < stat.top10().size(); i++) {
            Map.Entry<String, Long> entry = stat.top10().get(i);

            sb.append("| ")
                    .append(i + 1)
                    .append(" | ")
                    .append(escapeMarkdown(entry.getKey()))
                    .append(" | ")
                    .append(entry.getValue())
                    .append(" |\n");
        }

        return sb.toString();
    }

    private String escapeMarkdown(String value) {
        return value.replace("\\", "\\\\")
                .replace("|", "\\|")
                .replace("\n", " ")
                .replace("\r", " ");
    }
}
