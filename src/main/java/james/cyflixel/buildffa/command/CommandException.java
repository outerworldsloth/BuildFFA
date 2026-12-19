package james.cyflixel.buildffa.command;

/** A command failed in a way the sender should be told about. The message is already formatted. */
public class CommandException extends Exception {

    private static final long serialVersionUID = 1L;

    public CommandException(String message) {
        super(message);
    }
}
