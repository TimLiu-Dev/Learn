package chat;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.locks.ReentrantLock;

/**
 * One room. Its lock is the whole ordering story: every event gets its sequence number and is
 * put into every subscriber's outbox while the lock is held, so all subscribers see one order.
 * Nothing here writes to a socket, so a slow client can't hold the lock.
 */
public final class Room {
    private final String name;
    private final ReentrantLock lock = new ReentrantLock();
    private final Set<Member> members = new LinkedHashSet<>();
    private final Set<Subscriber> watchers = new LinkedHashSet<>();
    private long seq = 0;

    public Room(String name) {
        this.name = name;
    }

    /** false = already a member (or already closing). The reply goes out before the JOINED it causes. */
    public boolean join(Member member) {
        lock.lock();
        try {
            if (!member.isOpen() || !members.add(member)) return false;
            member.reply("OK");
            publish("JOINED " + name + " " + member.name());
            return true;
        } finally {
            lock.unlock();
        }
    }

    /** false = not a member. With {@code reply} the leaver gets OK; LEFT goes to those who remain. */
    public boolean leave(Member member, boolean reply) {
        lock.lock();
        try {
            if (!members.remove(member)) return false;
            if (reply) member.reply("OK");
            publish("LEFT " + name + " " + member.name());
            return true;
        } finally {
            lock.unlock();
        }
    }

    /** false = not a member. */
    public boolean say(Member member, String text) {
        lock.lock();
        try {
            if (!members.contains(member)) return false;
            member.reply("OK");
            publish("MSG " + name + " " + member.name() + " " + text);
            return true;
        } finally {
            lock.unlock();
        }
    }

    public List<String> who() {
        lock.lock();
        try {
            List<String> names = new ArrayList<>();
            for (Member m : members) names.add(m.name());
            names.sort(null);
            return names;
        } finally {
            lock.unlock();
        }
    }

    public void watch(Subscriber watcher) {
        lock.lock();
        try {
            watchers.add(watcher);
        } finally {
            lock.unlock();
        }
    }

    public void unwatch(Subscriber watcher) {
        lock.lock();
        try {
            watchers.remove(watcher);
        } finally {
            lock.unlock();
        }
    }

    private void publish(String line) {
        assert lock.isHeldByCurrentThread();
        seq++;
        for (Member m : members) m.deliver(seq, line);
        for (Subscriber w : watchers) w.deliver(seq, line);
    }
}
