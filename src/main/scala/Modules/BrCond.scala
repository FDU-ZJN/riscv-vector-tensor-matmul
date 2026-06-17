package Modules
import chisel3._
import chisel3.util._
import Config.Config._
import Utils._
import Hardcode.Hardcode._
class BrCond extends Module{
val io = IO(new Bundle{
    val rs1_data = Input(UInt(DATA_BUS_WIDTH.W))
    val rs2_data = Input(UInt(DATA_BUS_WIDTH.W))
    val br_type = Input(UInt(3.W))
    val br_taken = Output(Bool())
}
)
  val eq = io.rs1_data === io.rs2_data
  val neq = !eq
  val lt = io.rs1_data.asSInt < io.rs2_data.asSInt
  val ge = !lt
  val ltu = io.rs1_data < io.rs2_data
  val geu = !ltu
  io.br_taken :=
      ((io.br_type === BR_EQ) && eq) ||
      ((io.br_type === BR_NE) && neq) ||
      ((io.br_type === BR_LT) && lt) ||
      ((io.br_type === BR_GE) && ge) ||
      ((io.br_type === BR_LTU) && ltu) ||
      ((io.br_type === BR_GEU) && geu)||
      ((io.br_type === BR_E) && true.B)
}