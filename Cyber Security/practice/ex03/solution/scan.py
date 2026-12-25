"""Usage: python3 scan.py HOST FIRST_PORT LAST_PORT      prints one open port per line"""
import socket
import sys

SCOPE = {"127.0.0.1"}  # the only host this script may ever contact


def is_open(host, port):
    with socket.socket() as s:
        s.settimeout(0.5)
        return s.connect_ex((host, port)) == 0


def main():
    host, first, last = sys.argv[1], int(sys.argv[2]), int(sys.argv[3])
    if host not in SCOPE:
        sys.exit(f"{host} is not in scope. Allowed: {SCOPE}")
    for port in range(first, last + 1):
        if is_open(host, port):
            print(port)


if __name__ == "__main__":
    main()
