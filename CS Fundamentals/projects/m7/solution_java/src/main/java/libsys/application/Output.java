package libsys.application;

/** Driven port: where report lines go. */
@FunctionalInterface
public interface Output {
    void line(String text);
}
