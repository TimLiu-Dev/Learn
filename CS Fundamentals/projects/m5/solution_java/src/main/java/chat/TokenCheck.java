package chat;

public sealed interface TokenCheck {
    record Valid(String user) implements TokenCheck { }

    record Bad() implements TokenCheck { }

    record Expired() implements TokenCheck { }
}
