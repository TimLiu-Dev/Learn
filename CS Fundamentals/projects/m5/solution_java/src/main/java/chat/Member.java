package chat;

/** A TCP client inside a room. */
public interface Member extends Subscriber {
    String name();

    boolean isOpen();

    void reply(String line);
}
