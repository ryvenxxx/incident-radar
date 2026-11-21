package academy.incidentradar.exception;

/** Некорректное использование CLI: неверные аргументы, неподдерживаемый источник или комбинация опций. */
public class UsageException extends RuntimeException {
    public UsageException(String message) {
        super(message);
    }
}
