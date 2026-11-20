package academy.incidentradar.model;

import academy.incidentradar.parse.GlobParser;
import academy.incidentradar.parse.InputSource;
import java.nio.file.Path;
import java.util.List;

public record GlobSource(String pattern) implements InputSource {
    @Override
    public List<String> getFiles() {
        return GlobParser.matchingFiles(pattern).stream().map(Path::toString).toList();
    }
}
