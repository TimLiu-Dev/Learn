package chat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import org.junit.jupiter.api.Test;

class RoomTest {
    /** A member that records what it's given, or refuses after {@code capacity} frames like a full outbox. */
    static final class FakeMember implements Member {
        final String name;
        final int capacity;
        final List<String> frames = new ArrayList<>();
        boolean evicted = false;

        FakeMember(String name, int capacity) {
            this.name = name;
            this.capacity = capacity;
        }

        @Override public String name() { return name; }

        @Override public boolean isOpen() { return !evicted; }

        @Override public void reply(String line) {
            if (frames.size() >= capacity) evicted = true;
            else frames.add(line);
        }

        @Override public void deliver(long seq, String line) { reply(line); }
    }

    @Test
    void theReplyComesBeforeTheEventItCauses() {
        Room room = new Room("lobby");
        var ann = new FakeMember("ann", Integer.MAX_VALUE);
        assertTrue(room.join(ann));
        assertTrue(room.say(ann, "hi"));
        assertEquals(List.of("OK", "JOINED lobby ann", "OK", "MSG lobby ann hi"), ann.frames);
        assertFalse(room.join(ann), "joining twice");
    }

    @Test
    void concurrentSendersOneOrderForEveryMember() throws Exception {
        Room room = new Room("r");
        List<FakeMember> members = new ArrayList<>();
        for (int i = 1; i <= 4; i++) members.add(new FakeMember("m" + i, Integer.MAX_VALUE));
        members.forEach(room::join);
        var start = new CountDownLatch(1);
        List<Thread> senders = new ArrayList<>();
        for (FakeMember m : members) {
            senders.add(Thread.ofPlatform().start(() -> {
                try { start.await(); } catch (InterruptedException e) { return; }
                for (int k = 0; k < 500; k++) room.say(m, m.name + "-" + k);
            }));
        }
        start.countDown();
        for (Thread t : senders) t.join();
        List<String> first = members.getFirst().frames.stream().filter(f -> f.startsWith("MSG")).toList();
        assertEquals(2000, first.size());
        for (FakeMember m : members) assertEquals(first, m.frames.stream().filter(f -> f.startsWith("MSG")).toList());
    }

    @Test
    void aFullMemberIsReportedAndTheOthersStillGetEverything() {
        Room room = new Room("r");
        var slow = new FakeMember("slow", 3);
        var fast = new FakeMember("fast", Integer.MAX_VALUE);
        room.join(slow);
        room.join(fast);
        for (int i = 0; i < 10; i++) room.say(fast, "m" + i);
        assertTrue(slow.evicted);
        assertEquals(10, fast.frames.stream().filter(f -> f.startsWith("MSG")).count());
    }
}
