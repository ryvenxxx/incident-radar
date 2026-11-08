package academy.incidentradar.model;

import academy.incidentradar.parse.InputSource;
import java.nio.file.Path;

public record FileSource(Path path) implements InputSource {}
