package raytrace_utils.fudian

import chisel3._
import chisel3.util.{HasBlackBoxInline, _}

// 32-bit integer multiplier with 1-cycle latency in both modes.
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
    io.p := RegNext((io.a * io.b)(31, 0))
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
      |  always @(posedge CLK) begin
      |    P <= A * B;
      |  end
      |endmodule
      |""".stripMargin
  )
}
