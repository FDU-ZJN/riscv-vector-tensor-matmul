import "DPI-C" function void dpic_ebreak(
  input int unsigned pc
);

import "DPI-C" function int unsigned paddr_read(
  input  int unsigned addr
);

import "DPI-C" function void paddr_write(
  input int unsigned addr,
  input int unsigned data,
  input byte unsigned mask
);

import "DPI-C" function void dpic_halt(
    input int unsigned pc,
);

import "DPI-C" function void perf_exec(
input bit wb_valid,
input bit ifu_valid,
input bit id_valid,
input bit icache_hit,
input byte unsigned id_inst_type,
);
module DpicStub();

endmodule