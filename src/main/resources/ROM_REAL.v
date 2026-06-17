module ROM_REAL (
    input clock,
    input reset,
    input [31:0] rom_addr_i,  // Address input
    output [31:0] rom_data_o, // Data output
    output [31:0] rom_trace_o, // Trace output
    input rom_ce_i            // Chip enable
);

  // 1kB ROM (1024 bytes, 256 words of 32 bits each)
  reg [31:0] rom [0:255];


  reg [31:0] inst_tmp;       // Temporary register for ROM data
  reg [31:0] shift_reg [0:3]; // Shift register for tracing

  // Read operation
  always @(*) begin
    if (rom_ce_i && rom_addr_i >= 32'h80000000 && rom_addr_i < 32'h80000400) begin
      // Read data from ROM (1kB range: 0x80000000 to 0x800003FF)
      inst_tmp = rom[(rom_addr_i - 32'h80000000) >> 2]; // Convert byte address to word address
    end else begin
      inst_tmp = 32'b0; // Default output when not reading
    end
  end

  // Shift register for tracing
  always @(posedge clock) begin
    if (reset) begin
      shift_reg[0] <= 32'b0;
      shift_reg[1] <= 32'b0;
      shift_reg[2] <= 32'b0;
      shift_reg[3] <= 32'b0;
    end else begin
      shift_reg[0] <= inst_tmp;
      shift_reg[1] <= shift_reg[0];
      shift_reg[2] <= shift_reg[1];
      shift_reg[3] <= shift_reg[2];
    end
  end

  // Output assignments
  assign rom_trace_o = shift_reg[3]; // Trace output (delayed by 4 cycles)
  assign rom_data_o = inst_tmp;     // Data output (immediate)

endmodule