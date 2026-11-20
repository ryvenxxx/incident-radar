package academy.incidentradar.model;

import academy.incidentradar.parse.InputSource;
import java.nio.file.Path;
import java.util.List;

public record FileSource(Path path) implements InputSource {

    @Override
    public List<String> getFiles() {
        return List.of(path.toString());
    }
}
