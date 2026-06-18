(* DONT_TOUCH = "yes", KEEP_HIERARCHY = "yes" *)
module IROM (
  input  wire        clock,
  input  wire [31:0] addr,
  input  wire        en,
  output wire [31:0] inst,
  output wire        valid,
  output wire [31:0] resp_addr
);
  localparam int ADDR_WIDTH = 32;
  localparam int DATA_WIDTH = 32;
  localparam int DEPTH_WORDS = 64;

  reg         valid_s0 = 1'b0;
  reg [31:0]  addr_s0 = 32'h0;
  wire [31:0] douta;

  always @(posedge clock) begin
    valid_s0 <= en;
    addr_s0 <= addr;
  end

  xpm_memory_sprom #(
    .ADDR_WIDTH_A       (6),
    .MEMORY_SIZE        (DEPTH_WORDS * DATA_WIDTH),
    .MEMORY_PRIMITIVE   ("block"),
    .MEMORY_INIT_FILE   ("irom.mem"),
    .MEMORY_INIT_PARAM  (""),
    .USE_MEM_INIT       (1),
    .READ_DATA_WIDTH_A  (DATA_WIDTH),
    .READ_LATENCY_A     (1),
    .ECC_MODE           ("no_ecc"),
    .AUTO_SLEEP_TIME    (0),
    .CASCADE_HEIGHT     (0),
    .SIM_ASSERT_CHK     (0),
    .WAKEUP_TIME        ("disable_sleep"),
    .READ_RESET_VALUE_A ("0")
  ) irom_xpm_inst (
    .sleep  (1'b0),
    .clka   (clock),
    .ena    (1'b1),
    .regcea (1'b1),
    .addra  (addr[7:2]),
    .douta  (douta)
  );

  assign inst = valid_s0 ? douta : 32'h00000000;
  assign valid = valid_s0;
  assign resp_addr = addr_s0;
endmodule
