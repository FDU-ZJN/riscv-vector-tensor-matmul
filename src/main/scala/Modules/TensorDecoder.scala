package Modules

import chisel3._
import chisel3.util._
import Config.Config._
import Hardcode.Hardcode._

class TensorDecoder extends Module {
  val io = IO(new Bundle {
    val inst = Input(UInt(INST_BUS_WIDTH.W))
    val pc = Input(UInt(INST_ADDR_BUS_WIDTH.W))

    val decoded = Output(Bool())
    val scalarRs1Read = Output(Bool())
    val issueBits = Output(new id2tensorBits)
  })

  val isTensorInst = io.inst(6, 0) === "b0001011".U
  val isTload = isTensorInst && io.inst(14, 12) === 0.U
  val isTstore = isTensorInst && io.inst(14, 12) === 1.U
  val isTmma = isTensorInst && io.inst(14, 12) === 2.U

  io.decoded := isTload || isTstore || isTmma
  io.scalarRs1Read := isTload || isTstore
  io.issueBits.op := MuxCase(TENSOR_NONE, Seq(
    isTload -> TENSOR_LOAD,
    isTstore -> TENSOR_STORE,
    isTmma -> TENSOR_MMA
  ))
  io.issueBits.inst := io.inst
  io.issueBits.pc := io.pc
  io.issueBits.slot := io.inst(8, 7)
  io.issueBits.base := 0.U
}
