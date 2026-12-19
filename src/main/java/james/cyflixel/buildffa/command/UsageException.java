package james.cyflixel.buildffa.command;

/** Thrown by a handler when the arguments do not fit; the router prints the correct usage. */
public final class UsageException extends CommandException {

    private static final long serialVersionUID = 1L;

    public UsageException() {
        super("usage");
    }
}
