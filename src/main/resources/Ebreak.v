import "DPI-C" function void dpic_ebreak(input int unsigned pc);

module Ebreak (
  input wire clock,
  input wire[31:0] inst,
  input wire [31:0] pc
);
always @(posedge clock) 
if (inst == 32'h00100073 )
    dpic_ebreak(pc);
  
endmodule
