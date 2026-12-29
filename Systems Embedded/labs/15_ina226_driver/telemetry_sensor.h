/* Shared by the driver and user space. */
#ifndef TELEMETRY_SENSOR_H
#define TELEMETRY_SENSOR_H
#include <linux/ioctl.h>
#include <linux/types.h>

#define TELEM_PACKET_SIZE 16
/* Averaging code 0..7 = 1, 4, 16, 64, 128, 256, 512, 1024 samples per result */
#define TELEM_IOC_SET_AVG _IOW('T', 1, __u32)
#endif
