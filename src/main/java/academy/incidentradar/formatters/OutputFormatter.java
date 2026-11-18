package academy.incidentradar.formatters;

import academy.incidentradar.model.Statistics;

public interface OutputFormatter {
    String format(Statistics stat);
}
