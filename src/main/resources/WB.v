module WB(
input wire valid,
input wire mem_wreg,
input wire [4:0]mem_waddr,
input wire [31:0]mem_wdata,
input wire inst_valid,
input wire [31:0]pc,
input wire [31:0]inst,
output reg wb_wreg,
output reg [4:0]wb_waddr,
output reg [31:0] wb_wdata,
input  wire    mem_csr_wr_en,
input  wire [11:0]    mem_csr_wr_addr,
input  wire [31:0]   mem_csr_wr_data,
input  wire    mem_csr_ecall_en,
output reg  csr_wr_en ,
output reg  [11:0]  csr_wr_addr ,
output reg  [31:0]  csr_wr_data,
output reg    csr_ecall_en,
output reg [31:0]wb_pc,
output reg [31:0]wb_inst,
output reg wb_valid
);
always@(*)
begin
if(valid)
begin
    wb_wreg     =   mem_wreg;
    wb_waddr    =   mem_waddr;
    wb_wdata    =   mem_wdata;
    csr_ecall_en = mem_csr_ecall_en;
    csr_wr_addr = mem_csr_wr_addr;
    csr_wr_data = mem_csr_wr_data;
    csr_wr_en = mem_csr_wr_en;
    wb_pc = pc;
    wb_inst  = inst;
    wb_valid = inst_valid;
end
else
begin
    wb_wreg     =   1'b0;
    wb_waddr    =   5'b0;
    wb_wdata    =   32'b0;
    csr_ecall_en = 1'b0;
    csr_wr_addr = 12'b0;
    csr_wr_data = 32'b0;
    csr_wr_en   = 1'b0;
    wb_pc = 32'b0;
    wb_inst = 32'b0;
    wb_valid = 1'b0;
end
end
endmodule