package academy.incidentradar.model;

import academy.incidentradar.formatters.ConsoleOutputFormatter;
import academy.incidentradar.formatters.JsonOutputFormatter;
import academy.incidentradar.formatters.MarkdownOutputFormatter;
import academy.incidentradar.formatters.OutputFormatter;

public enum OutputFormat {
    MARKDOWN(".md") {
        @Override
        public OutputFormatter createFormatter() {
            return new MarkdownOutputFormatter();
        }
    },

    JSON(".json") {
        @Override
        public OutputFormatter createFormatter() {
            return new JsonOutputFormatter();
        }
    },

    CONSOLE("") {
        @Override
        public OutputFormatter createFormatter() {
            return new ConsoleOutputFormatter();
        }
    };

    private final String extension;

    OutputFormat(String extension) {
        this.extension = extension;
    }

    public String getExtension() {
        return extension;
    }

    public abstract OutputFormatter createFormatter();
}
