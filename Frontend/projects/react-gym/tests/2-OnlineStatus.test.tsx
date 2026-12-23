import { act, render, screen } from "@testing-library/react";
import { OnlineStatus } from "#gym/2-OnlineStatus";

function fakeRooms() {
  const listeners = new Map<string, Set<(online: boolean) => void>>();
  return {
    subscribe(room: string, listener: (online: boolean) => void) {
      if (!listeners.has(room)) listeners.set(room, new Set());
      listeners.get(room)!.add(listener);
      return () => void listeners.get(room)!.delete(listener);
    },
    emit: (room: string, online: boolean) => act(() => listeners.get(room)?.forEach((l) => l(online))),
    count: (room: string) => listeners.get(room)?.size ?? 0,
  };
}

test("is a function component", () => {
  expect("isReactComponent" in (OnlineStatus.prototype ?? {})).toBe(false);
});

test("shows live status and cleans up", () => {
  const rooms = fakeRooms();
  const { unmount } = render(<OnlineStatus room="A" subscribe={rooms.subscribe} />);
  expect(screen.getByRole("status")).toHaveTextContent("A: Offline");
  rooms.emit("A", true);
  expect(screen.getByRole("status")).toHaveTextContent("A: Online");
  unmount();
  expect(rooms.count("A")).toBe(0);
});

test("follows the room prop", () => {
  const rooms = fakeRooms();
  const { rerender } = render(<OnlineStatus room="A" subscribe={rooms.subscribe} />);
  rooms.emit("A", true);
  rerender(<OnlineStatus room="B" subscribe={rooms.subscribe} />);
  expect(screen.getByRole("status")).toHaveTextContent("B: Offline");
  expect(rooms.count("A")).toBe(0);
  rooms.emit("B", true);
  expect(screen.getByRole("status")).toHaveTextContent("B: Online");
});
