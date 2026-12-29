# Build on the Pi (or cross-compile by setting KDIR, ARCH=arm64 and CROSS_COMPILE).
obj-m := telemetry_sensor.o
KDIR  ?= /lib/modules/$(shell uname -r)/build

all:
	$(MAKE) -C $(KDIR) M=$(CURDIR) modules
	dtc -@ -I dts -O dtb -o telemetry-ina226.dtbo telemetry-ina226-overlay.dts
clean:
	$(MAKE) -C $(KDIR) M=$(CURDIR) clean
	rm -f telemetry-ina226.dtbo
