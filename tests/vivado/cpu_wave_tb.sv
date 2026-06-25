`timescale 1ns/1ps

module cpu_wave_tb;
  localparam int CLK_PERIOD_NS = 10;
  localparam int RESET_CYCLES = 5;
  localparam int MAX_CYCLES = 5000;

  reg clock = 1'b0;
  reg reset = 1'b1;

  wire [31:0] debug_pc;
  wire [31:0] debug_inst;
  wire [31:0] debug_iregs [0:31];
  wire        wreg;

  integer cycles = 0;
  integer insts = 0;

  always #(CLK_PERIOD_NS / 2) clock = ~clock;

  CPU dut (
    .clock(clock),
    .reset(reset),
    .io_debug_pc_o(debug_pc),
    .io_debug_inst_o(debug_inst),
    .io_debug_iregs_o_0(debug_iregs[0]),
    .io_debug_iregs_o_1(debug_iregs[1]),
    .io_debug_iregs_o_2(debug_iregs[2]),
    .io_debug_iregs_o_3(debug_iregs[3]),
    .io_debug_iregs_o_4(debug_iregs[4]),
    .io_debug_iregs_o_5(debug_iregs[5]),
    .io_debug_iregs_o_6(debug_iregs[6]),
    .io_debug_iregs_o_7(debug_iregs[7]),
    .io_debug_iregs_o_8(debug_iregs[8]),
    .io_debug_iregs_o_9(debug_iregs[9]),
    .io_debug_iregs_o_10(debug_iregs[10]),
    .io_debug_iregs_o_11(debug_iregs[11]),
    .io_debug_iregs_o_12(debug_iregs[12]),
    .io_debug_iregs_o_13(debug_iregs[13]),
    .io_debug_iregs_o_14(debug_iregs[14]),
    .io_debug_iregs_o_15(debug_iregs[15]),
    .io_debug_iregs_o_16(debug_iregs[16]),
    .io_debug_iregs_o_17(debug_iregs[17]),
    .io_debug_iregs_o_18(debug_iregs[18]),
    .io_debug_iregs_o_19(debug_iregs[19]),
    .io_debug_iregs_o_20(debug_iregs[20]),
    .io_debug_iregs_o_21(debug_iregs[21]),
    .io_debug_iregs_o_22(debug_iregs[22]),
    .io_debug_iregs_o_23(debug_iregs[23]),
    .io_debug_iregs_o_24(debug_iregs[24]),
    .io_debug_iregs_o_25(debug_iregs[25]),
    .io_debug_iregs_o_26(debug_iregs[26]),
    .io_debug_iregs_o_27(debug_iregs[27]),
    .io_debug_iregs_o_28(debug_iregs[28]),
    .io_debug_iregs_o_29(debug_iregs[29]),
    .io_debug_iregs_o_30(debug_iregs[30]),
    .io_debug_iregs_o_31(debug_iregs[31]),
    .io_wreg_o(wreg)
  );

  initial begin
    repeat (RESET_CYCLES) @(posedge clock);
    reset = 1'b0;
  end

  always @(posedge clock) begin
    if (!reset) begin
      cycles <= cycles + 1;
      if (wreg) begin
        insts <= insts + 1;
      end

      if (debug_inst == 32'h0010_0073) begin
        $display("VIVADO_TB: ebreak pc=0x%08x a0=0x%08x", debug_pc, debug_iregs[10]);
        $display("VIVADO_TB: cycles=%0d insts=%0d IPC=%f",
                 cycles, insts, cycles == 0 ? 0.0 : real'(insts) / real'(cycles));
        $finish;
      end

      if (cycles >= MAX_CYCLES) begin
        $display("VIVADO_TB: TIMEOUT cycles=%0d pc=0x%08x inst=0x%08x",
                 cycles, debug_pc, debug_inst);
        $finish;
      end
    end
  end
endmodule
