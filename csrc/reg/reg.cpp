#include <verilator-sim.h>

void get_regs() {
  cpu.pc = top->io_debug_pc_o;
  cpu.gpr[0] = top->io_debug_iregs_o_0;
  cpu.gpr[1] = top->io_debug_iregs_o_1;
  cpu.gpr[2] = top->io_debug_iregs_o_2;
  cpu.gpr[3] = top->io_debug_iregs_o_3;
  cpu.gpr[4] = top->io_debug_iregs_o_4;
  cpu.gpr[5] = top->io_debug_iregs_o_5;
  cpu.gpr[6] = top->io_debug_iregs_o_6;
  cpu.gpr[7] = top->io_debug_iregs_o_7;
  cpu.gpr[8] = top->io_debug_iregs_o_8;
  cpu.gpr[9] = top->io_debug_iregs_o_9;
  cpu.gpr[10] = top->io_debug_iregs_o_10;
  cpu.gpr[11] = top->io_debug_iregs_o_11;
  cpu.gpr[12] = top->io_debug_iregs_o_12;
  cpu.gpr[13] = top->io_debug_iregs_o_13;
  cpu.gpr[14] = top->io_debug_iregs_o_14;
  cpu.gpr[15] = top->io_debug_iregs_o_15;
  cpu.gpr[16] = top->io_debug_iregs_o_16;
  cpu.gpr[17] = top->io_debug_iregs_o_17;
  cpu.gpr[18] = top->io_debug_iregs_o_18;
  cpu.gpr[19] = top->io_debug_iregs_o_19;
  cpu.gpr[20] = top->io_debug_iregs_o_20;
  cpu.gpr[21] = top->io_debug_iregs_o_21;
  cpu.gpr[22] = top->io_debug_iregs_o_22;
  cpu.gpr[23] = top->io_debug_iregs_o_23;
  cpu.gpr[24] = top->io_debug_iregs_o_24;
  cpu.gpr[25] = top->io_debug_iregs_o_25;
  cpu.gpr[26] = top->io_debug_iregs_o_26;
  cpu.gpr[27] = top->io_debug_iregs_o_27;
  cpu.gpr[28] = top->io_debug_iregs_o_28;
  cpu.gpr[29] = top->io_debug_iregs_o_29;
  cpu.gpr[30] = top->io_debug_iregs_o_30;
  cpu.gpr[31] = top->io_debug_iregs_o_31;
}
