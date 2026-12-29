CC       := clang
CXX      := clang++
SAN      := -fsanitize=address,undefined
CFLAGS   := -std=c17 -Wall -Wextra -Werror -g $(SAN)
CXXFLAGS := -std=c++20 -Wall -Wextra -Werror -fno-exceptions -fno-rtti -g $(SAN)

LABS := lab01 lab02 lab03 lab04 lab05 lab06

.PHONY: all test verify-solutions clean $(LABS)

all: test

lab01:
	@$(CC) $(CFLAGS) lab01_pointers_endian.c -o build_lab01 && ./build_lab01

lab02:
	@$(CC) $(CFLAGS) lab02_bitops_mmio.c -o build_lab02 && ./build_lab02

lab03:
	@$(CC) $(CFLAGS) lab03_cobs_crc.c -o build_lab03 && ./build_lab03

lab04:
	@$(CC) $(CFLAGS) lab04_hal_mock_sensor.c -o build_lab04 && ./build_lab04

lab05:
	@$(CXX) $(CXXFLAGS) lab05_spsc_ring_pool.cpp -o build_lab05 && ./build_lab05

lab06:
	@$(CXX) $(CXXFLAGS) lab06_hybrid_router.cpp -o build_lab06 && ./build_lab06

test:
	@for t in $(LABS); do $(MAKE) --no-print-directory $$t || true; done

verify-solutions:
	@$(CC)  $(CFLAGS)   -DUSE_REFERENCE_SOLUTION lab01_pointers_endian.c -o sol01 && ./sol01
	@$(CC)  $(CFLAGS)   -DUSE_REFERENCE_SOLUTION lab02_bitops_mmio.c     -o sol02 && ./sol02
	@$(CC)  $(CFLAGS)   -DUSE_REFERENCE_SOLUTION lab03_cobs_crc.c        -o sol03 && ./sol03
	@$(CC)  $(CFLAGS)   -DUSE_REFERENCE_SOLUTION lab04_hal_mock_sensor.c -o sol04 && ./sol04
	@$(CXX) $(CXXFLAGS) -DUSE_REFERENCE_SOLUTION lab05_spsc_ring_pool.cpp -o sol05 && ./sol05
	@$(CXX) $(CXXFLAGS) -DUSE_REFERENCE_SOLUTION lab06_hybrid_router.cpp  -o sol06 && ./sol06
	@rm -rf sol0* sol0*.dSYM

clean:
	rm -rf build_lab0* build_lab0*.dSYM sol0* sol0*.dSYM
