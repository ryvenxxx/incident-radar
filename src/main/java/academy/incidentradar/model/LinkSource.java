package academy.incidentradar.model;

import academy.incidentradar.parse.InputSource;
import java.net.URI;

public record LinkSource(URI uri) implements InputSource {}
