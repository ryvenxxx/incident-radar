package academy.incidentradar.exception;

/** Источник логов нельзя прочитать: нет файла, нет сети, сервер ответил ошибкой. */
public class InputReadException extends RuntimeException {
    public InputReadException(String message) {
        super(message);
    }

    public InputReadException(String message, Throwable cause) {
        super(message, cause);
    }
}
