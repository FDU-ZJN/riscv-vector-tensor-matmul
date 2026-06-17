import "DPI-C" function int unsigned dram_read(input int unsigned addr);
import "DPI-C" function void dram_write(
  input int unsigned addr,
  input int unsigned data,
  input byte mask
);

module DRAM (
  input  wire        clock,
  input  wire [31:0] bank_addr_0,
  input  wire [31:0] bank_addr_1,
  input  wire [31:0] bank_addr_2,
  input  wire [31:0] bank_addr_3,
  input  wire [31:0] bank_addr_4,
  input  wire [31:0] bank_addr_5,
  input  wire [31:0] bank_addr_6,
  input  wire [31:0] bank_addr_7,
  input  wire [31:0] bank_wdata_0,
  input  wire [31:0] bank_wdata_1,
  input  wire [31:0] bank_wdata_2,
  input  wire [31:0] bank_wdata_3,
  input  wire [31:0] bank_wdata_4,
  input  wire [31:0] bank_wdata_5,
  input  wire [31:0] bank_wdata_6,
  input  wire [31:0] bank_wdata_7,
  input  wire [3:0]  bank_wmask_0,
  input  wire [3:0]  bank_wmask_1,
  input  wire [3:0]  bank_wmask_2,
  input  wire [3:0]  bank_wmask_3,
  input  wire [3:0]  bank_wmask_4,
  input  wire [3:0]  bank_wmask_5,
  input  wire [3:0]  bank_wmask_6,
  input  wire [3:0]  bank_wmask_7,
  input  wire        bank_en_0,
  input  wire        bank_en_1,
  input  wire        bank_en_2,
  input  wire        bank_en_3,
  input  wire        bank_en_4,
  input  wire        bank_en_5,
  input  wire        bank_en_6,
  input  wire        bank_en_7,
  input  wire        bank_wen_0,
  input  wire        bank_wen_1,
  input  wire        bank_wen_2,
  input  wire        bank_wen_3,
  input  wire        bank_wen_4,
  input  wire        bank_wen_5,
  input  wire        bank_wen_6,
  input  wire        bank_wen_7,
  output wire [31:0] bank_rdata_0,
  output wire [31:0] bank_rdata_1,
  output wire [31:0] bank_rdata_2,
  output wire [31:0] bank_rdata_3,
  output wire [31:0] bank_rdata_4,
  output wire [31:0] bank_rdata_5,
  output wire [31:0] bank_rdata_6,
  output wire [31:0] bank_rdata_7,
  output wire        bank_valid_0,
  output wire        bank_valid_1,
  output wire        bank_valid_2,
  output wire        bank_valid_3,
  output wire        bank_valid_4,
  output wire        bank_valid_5,
  output wire        bank_valid_6,
  output wire        bank_valid_7
);
  reg [31:0] addr_s0 [0:7];
  reg [31:0] wdata_s0 [0:7];
  reg [3:0]  wmask_s0 [0:7];
  reg        valid_s0 [0:7];
  reg        wen_s0 [0:7];

  always @(posedge clock) begin
    addr_s0[0] <= bank_addr_0; addr_s0[1] <= bank_addr_1; addr_s0[2] <= bank_addr_2; addr_s0[3] <= bank_addr_3;
    addr_s0[4] <= bank_addr_4; addr_s0[5] <= bank_addr_5; addr_s0[6] <= bank_addr_6; addr_s0[7] <= bank_addr_7;
    wdata_s0[0] <= bank_wdata_0; wdata_s0[1] <= bank_wdata_1; wdata_s0[2] <= bank_wdata_2; wdata_s0[3] <= bank_wdata_3;
    wdata_s0[4] <= bank_wdata_4; wdata_s0[5] <= bank_wdata_5; wdata_s0[6] <= bank_wdata_6; wdata_s0[7] <= bank_wdata_7;
    wmask_s0[0] <= bank_wmask_0; wmask_s0[1] <= bank_wmask_1; wmask_s0[2] <= bank_wmask_2; wmask_s0[3] <= bank_wmask_3;
    wmask_s0[4] <= bank_wmask_4; wmask_s0[5] <= bank_wmask_5; wmask_s0[6] <= bank_wmask_6; wmask_s0[7] <= bank_wmask_7;
    valid_s0[0] <= bank_en_0; valid_s0[1] <= bank_en_1; valid_s0[2] <= bank_en_2; valid_s0[3] <= bank_en_3;
    valid_s0[4] <= bank_en_4; valid_s0[5] <= bank_en_5; valid_s0[6] <= bank_en_6; valid_s0[7] <= bank_en_7;
    wen_s0[0] <= bank_wen_0; wen_s0[1] <= bank_wen_1; wen_s0[2] <= bank_wen_2; wen_s0[3] <= bank_wen_3;
    wen_s0[4] <= bank_wen_4; wen_s0[5] <= bank_wen_5; wen_s0[6] <= bank_wen_6; wen_s0[7] <= bank_wen_7;

    if (valid_s0[0] && wen_s0[0]) dram_write(addr_s0[0], wdata_s0[0], {4'b0, wmask_s0[0]});
    if (valid_s0[1] && wen_s0[1]) dram_write(addr_s0[1], wdata_s0[1], {4'b0, wmask_s0[1]});
    if (valid_s0[2] && wen_s0[2]) dram_write(addr_s0[2], wdata_s0[2], {4'b0, wmask_s0[2]});
    if (valid_s0[3] && wen_s0[3]) dram_write(addr_s0[3], wdata_s0[3], {4'b0, wmask_s0[3]});
    if (valid_s0[4] && wen_s0[4]) dram_write(addr_s0[4], wdata_s0[4], {4'b0, wmask_s0[4]});
    if (valid_s0[5] && wen_s0[5]) dram_write(addr_s0[5], wdata_s0[5], {4'b0, wmask_s0[5]});
    if (valid_s0[6] && wen_s0[6]) dram_write(addr_s0[6], wdata_s0[6], {4'b0, wmask_s0[6]});
    if (valid_s0[7] && wen_s0[7]) dram_write(addr_s0[7], wdata_s0[7], {4'b0, wmask_s0[7]});
  end

  assign bank_rdata_0 = valid_s0[0] ? dram_read(addr_s0[0]) : 32'h0;
  assign bank_rdata_1 = valid_s0[1] ? dram_read(addr_s0[1]) : 32'h0;
  assign bank_rdata_2 = valid_s0[2] ? dram_read(addr_s0[2]) : 32'h0;
  assign bank_rdata_3 = valid_s0[3] ? dram_read(addr_s0[3]) : 32'h0;
  assign bank_rdata_4 = valid_s0[4] ? dram_read(addr_s0[4]) : 32'h0;
  assign bank_rdata_5 = valid_s0[5] ? dram_read(addr_s0[5]) : 32'h0;
  assign bank_rdata_6 = valid_s0[6] ? dram_read(addr_s0[6]) : 32'h0;
  assign bank_rdata_7 = valid_s0[7] ? dram_read(addr_s0[7]) : 32'h0;

  assign bank_valid_0 = valid_s0[0];
  assign bank_valid_1 = valid_s0[1];
  assign bank_valid_2 = valid_s0[2];
  assign bank_valid_3 = valid_s0[3];
  assign bank_valid_4 = valid_s0[4];
  assign bank_valid_5 = valid_s0[5];
  assign bank_valid_6 = valid_s0[6];
  assign bank_valid_7 = valid_s0[7];
endmodule
