(* DONT_TOUCH = "yes", KEEP_HIERARCHY = "yes" *)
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
  localparam int ADDR_LSB = 2;
  localparam int BANK_DEPTH = 32;
  localparam int BANK_ADDR_WIDTH = 5;

  reg [7:0] valid_s0 = 8'h00;
  wire [31:0] douta [0:7];

  wire [31:0] bank_addr [0:7];
  wire [31:0] bank_wdata [0:7];
  wire [3:0]  bank_wmask [0:7];
  wire [7:0]  bank_en;
  wire [7:0]  bank_wen;

  assign bank_addr[0] = bank_addr_0; assign bank_addr[1] = bank_addr_1;
  assign bank_addr[2] = bank_addr_2; assign bank_addr[3] = bank_addr_3;
  assign bank_addr[4] = bank_addr_4; assign bank_addr[5] = bank_addr_5;
  assign bank_addr[6] = bank_addr_6; assign bank_addr[7] = bank_addr_7;
  assign bank_wdata[0] = bank_wdata_0; assign bank_wdata[1] = bank_wdata_1;
  assign bank_wdata[2] = bank_wdata_2; assign bank_wdata[3] = bank_wdata_3;
  assign bank_wdata[4] = bank_wdata_4; assign bank_wdata[5] = bank_wdata_5;
  assign bank_wdata[6] = bank_wdata_6; assign bank_wdata[7] = bank_wdata_7;
  assign bank_wmask[0] = bank_wmask_0; assign bank_wmask[1] = bank_wmask_1;
  assign bank_wmask[2] = bank_wmask_2; assign bank_wmask[3] = bank_wmask_3;
  assign bank_wmask[4] = bank_wmask_4; assign bank_wmask[5] = bank_wmask_5;
  assign bank_wmask[6] = bank_wmask_6; assign bank_wmask[7] = bank_wmask_7;
  assign bank_en = {bank_en_7, bank_en_6, bank_en_5, bank_en_4, bank_en_3, bank_en_2, bank_en_1, bank_en_0};
  assign bank_wen = {bank_wen_7, bank_wen_6, bank_wen_5, bank_wen_4, bank_wen_3, bank_wen_2, bank_wen_1, bank_wen_0};

  always @(posedge clock) begin
    valid_s0 <= bank_en;
  end

  genvar i;
  generate
    for (i = 0; i < 8; i = i + 1) begin : gen_dram_bank
      localparam string INIT_FILE = (i == 0) ? "dram_bank0.mem" :
                                    (i == 1) ? "dram_bank1.mem" :
                                    (i == 2) ? "dram_bank2.mem" :
                                    (i == 3) ? "dram_bank3.mem" :
                                    (i == 4) ? "dram_bank4.mem" :
                                    (i == 5) ? "dram_bank5.mem" :
                                    (i == 6) ? "dram_bank6.mem" : "dram_bank7.mem";
      xpm_memory_spram #(
        .ADDR_WIDTH_A        (BANK_ADDR_WIDTH),
        .AUTO_SLEEP_TIME     (0),
        .BYTE_WRITE_WIDTH_A  (8),
        .CASCADE_HEIGHT      (0),
        .ECC_MODE            ("no_ecc"),
        .MEMORY_INIT_FILE    (INIT_FILE),
        .MEMORY_INIT_PARAM   (""),
        .MEMORY_OPTIMIZATION ("true"),
        .MEMORY_PRIMITIVE    ("block"),
        .MEMORY_SIZE         (BANK_DEPTH * 32),
        .MESSAGE_CONTROL     (0),
        .READ_DATA_WIDTH_A   (32),
        .READ_LATENCY_A      (1),
        .READ_RESET_VALUE_A  ("0"),
        .USE_MEM_INIT        (1),
        .WAKEUP_TIME         ("disable_sleep"),
        .WRITE_DATA_WIDTH_A  (32),
        .WRITE_MODE_A        ("read_first")
      ) dram_bank_xpm_inst (
        .clka   (clock),
        .rsta   (1'b0),
        .sleep  (1'b0),
        .ena    (1'b1),
        .regcea (1'b1),
        .wea    (bank_en[i] && bank_wen[i] ? bank_wmask[i] : 4'b0000),
        .addra  (bank_addr[i][ADDR_LSB + BANK_ADDR_WIDTH - 1:ADDR_LSB]),
        .dina   (bank_wdata[i]),
        .douta  (douta[i]),
        .injectsbiterra (1'b0),
        .injectdbiterra (1'b0),
        .sbiterra (),
        .dbiterra ()
      );
    end
  endgenerate

  assign bank_rdata_0 = douta[0];
  assign bank_rdata_1 = douta[1];
  assign bank_rdata_2 = douta[2];
  assign bank_rdata_3 = douta[3];
  assign bank_rdata_4 = douta[4];
  assign bank_rdata_5 = douta[5];
  assign bank_rdata_6 = douta[6];
  assign bank_rdata_7 = douta[7];
  assign bank_valid_0 = valid_s0[0];
  assign bank_valid_1 = valid_s0[1];
  assign bank_valid_2 = valid_s0[2];
  assign bank_valid_3 = valid_s0[3];
  assign bank_valid_4 = valid_s0[4];
  assign bank_valid_5 = valid_s0[5];
  assign bank_valid_6 = valid_s0[6];
  assign bank_valid_7 = valid_s0[7];
endmodule
