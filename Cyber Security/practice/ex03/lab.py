"""Starts a few small services on 127.0.0.1, ports 8300 to 8399. Stop with Ctrl+C."""
import random
import socketserver
import threading
import time

PLANNED = {8301: "website", 8310: "API"}


def start(surprises):
    """Starts all services in the background and returns them."""
    names = {**PLANNED, **{port: "forgotten debug console" for port in surprises}}
    servers = []
    for port, name in names.items():
        class Hello(socketserver.BaseRequestHandler):
            text = f"SplitSafe {name}\n".encode()

            def handle(self):
                try:
                    self.request.sendall(self.text)
                except OSError:
                    pass  # the scanner has already hung up

        class Server(socketserver.ThreadingTCPServer):
            allow_reuse_address = True
            daemon_threads = True

        server = Server(("127.0.0.1", port), Hello)
        threading.Thread(target=server.serve_forever, daemon=True).start()
        servers.append(server)
    return servers


if __name__ == "__main__":
    start([random.choice([p for p in range(8320, 8399)])])
    print("The lab is running on 127.0.0.1. Planned ports:", ", ".join(f"{p} ({n})" for p, n in PLANNED.items()))
    print("There may be more. Stop with Ctrl+C.")
    try:
        while True:
            time.sleep(1)
    except KeyboardInterrupt:
        pass
