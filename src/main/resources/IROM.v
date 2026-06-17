import "DPI-C" function int unsigned irom_read(input int unsigned addr);

module IROM (
  input  wire [31:0] addr,
  output wire [31:0] inst
);
  assign inst = irom_read(addr);
endmodule
