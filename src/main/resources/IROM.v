import "DPI-C" function int unsigned irom_read(input int unsigned addr);

module IROM (
  input  wire        clock,
  input  wire [31:0] addr,
  input  wire        en,
  output wire [31:0] inst,
  output wire        valid,
  output wire [31:0] resp_addr
);
  reg [31:0] addr_s0;
  reg        valid_s0;

  assign inst = valid_s0 ? irom_read(addr_s0) : 32'h00000000;

  always @(posedge clock) begin
    addr_s0 <= addr;
    valid_s0 <= en;
  end

  assign valid = valid_s0;
  assign resp_addr = addr_s0;
endmodule
