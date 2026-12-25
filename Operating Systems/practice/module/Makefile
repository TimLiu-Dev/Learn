# In the VM: cp -r practice/module /tmp/ && make -C /tmp/module
obj-m += aegis_echo.o aegis_oops.o
KDIR ?= /lib/modules/$(shell uname -r)/build

all:
	$(MAKE) -C $(KDIR) M=$(CURDIR) modules

clean:
	$(MAKE) -C $(KDIR) M=$(CURDIR) clean
