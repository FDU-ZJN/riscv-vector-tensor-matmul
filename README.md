# RISC-V Vector/Tensor Matmul CPU

This repository contains a matrix-compute-oriented RISC-V CPU implemented in Chisel, with two execution styles:

- `Vector-Core`: an RVV-style vector processor for `8x8` matrix multiplication
- `tensor-core`: a tensor backend with custom `tload/tmma/tstore` instructions

The project includes:

- Chisel RTL sources
- Verilator simulation harness
- RVV and Tensor assembly test programs
- FPGA-target Verilog export flow

## Branches

- `Vector-Core`
  - RVV-style matrix compute subset
  - instructions: `vsetvli`, `vle32.v`, `vse32.v`, `vmacc.vx`
- `tensor-core`
  - tensor backend on top of the scalar pipeline
  - instructions: `tload`, `tmma`, `tstore`

## Repository Layout

- `src/main/scala/`
  - CPU pipeline, decoders, vector engine, tensor engine, memory wrappers
- `csrc/`
  - Verilator C++ simulation code and memory checker
- `tests/asm/`
  - assembly programs, including RVV and Tensor `8x8` matmul
- `tools/`
  - helper scripts for memory image generation and FPGA Verilog bundling
- `build/`
  - generated Verilog, simulation build products, memory init files

## Toolchain Requirements

- Java 17
- `sbt`
- `verilator`
- RISC-V GCC toolchain, expected as `riscv64-elf-*`

## Common Flow

Generate Verilog:

```bash
make verilog
```

Build Verilator simulator:

```bash
make sim
```

Assemble a test program:

```bash
make asm PROG=tests/asm/matmul8x8_rvv.S
```

Run simulation:

```bash
MAX_CYCLES=5000 build/sim/VCPU build/matmul8x8_rvv.bin
```

Generate waveform:

```bash
WAVE=1 MAX_CYCLES=5000 build/sim/VCPU build/matmul8x8_rvv.bin
```

Run Tensor version:

```bash
make asm PROG=tests/asm/matmul8x8_tensor.S
MAX_CYCLES=5000 build/sim/VCPU build/matmul8x8_tensor.bin
```

## FPGA Verilog Export

Generate FPGA-target RTL:

```bash
RVV_TARGET_MODE=fpga make verilog
```

Main outputs:

- `build/FPGA/RVVCPU_fpga.sv`
- `build/FPGA/CPU.v`
- `build/FPGA/IROMFpga.sv`
- `build/FPGA/DRAMFpga.sv`
- `build/FPGA/IMACFpga.v`

## Verification

Simulation stops at `ebreak`. After execution, the Verilator testbench reads back memory and checks matrix contents in `csrc/mem/mem.cpp`.

Printed summary includes:

- `RESULT`
- `mem_check`
- `halt_pc`
- `a0`
- `cycles`
- `insts`
- `IPC`

## Notes

- `docs/` is intentionally kept out of the repository index in the current workflow.
- Generated files under `build/`, LaTeX outputs, waveform logs, and simulator artifacts are ignored by `.gitignore`.
