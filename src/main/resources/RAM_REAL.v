module RAM_REAL (
  input wire clock,
  input wire [3:0]  ram_we_i,  // Store select
  input wire [31:0] ram_addr_i,  // Address
  input wire ram_ce_i,  // Chip enable
  input wire [31:0] ram_data_i,  // Data to write
  output reg [31:0] ram_data_o  // Data read
);

  // 1kB RAM (1024 bytes, 256 words of 32 bits each)
  reg [31:0] ram [0:255];

  // Write operation
  always_ff @(posedge clock) begin
    if (ram_ce_i && ram_we_i != 4'b0) begin
      // Write data to RAM based on the write enable mask
      if (ram_we_i[0]) ram[(ram_addr_i-32'h80000000)>>2][7:0]   <= ram_data_i[7:0];
      if (ram_we_i[1]) ram[(ram_addr_i-32'h80000000)>>2][15:8]  <= ram_data_i[15:8];
      if (ram_we_i[2]) ram[(ram_addr_i-32'h80000000)>>2][23:16] <= ram_data_i[23:16];
      if (ram_we_i[3]) ram[(ram_addr_i-32'h80000000)>>2][31:24] <= ram_data_i[31:24];
    end
  end

  // Read operation
  always_comb begin
    if (ram_ce_i && ram_we_i == 4'b0) begin
      // Read data from RAM
      ram_data_o = ram[(ram_addr_i-32'h80000000)>>2];
    end else begin
      ram_data_o = 32'b0;  // Default output when not reading
    end
  end

endmodule