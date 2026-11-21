package academy.incidentradar.cli;

import academy.incidentradar.exception.InputReadException;
import academy.incidentradar.exception.UsageException;
import academy.incidentradar.model.DateRange;
import academy.incidentradar.model.OutputFormat;
import academy.incidentradar.parse.InputResolver;
import academy.incidentradar.parse.InputSource;
import academy.incidentradar.parse.LineParser;
import academy.incidentradar.parse.SourceClassifier;
import academy.incidentradar.statistics.StatisticCollector;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.stream.Stream;
import org.jspecify.annotations.Nullable;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;

@Command(name = "incident-radar", mixinStandardHelpOptions = true)
public class IncidentRadar implements Callable<Integer> {

    @Option(
            names = {"--path", "-p"},
            description = "Путь к файлу (.log, .txt), glob-маска или URL",
            required = true)
    private @Nullable String pathToFile;

    @Option(
            names = {"--output-format", "-f"},
            description = "Формат отчета (json, markdown, console). По умолчанию: ${DEFAULT-VALUE}")
    private OutputFormat outputFormat = OutputFormat.CONSOLE;

    @Option(
            names = {"--output-path", "-o"},
            description = "Путь и имя для отчета. По умолчанию в stdout")
    private @Nullable Path pathToOutput;

    @Option(names = "--from", description = "Граница даты в формате yyyy-mm-dd. Например от 2025-03-01")
    private @Nullable LocalDate dateFrom;

    @Option(names = "--to", description = "Граница даты в формате yyyy-mm-dd. Например до 2025-03-01")
    private @Nullable LocalDate dateTo;

    @Override
    public Integer call() {
        try {
            DateRange dateRange = new DateRange(dateFrom, dateTo);
            validateOutputPath();

            InputSource source = SourceClassifier.classify(pathToFile);
            List<String> files = source.getFiles();

            String report;
            try (Stream<String> rawLogLine = InputResolver.resolve(source, files)) {
                var parsedLines = LineParser.lineParse(rawLogLine, dateRange);
                var statistics = StatisticCollector.collect(parsedLines);
                report = outputFormat.createFormatter().format(statistics, files);
            }

            if (pathToOutput == null) {
                System.out.print(report);
            } else {
                Files.writeString(pathToOutput, report, StandardCharsets.UTF_8);
            }
            return 0;
        } catch (UsageException | FileAlreadyExistsException e) {
            // Некорректное использование: виноват вызывающий скрипт.
            System.err.println(e.getMessage());
            return 2;
        } catch (InputReadException | UncheckedIOException e) {
            // Источник нельзя прочитать: нет файла, нет сети, сервер ответил ошибкой.
            System.err.println(e.getMessage());
            return 2;
        } catch (IOException e) {
            // Запись отчёта сорвалась: это уже непредвиденная ошибка программы.
            System.err.println("Не удалось записать отчёт: " + e.getMessage());
            return 1;
        }
    }

    private void validateOutputPath() throws FileAlreadyExistsException {
        if (pathToOutput == null) {
            return;
        }
        if (outputFormat == OutputFormat.CONSOLE) {
            throw new UsageException("Для записи отчёта в файл укажите --output-format json или markdown");
        }
        if (!pathToOutput.toString().endsWith(outputFormat.getExtension())) {
            throw new UsageException("Указанное расширение не совпадает с выбранным форматом");
        }
        if (Files.exists(pathToOutput)) {
            throw new FileAlreadyExistsException("Файл по этому пути: '" + pathToOutput + "' уже существует");
        }
    }
}
