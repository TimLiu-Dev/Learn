/**
 * Rewrite this legacy class as a function component with the same behaviour.
 * The class has a bug the tests catch: when `room` changes it stays subscribed to the old room.
 * - Subscribe on mount, unsubscribe on unmount, resubscribe when `room` changes.
 * - Show "Offline" again right after switching rooms, until the new room reports.
 */
import { Component } from "react";

export interface OnlineStatusProps {
  room: string;
  /** Calls the listener on every change; returns an unsubscribe function. */
  subscribe: (room: string, listener: (online: boolean) => void) => () => void;
}

export class OnlineStatus extends Component<OnlineStatusProps, { online: boolean }> {
  state = { online: false };
  unsubscribe?: () => void;

  componentDidMount() {
    this.unsubscribe = this.props.subscribe(this.props.room, (online) => this.setState({ online }));
  }

  componentWillUnmount() {
    this.unsubscribe?.();
  }

  render() {
    return <p role="status">{this.props.room}: {this.state.online ? "Online" : "Offline"}</p>;
  }
}
