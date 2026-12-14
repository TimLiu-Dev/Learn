package libsys.application;

import java.util.function.Consumer;

/** Driven port: where events come from (a file today; a queue tomorrow). */
public interface EventSource {
    void forEach(Consumer<Event> handler);
}
