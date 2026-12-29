/* Merges three sources into one stream of 16-byte frames on TCP port 9100.
 *   telemetryd /dev/ttyAMA3 /dev/telemetry_sensor can0        ("-" skips a source) */
#include <errno.h>
#include <fcntl.h>
#include <netinet/in.h>
#include <poll.h>
#include <signal.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <sys/socket.h>
#include <termios.h>
#include <unistd.h>
#include "frames.h"
#ifdef __linux__
#include <linux/can.h>
#include <linux/can/raw.h>
#include <net/if.h>
#endif

enum { UART, SENSOR, CAN, LISTEN, FIRST_CLIENT, MAX_CLIENTS = 4, FD_COUNT = FIRST_CLIENT + MAX_CLIENTS };
static struct pollfd fds[FD_COUNT];
static volatile sig_atomic_t stop;

static void on_signal(int sig) { (void)sig; stop = 1; }

static int open_source(const char *path) {
    if (strcmp(path, "-") == 0) return -1; /* poll() ignores negative descriptors */
    const int fd = open(path, O_RDONLY | O_NONBLOCK | O_NOCTTY);
    if (fd < 0) { perror(path); return -1; }
    struct termios tty;
    if (tcgetattr(fd, &tty) == 0) { /* only succeeds for a serial port */
        cfmakeraw(&tty);            /* no echo, no newline translation: these are raw bytes */
        cfsetspeed(&tty, B115200);
        tcsetattr(fd, TCSANOW, &tty);
    }
    return fd;
}

static int open_can(const char *name) {
#ifdef __linux__
    if (strcmp(name, "-") == 0) return -1;
    const int fd = socket(PF_CAN, SOCK_RAW | SOCK_NONBLOCK, CAN_RAW);
    struct sockaddr_can addr = { .can_family = AF_CAN, .can_ifindex = (int)if_nametoindex(name) };
    if (fd < 0 || addr.can_ifindex == 0 || bind(fd, (struct sockaddr *)&addr, sizeof addr) != 0) {
        perror(name);
        if (fd >= 0) close(fd);
        return -1;
    }
    return fd;
#else
    if (strcmp(name, "-") != 0) fprintf(stderr, "%s: SocketCAN needs Linux\n", name);
    return -1;
#endif
}

static int listen_on(uint16_t port) {
    const int fd = socket(AF_INET, SOCK_STREAM, 0), on = 1;
    struct sockaddr_in addr = { .sin_family = AF_INET, .sin_port = htons(port) }; /* 0.0.0.0: home lab only */
    setsockopt(fd, SOL_SOCKET, SO_REUSEADDR, &on, sizeof on);
    if (fd < 0 || bind(fd, (struct sockaddr *)&addr, sizeof addr) != 0 || listen(fd, MAX_CLIENTS) != 0) {
        perror("listen");
        exit(1);
    }
    return fd;
}

static void close_slot(int i) {
    close(fds[i].fd);
    fds[i].fd = -1;
    fds[i].revents = 0;
}

static void broadcast(const uint8_t frame[FRAME_SIZE]) {
    for (int i = FIRST_CLIENT; i < FD_COUNT; ++i) {
        if (fds[i].fd < 0) continue;
        /* A client that cannot keep up is dropped. It must never slow down the sensors. */
        if (send(fds[i].fd, frame, FRAME_SIZE, 0) != FRAME_SIZE) close_slot(i);
    }
}

static void accept_client(void) {
    const int fd = accept(fds[LISTEN].fd, NULL, NULL);
    if (fd < 0) return;
    fcntl(fd, F_SETFL, O_NONBLOCK);
    for (int i = FIRST_CLIENT; i < FD_COUNT; ++i) {
        if (fds[i].fd < 0) {
            fds[i] = (struct pollfd){ .fd = fd, .events = POLLIN };
            return;
        }
    }
    close(fd); /* full */
}

/* Returns false when the source has gone away. */
static bool read_bytes(int i, FrameParser *parser) {
    uint8_t in[256], frame[FRAME_SIZE];
    const ssize_t n = read(fds[i].fd, in, sizeof in);
    if (n < 0) return errno == EAGAIN || errno == EINTR;
    for (ssize_t k = 0; k < n; ++k)
        if (frame_push(parser, in[k], frame)) broadcast(frame);
    return n > 0;
}

static bool read_can(void) {
#ifdef __linux__
    static uint8_t seq;
    struct can_frame in;
    const ssize_t n = read(fds[CAN].fd, &in, sizeof in);
    if (n < 0) return errno == EAGAIN || errno == EINTR || errno == ENETDOWN;
    if (n == sizeof in && !(in.can_id & (CAN_EFF_FLAG | CAN_RTR_FLAG | CAN_ERR_FLAG))) {
        uint8_t frame[FRAME_SIZE];
        frame_from_can(frame, seq++, (uint16_t)(in.can_id & CAN_SFF_MASK), in.data, in.can_dlc);
        broadcast(frame);
    }
#endif
    return true;
}

int main(int argc, char **argv) {
    if (argc != 4) {
        fprintf(stderr, "usage: %s <uart> <sensor> <can interface>   (\"-\" skips one)\n", argv[0]);
        return 2;
    }
    static FrameParser parsers[2];
    struct sigaction sa = { .sa_handler = on_signal };
    sigaction(SIGINT, &sa, NULL);
    sigaction(SIGTERM, &sa, NULL);
    signal(SIGPIPE, SIG_IGN); /* a vanished client must not kill the daemon */

    for (int i = 0; i < FD_COUNT; ++i) fds[i] = (struct pollfd){ .fd = -1, .events = POLLIN };
    fds[UART].fd = open_source(argv[1]);
    fds[SENSOR].fd = open_source(argv[2]);
    fds[CAN].fd = open_can(argv[3]);
    const char *port = getenv("PORT");
    fds[LISTEN].fd = listen_on((uint16_t)(port ? atoi(port) : 9100));

    while (!stop) {
        if (poll(fds, FD_COUNT, -1) < 0) continue; /* EINTR: the loop checks stop */
        if (fds[LISTEN].revents & POLLIN) accept_client();
        for (int i = UART; i <= CAN; ++i) {
            if (fds[i].revents == 0) continue;
            const bool alive = i == CAN ? read_can() : read_bytes(i, &parsers[i]);
            if (!alive) {
                fprintf(stderr, "source %d closed, carrying on without it\n", i);
                close_slot(i);
            }
        }
        for (int i = FIRST_CLIENT; i < FD_COUNT; ++i) {
            uint8_t ignored[64];
            if (fds[i].fd >= 0 && fds[i].revents && read(fds[i].fd, ignored, sizeof ignored) <= 0) close_slot(i);
        }
    }
    fprintf(stderr, "stopping, damaged frames: %u\n", (unsigned)(parsers[UART].bad + parsers[SENSOR].bad));
    return 0;
}
