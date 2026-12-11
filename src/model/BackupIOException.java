package model;

public class BackupIOException extends Exception {
    public BackupIOException(String message) {
        super(message);
    }

    public BackupIOException(String message, Throwable cause) {
        super(message, cause);
    }
}