import "DPI-C" function int unsigned dram_read(input int unsigned addr);
import "DPI-C" function void dram_write(
  input int unsigned addr,
  input int unsigned data,
  input byte mask
);

module DRAM (
  input  wire        clock,
  input  wire [31:0] addr,
  input  wire [31:0] wdata,
  input  wire [3:0]  wmask,
  input  wire        en,
  input  wire        wen,
  output wire [31:0] rdata,
  output wire        valid,
  input  wire [31:0] vec_addr,
  input  wire [31:0] vec_wdata_0,
  input  wire [31:0] vec_wdata_1,
  input  wire [31:0] vec_wdata_2,
  input  wire [31:0] vec_wdata_3,
  input  wire [31:0] vec_wdata_4,
  input  wire [31:0] vec_wdata_5,
  input  wire [31:0] vec_wdata_6,
  input  wire [31:0] vec_wdata_7,
  input  wire [3:0]  vec_wmask_0,
  input  wire [3:0]  vec_wmask_1,
  input  wire [3:0]  vec_wmask_2,
  input  wire [3:0]  vec_wmask_3,
  input  wire [3:0]  vec_wmask_4,
  input  wire [3:0]  vec_wmask_5,
  input  wire [3:0]  vec_wmask_6,
  input  wire [3:0]  vec_wmask_7,
  input  wire        vec_en,
  input  wire        vec_wen,
  output wire [31:0] vec_rdata_0,
  output wire [31:0] vec_rdata_1,
  output wire [31:0] vec_rdata_2,
  output wire [31:0] vec_rdata_3,
  output wire [31:0] vec_rdata_4,
  output wire [31:0] vec_rdata_5,
  output wire [31:0] vec_rdata_6,
  output wire [31:0] vec_rdata_7,
  output wire        vec_valid
);
  assign rdata = en ? dram_read(addr) : 32'h0;
  assign valid = en ? 1'b1 : 1'b0;
  assign vec_rdata_0 = vec_en ? dram_read(vec_addr + 32'd0)  : 32'h0;
  assign vec_rdata_1 = vec_en ? dram_read(vec_addr + 32'd4)  : 32'h0;
  assign vec_rdata_2 = vec_en ? dram_read(vec_addr + 32'd8)  : 32'h0;
  assign vec_rdata_3 = vec_en ? dram_read(vec_addr + 32'd12) : 32'h0;
  assign vec_rdata_4 = vec_en ? dram_read(vec_addr + 32'd16) : 32'h0;
  assign vec_rdata_5 = vec_en ? dram_read(vec_addr + 32'd20) : 32'h0;
  assign vec_rdata_6 = vec_en ? dram_read(vec_addr + 32'd24) : 32'h0;
  assign vec_rdata_7 = vec_en ? dram_read(vec_addr + 32'd28) : 32'h0;
  assign vec_valid = vec_en ? 1'b1 : 1'b0;

  always @(posedge clock) begin
    if (en && wen) begin
      dram_write(addr, wdata, {4'b0, wmask});
    end
    if (vec_en && vec_wen) begin
      dram_write(vec_addr + 32'd0,  vec_wdata_0, {4'b0, vec_wmask_0});
      dram_write(vec_addr + 32'd4,  vec_wdata_1, {4'b0, vec_wmask_1});
      dram_write(vec_addr + 32'd8,  vec_wdata_2, {4'b0, vec_wmask_2});
      dram_write(vec_addr + 32'd12, vec_wdata_3, {4'b0, vec_wmask_3});
      dram_write(vec_addr + 32'd16, vec_wdata_4, {4'b0, vec_wmask_4});
      dram_write(vec_addr + 32'd20, vec_wdata_5, {4'b0, vec_wmask_5});
      dram_write(vec_addr + 32'd24, vec_wdata_6, {4'b0, vec_wmask_6});
      dram_write(vec_addr + 32'd28, vec_wdata_7, {4'b0, vec_wmask_7});
    end
  end
endmodule
