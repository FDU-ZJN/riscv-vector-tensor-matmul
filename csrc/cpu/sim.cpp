#include <verilator-sim.h>
#include "verilated_vcd_c.h"

VCPU *top = nullptr;
CPUState cpu = {};
static VerilatedContext *contextp = nullptr;
static VerilatedVcdC *tfp = nullptr;

static uint64_t cycles = 0;
static uint64_t insts = 0;
static bool halted = false;
static word_t halt_pc = 0;

extern "C" void dpic_ebreak(uint32_t pc) {
  halted = true;
  halt_pc = pc;
}

static void tick() {
  top->clock = 0;
  top->eval();
  if (tfp != nullptr) {
    contextp->timeInc(1);
    tfp->dump(contextp->time());
  }
  top->clock = 1;
  top->eval();
  if (tfp != nullptr) {
    contextp->timeInc(1);
    tfp->dump(contextp->time());
  }
  get_regs();

  cycles++;
  if (top->io_wreg_o) {
    insts++;
  }
}

void sim_init() {
  contextp = new VerilatedContext;
  contextp->traceEverOn(true);
  top = new VCPU{contextp};

  if (getenv("WAVE") != nullptr) {
    tfp = new VerilatedVcdC;
    top->trace(tfp, 99);
    tfp->open("wave.vcd");
  }

  top->clock = 0;
  top->reset = 1;
  top->eval();
  tick();

  top->reset = 0;
  top->eval();
}

SimResult execute(uint64_t max_cycles) {
  while (!halted && cycles < max_cycles) {
    tick();
  }

  return SimResult{
    .passed = halted && cpu.gpr[10] == 0,
    .halt_pc = halt_pc,
    .a0 = cpu.gpr[10],
    .cycles = cycles,
    .insts = insts,
  };
}

void sim_exit() {
  if (tfp != nullptr) {
    tfp->close();
    delete tfp;
    tfp = nullptr;
  }
  delete top;
  top = nullptr;
  delete contextp;
  contextp = nullptr;
}
