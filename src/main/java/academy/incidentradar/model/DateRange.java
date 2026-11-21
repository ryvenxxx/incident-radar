package academy.incidentradar.model;

import academy.incidentradar.exception.UsageException;
import java.time.LocalDate;
import org.jspecify.annotations.Nullable;

public record DateRange(@Nullable LocalDate from, @Nullable LocalDate to) {
    public DateRange {
        if (from != null && to != null && !from.isBefore(to)) {
            throw new UsageException("--from must not be later than --to");
        }
    }

    public boolean includes(LocalDate date) {
        boolean afterFrom = from == null || !date.isBefore(from);
        boolean beforeTo = to == null || !date.isAfter(to);

        return afterFrom && beforeTo;
    }
}
