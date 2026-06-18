SBT ?= sbt
VERILATOR ?= verilator
CROSS_COMPILE ?= riscv64-elf-
GCC ?= $(CROSS_COMPILE)gcc
OBJCOPY ?= $(CROSS_COMPILE)objcopy
OBJDUMP ?= $(CROSS_COMPILE)objdump

PROG ?= tests/asm/smoke.S
LINKER ?= tests/asm/link.ld
BUILD_DIR ?= build
CPU_V_DIR := $(BUILD_DIR)/CPU
SIM_DIR := $(BUILD_DIR)/sim
EMU := $(SIM_DIR)/VCPU
ELF := $(BUILD_DIR)/$(notdir $(basename $(PROG))).elf
BIN := $(BUILD_DIR)/$(notdir $(basename $(PROG))).bin
MEM_DIR := $(BUILD_DIR)/mem
GEN_MEM := tools/gen_mem_image.sh
GEN_FPGA_BUNDLE := tools/bundle_fpga_sv.sh
SBT_CACHE_OPTS := -Dsbt.boot.directory=$(CURDIR)/.sbt-boot -Dsbt.ivy.home=$(CURDIR)/.ivy2 -Dcoursier.cache=$(CURDIR)/.coursier
RISCV_ARCH ?= rv32i
RISCV_ABI ?= ilp32
PROG_ARCH ?= $(RISCV_ARCH)
PROG_ABI ?= $(RISCV_ABI)
RUN_ARGS ?=

CXX_SRCS := \
	csrc/main.cpp \
	csrc/cpu/sim.cpp \
	csrc/mem/mem.cpp \
	csrc/monitor/monitor.cpp \
	csrc/reg/reg.cpp

.PHONY: verilog sim asm run clean meminit fpga-bundle

verilog:
	SBT_OPTS='$(SBT_CACHE_OPTS)' $(SBT) run
	if [ "$${RVV_TARGET_MODE:-sim}" = "fpga" ]; then \
		bash $(GEN_FPGA_BUNDLE) $(BUILD_DIR)/FPGA $(BUILD_DIR)/FPGA/RVVCPU_fpga.sv; \
	fi

fpga-bundle:
	bash $(GEN_FPGA_BUNDLE) $(BUILD_DIR)/FPGA $(BUILD_DIR)/FPGA/RVVCPU_fpga.sv

$(ELF): $(PROG) $(LINKER)
	mkdir -p $(BUILD_DIR)
	$(GCC) -march=$(PROG_ARCH) -mabi=$(PROG_ABI) -nostdlib -ffreestanding -Wl,-T,$(LINKER) -o $@ $(PROG)

$(BIN): $(ELF)
	$(OBJCOPY) -O binary $< $@
	bash $(GEN_MEM) $@ $(MEM_DIR)

asm: $(BIN)

meminit: $(BIN)

sim:
	mkdir -p $(SIM_DIR)
	$(VERILATOR) --cc $(CPU_V_DIR)/CPU.v --top-module CPU \
		-f $(CPU_V_DIR)/firrtl_black_box_resource_files.f \
		--trace --exe $(CXX_SRCS) \
		-CFLAGS "-I$(CURDIR)/csrc/include" \
		--Mdir $(SIM_DIR)
	$(MAKE) -C $(SIM_DIR) -f VCPU.mk VCPU

run: sim asm
	$(EMU) $(BIN) $(RUN_ARGS)

disasm: $(ELF)
	$(OBJDUMP) -d $<

clean:
	rm -rf $(BUILD_DIR) .sbt-boot .ivy2 .coursier
