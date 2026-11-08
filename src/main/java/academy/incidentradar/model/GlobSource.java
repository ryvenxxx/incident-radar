package academy.incidentradar.model;

import academy.incidentradar.parse.InputSource;

public record GlobSource(String pattern) implements InputSource {}
