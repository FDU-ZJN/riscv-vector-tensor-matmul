#pragma once

#include <common.h>
#include "verilated.h"
#include "VCPU.h"

#define NR_GPRS 32

struct CPUState {
  word_t gpr[NR_GPRS];
  word_t pc;
};

struct SimResult {
  bool passed;
  word_t halt_pc;
  word_t a0;
  uint64_t cycles;
  uint64_t insts;
};

extern VCPU *top;
extern CPUState cpu;

void sim_init();
SimResult execute(uint64_t max_cycles);
void sim_exit();
void get_regs();
