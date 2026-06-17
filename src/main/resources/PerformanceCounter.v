module PerformanceCounter(
input wire clk,
input wire ifu_valid,
input wire wb_valid,
input wire id_valid,
input wire icache_hit,
input wire [2:0] id_inst_type
);
always@(posedge clk)begin
    perf_exec(wb_valid,ifu_valid,id_valid,icache_hit,{5'b0,id_inst_type});
end
endmodule