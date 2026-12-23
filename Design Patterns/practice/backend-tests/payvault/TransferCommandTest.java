package payvault;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class TransferCommandTest {
    @Test void acceptsAValidTransfer() { assertEquals(5, new TransferCommand("a", "b", 5).cents()); }
    @Test void rejectsInvalidInput() {
        assertThrows(IllegalArgumentException.class, () -> new TransferCommand(" ", "b", 5));
        assertThrows(IllegalArgumentException.class, () -> new TransferCommand("a", null, 5));
        assertThrows(IllegalArgumentException.class, () -> new TransferCommand("a", "a", 5));
        assertThrows(IllegalArgumentException.class, () -> new TransferCommand("a", "b", 0));
    }
}
