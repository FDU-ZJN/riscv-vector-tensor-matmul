module ROM (
    input clock,
    
    // AXI接口信号定义
    input  [31:0] araddr,    // 请求地址
    output reg    arready = 1'b1,   // ROM准备好接收地址
    input         arvalid,   // 地址有效
    
    input         rready,    // 设备准备好接收数据
    output reg [31:0] rdata, // 读取数据
    output reg [1:0]  rresp, // 响应状态
    output reg        rvalid // 数据有效
);

    // 内部信号
    reg [31:0] addr_reg;
    reg read_req;

    // 地址通道逻辑
    always @(posedge clock ) begin
        if (arvalid && arready && araddr>=32'h80000000) begin
            addr_reg <= araddr;
            arready <= 1'b0;  // 接收地址后，拒绝新的地址
            read_req <= 1'b1; // 发起读取请求标志
        end else if (rready && rvalid) begin //  只有当数据被成功读取后才接受新地址
            arready <= 1'b1;  // 数据传输完成后，可以接收新地址
            read_req <= 1'b0;
        end
    end
    
    // 数据读取逻辑  --  关键修改部分
    always @(posedge clock ) begin
        if (read_req && !rvalid) begin
            if (addr_reg >= 32'h80000000) begin
                rdata <= paddr_read(addr_reg); // 直接赋值给rdata
            end else begin
                rdata <= 32'h0;
            end
            rvalid <= 1'b1; // rdata赋值的同时，rvalid置位
            rresp <= 2'b00;  // OKAY响应
        end else if (rready && rvalid) begin
            rvalid <= 1'b0;  // 数据被读取后，清除有效标志
        end
    end
    
    // 以下部分保持不变
    // 数据追踪寄存器
    reg [31:0] shift_reg [0:3];
    always @(posedge clock) begin
        shift_reg[0] <= rdata; // 使用rdata更新shift_reg
        shift_reg[1] <= shift_reg[0];
        shift_reg[2] <= shift_reg[1];
        shift_reg[3] <= shift_reg[2];
    end
    
    // 用于调试的输出信号
    wire [31:0] rom_trace_o = shift_reg[3];
    
endmodule
