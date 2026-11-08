package academy.incidentradar.formatters;

import academy.incidentradar.model.Report;

public interface OutputFormatter {
    String format(Report text);
}
