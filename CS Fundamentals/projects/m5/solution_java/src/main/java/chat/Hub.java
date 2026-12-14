package chat;

import java.util.concurrent.ConcurrentHashMap;

public final class Hub {
    private final ConcurrentHashMap<String, Room> rooms = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, Member> online = new ConcurrentHashMap<>();

    public Room room(String name) {
        return rooms.computeIfAbsent(name, Room::new);
    }

    public Room existing(String name) {
        return rooms.get(name);
    }

    /** One live TCP connection per user. false = that user is already connected. */
    public boolean login(String user, Member member) {
        return online.putIfAbsent(user, member) == null;
    }

    public void logout(String user, Member member) {
        online.remove(user, member);
    }
}
