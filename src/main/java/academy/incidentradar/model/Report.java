package academy.incidentradar.model;

public record Report(
        String files, int totalRequestsCount, int responseSizeInBytes, String resources, int responseCode) {}
