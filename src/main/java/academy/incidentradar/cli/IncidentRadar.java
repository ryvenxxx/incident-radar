package academy.incidentradar.cli;

import academy.incidentradar.exception.InputReadException;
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

            try (Stream<String> rawLogLine = InputResolver.resolve(source)) {
                var parsedLines = LineParser.lineParse(rawLogLine, dateRange);
                var statistics = StatisticCollector.collect(parsedLines);
                String report = outputFormat.createFormatter().format(statistics, source.getFiles());

                if (pathToOutput == null) {
                    System.out.print(report);
                } else {
                    Files.writeString(pathToOutput, report, StandardCharsets.UTF_8);
                }
            } catch (InputReadException | UncheckedIOException | IOException ex) {
                return 2;
            }
        } catch (FileAlreadyExistsException | IllegalArgumentException e) {
            System.out.println(e.getMessage());
            return 2;
        }
        return 0;
    }

    private void validateOutputPath() throws FileAlreadyExistsException {
        if (pathToOutput != null) {
            if (!pathToOutput.toString().endsWith(outputFormat.getExtension())) {
                throw new IllegalArgumentException("Указанное расширение не совпадает с выбранным форматом");
            }
            if (Files.exists(pathToOutput)) {
                throw new FileAlreadyExistsException(
                        "Файл по этому пути: '" + pathToOutput.toString() + "' уже существует");
            }
        }
    }
}
