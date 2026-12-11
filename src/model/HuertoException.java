package model;

public class HuertoException extends Exception {
    public HuertoException(String message) {
        super(message);
    }

    public HuertoException(String message, Throwable cause) {
        super(message, cause);
    }
}