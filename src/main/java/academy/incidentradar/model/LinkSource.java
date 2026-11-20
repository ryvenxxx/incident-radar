package academy.incidentradar.model;

import academy.incidentradar.parse.InputSource;
import java.net.URI;
import java.util.List;

public record LinkSource(URI uri) implements InputSource {

    @Override
    public List<String> getFiles() {
        return List.of(uri.toString());
    }
}
