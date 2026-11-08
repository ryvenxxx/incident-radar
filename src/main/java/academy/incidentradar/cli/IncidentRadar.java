package academy.incidentradar.cli;

import academy.incidentradar.exception.InputReadException;
import academy.incidentradar.model.OutputFormat;
import academy.incidentradar.parse.InputResolver;
import academy.incidentradar.parse.InputSource;
import academy.incidentradar.parse.SourceClassifier;
import java.io.UncheckedIOException;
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
    private @Nullable String pathToFile = null;

    @Option(
            names = {"--output-format", "-f"},
            description = "Формат отчета (json, markdown). По умолчанию: ${DEFAULT-VALUE}")
    private OutputFormat outputFormat = OutputFormat.JSON;

    @Option(
            names = {"--output-path", "-o"},
            description = "Путь и имя для отчета. По умолчанию в текущую папку с именем report")
    private @Nullable Path pathToOutput = null;

    @Option(names = "--from", description = "Граница даты в формате yyyy-mm-dd. Например от 2025-03-01")
    private @Nullable LocalDate dateFrom;

    @Option(names = "--to", description = "Граница даты в формате yyyy-mm-dd. Например до 2025-03-01")
    private @Nullable LocalDate dateTo;

    @Override
    public Integer call() throws Exception {
        if (pathToFile == null) {
            return 2;
        }
        if ((dateFrom != null && dateTo != null) && !dateFrom.isBefore(dateTo)) {
            System.out.println("--from должен быть раньше --to");
            return 2;
        }
        String extension = outputFormat == OutputFormat.JSON ? ".json" : ".md";
        Path outputPath = pathToOutput != null ? pathToOutput : Path.of("./report" + extension);
        if (!outputPath.toString().endsWith(extension)) {
            return 2;
        }

        InputSource source = SourceClassifier.classify(pathToFile);
        InputResolver resolver = new InputResolver();

        try (Stream<String> stringStream = resolver.resolve(source)) {
            stringStream.forEach(System.out::println);
        } catch (InputReadException | UncheckedIOException ex) {
            return 2;
        }
        System.out.println();
        System.out.println(pathToFile);
        System.out.println(outputPath);
        System.out.println(outputFormat);
        System.out.println(dateFrom);
        System.out.println(dateTo);
        return 0;
    }
}
