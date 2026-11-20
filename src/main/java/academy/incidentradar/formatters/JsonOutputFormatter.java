package academy.incidentradar.formatters;

import academy.incidentradar.model.Statistics;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

public class JsonOutputFormatter implements OutputFormatter {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    @Override
    public String format(Statistics stat, List<String> files) {
        Map<String, Object> result = new LinkedHashMap<>();

        result.put("files", files);
        result.put("totalRequestsCount", stat.totalRequestsCount());

        Map<String, Object> responseSize = new LinkedHashMap<>();
        responseSize.put(
                "average", BigDecimal.valueOf(stat.averageResponseSize()).setScale(2, RoundingMode.HALF_UP));
        responseSize.put("max", stat.maxResponseSize());
        responseSize.put("p95", stat.p95ResponseSize());
        result.put("responseSizeInBytes", responseSize);

        List<Map<String, Object>> resources = new ArrayList<>();

        for (Map.Entry<String, Long> entry : stat.top10()) {
            Map<String, Object> resource = new LinkedHashMap<>();

            resource.put("resource", entry.getKey());
            resource.put("requests", entry.getValue());

            resources.add(resource);
        }

        result.put("resources", resources);
        result.put("responseCodes", new TreeMap<>(stat.codesDistribution()));

        try {
            return MAPPER.writerWithDefaultPrettyPrinter().writeValueAsString(result);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Failed to generate JSON report", e);
        }
    }
}
