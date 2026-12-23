import { useEffect, useState } from "react";

export interface OnlineStatusProps {
  room: string;
  subscribe: (room: string, listener: (online: boolean) => void) => () => void;
}

// A new key gives each room fresh state, so nothing has to be reset by hand.
export function OnlineStatus(props: OnlineStatusProps) {
  return <RoomStatus key={props.room} {...props} />;
}

function RoomStatus({ room, subscribe }: OnlineStatusProps) {
  const [online, setOnline] = useState(false);
  useEffect(() => subscribe(room, setOnline), [room, subscribe]);
  return <p role="status">{room}: {online ? "Online" : "Offline"}</p>;
}
