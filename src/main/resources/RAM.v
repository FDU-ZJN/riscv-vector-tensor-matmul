module RAM (
  // Global signals
  input wire clock,      // AXI Clock

  // AXI4-Lite Write Address Channel
  input wire [31:0] AWADDR,
  input wire AWVALID,
  output reg AWREADY,

  // AXI4-Lite Write Data Channel
  input wire [31:0] WDATA,
  input wire [3:0] WSTRB,  // Byte-wise write enable (similar to ram_we_i)
  input wire WVALID,
  output reg WREADY,

  // AXI4-Lite Write Response Channel
  output reg [1:0] BRESP,  // 2'b00: OKAY, 2'b10: SLVERR
  output reg BVALID,
  input wire BREADY,

  // AXI4-Lite Read Address Channel
  input wire [31:0] ARADDR,
  input wire ARVALID,
  output reg ARREADY,

  // AXI4-Lite Read Data Channel
  output reg [31:0] RDATA,
  output reg [1:0] RRESP,  // 2'b00: OKAY, 2'b10: SLVERR
  output reg RVALID,
  input wire RREADY
);

  // Internal registers for AXI state machine
  reg [2:0] state;
  localparam IDLE = 3'b000;
  localparam READ_ADDR = 3'b001;
  localparam READ_DATA = 3'b010;
  localparam WRITE_ADDR = 3'b011;
  localparam WRITE_DATA = 3'b100;
  localparam WRITE_RESP = 3'b101;

  // Internal registers for read/write operations
  reg [31:0] read_data;
  reg [31:0] write_data;
  reg [31:0] write_addr;
  reg [3:0] write_strb;
  reg read_done;
  reg write_done;

  // Artificial delay counter (simulate memory latency)
  reg [3:0] delay_counter;

  // AXI State Machine
  always @(posedge clock) begin
      case (state)
        IDLE: begin
          if (ARVALID && ARADDR!=0) begin
            state <= READ_ADDR;
            ARREADY <= 1'b1;
          end else if (AWVALID && AWADDR!=0) begin
            state <= WRITE_ADDR;
            AWREADY <= 1'b1;
            write_addr <= AWADDR;
          end
        end

        READ_ADDR: begin
            ARREADY <= 1'b0;
            read_data <= paddr_read(ARADDR);  // Perform read
            state <= READ_DATA;
            delay_counter <= 4'd0; // Reset delay counter
          end 

        READ_DATA: begin
          if(delay_counter == 0) begin
            RDATA <= read_data;
            RRESP <= 2'b00;  // OKAY
            RVALID <= 1'b1;

            if (RVALID && RREADY) begin
              RVALID <= 1'b0;
              state <= IDLE;
            end
            else begin
              state <= READ_DATA;
            end
          end
          else begin
            delay_counter <= delay_counter - 1; // Decrement delay counter
            RVALID <= 1'b0;
          end
        end

        WRITE_ADDR: begin
            AWREADY <= 1'b0;
            WREADY <= 1'b1;
            if(WVALID && WREADY) begin
            write_data <= WDATA;
            WREADY <= 1'b0;
            write_strb <= WSTRB;
            state <= WRITE_DATA;
            end
          end 

        WRITE_DATA: begin
            if(!BVALID)
            paddr_write(AWADDR,WDATA, {4'b0,WSTRB});  // Perform write
            BVALID <= 1'b1;
            if (BREADY && BVALID) 
                state <= WRITE_RESP;
            else
                state <= WRITE_DATA;
          end 

        WRITE_RESP: 
        begin
            BRESP <= 2'b00;  // OKAY
              BVALID <= 1'b0;
              state <= IDLE;
        end
        default: begin
            state <= IDLE; // Default state
            ARREADY <= 1'b0;
            AWREADY <= 1'b0;
            WREADY <= 1'b0;
            RVALID <= 1'b0;
            BVALID <= 1'b0;
        end
      endcase
    end

endmodule
