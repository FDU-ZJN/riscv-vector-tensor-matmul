package raytrace_utils.fudian

import chisel3._
import chisel3.util.{HasBlackBoxInline, _}

// 1-cycle signed int8 multiplier with 32-bit widened output.
// useIp = false: synthesizable RTL pipeline
// useIp = true : blackbox boundary for FPGA IP integration
class IMUL(useIp: Boolean = false) extends Module {
  val io = IO(new Bundle {
    val a = Input(UInt(32.W))
    val b = Input(UInt(32.W))
    val p = Output(UInt(32.W))
  })

  if (useIp) {
    val bb = Module(new Imul)
    bb.io.CLK := clock
    bb.io.A := io.a
    bb.io.B := io.b
    io.p := bb.io.P
  } else {
    val a8 = io.a(7, 0).asSInt
    val b8 = io.b(7, 0).asSInt
    val mul16 = (a8 * b8).asSInt
    io.p := RegNext(mul16.asUInt.pad(32))
  }
}

class Imul extends BlackBox with HasBlackBoxInline {
  val io = IO(new Bundle {
    val CLK = Input(Clock())
    val A = Input(UInt(32.W))
    val B = Input(UInt(32.W))
    val P = Output(UInt(32.W))
  })

  setInline(
    "Imul.v",
    """module Imul (
      |  input  wire        CLK,
      |  input  wire [31:0] A,
      |  input  wire [31:0] B,
      |  output reg  [31:0] P
      |);
      |  wire signed [7:0] a8 = A[7:0];
      |  wire signed [7:0] b8 = B[7:0];
      |  wire signed [15:0] mul16 = a8 * b8;
      |  always @(posedge CLK) begin
      |    P <= {{16{mul16[15]}}, mul16};
      |  end
      |endmodule
      |""".stripMargin
  )
}
