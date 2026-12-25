"""Usage: python3 scan.py HOST FIRST_PORT LAST_PORT      prints one open port per line"""
import socket
import sys

SCOPE = {"127.0.0.1"}  # the only host this script may ever contact


def is_open(host, port):
    # TODO: connect with a time limit of 0.5 seconds and return True when it worked
    return False


def main():
    host, first, last = sys.argv[1], int(sys.argv[2]), int(sys.argv[3])
    # TODO: refuse every host that is not in SCOPE, with sys.exit("message")
    for port in range(first, last + 1):
        if is_open(host, port):
            print(port)


if __name__ == "__main__":
    main()
