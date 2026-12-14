package app.kingpr.github;

/** Raised when an external command fails. */
public class CommandException extends RuntimeException {

  /** Creates the exception with a message. */
  public CommandException(String message) {
    super(message);
  }

  /** Creates the exception with a message and cause. */
  public CommandException(String message, Throwable cause) {
    super(message, cause);
  }
}
