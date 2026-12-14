package app.kingpr.github;

/** Raised when a command ends because it was stopped. */
public class CommandStoppedException extends CommandException {

  private static final String STOPPED = "Stopped";

  /** Creates the exception. */
  public CommandStoppedException() {
    super(STOPPED);
  }
}
