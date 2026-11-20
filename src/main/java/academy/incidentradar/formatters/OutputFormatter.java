package academy.incidentradar.formatters;

import academy.incidentradar.model.Statistics;
import java.util.List;

public interface OutputFormatter {
    String format(Statistics stat, List<String> files);
}
