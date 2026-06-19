package Modules

import chisel3._
import chisel3.util._
import Hardcode.Hardcode._

class VectorDecoder extends Module {
  val io = IO(new Bundle {
    val inst = Input(UInt(32.W))
    val pc = Input(UInt(32.W))
    val decoded = Output(Bool())
    val scalarRs1Read = Output(Bool())
    val issueBits = Output(new id2vecBits)
  })

  val isVsetvli = io.inst(6, 0) === "b1010111".U && io.inst(14, 12) === 7.U
  val isVle32 = io.inst(6, 0) === "b0000111".U && io.inst(14, 12) === 6.U && io.inst(31, 25) === "b0000001".U
  val isVse32 = io.inst(6, 0) === "b0100111".U && io.inst(14, 12) === 6.U && io.inst(31, 25) === "b0000001".U
  val isVmaccVx = io.inst(6, 0) === "b1010111".U && io.inst(14, 12) === 6.U && io.inst(31, 26) === "b101101".U

  io.decoded := isVsetvli || isVle32 || isVse32 || isVmaccVx
  io.scalarRs1Read := io.decoded
  io.issueBits.op := MuxCase(VEC_NONE, Seq(
    isVsetvli -> VEC_SETVL,
    isVle32 -> VEC_LOAD32,
    isVse32 -> VEC_STORE32,
    isVmaccVx -> VEC_MACCVX
  ))
  io.issueBits.inst := io.inst
  io.issueBits.pc := io.pc
  io.issueBits.rd := io.inst(11, 7)
  io.issueBits.vd := io.inst(11, 7)
  io.issueBits.vs1 := io.inst(19, 15)
  io.issueBits.vs2 := io.inst(24, 20)
  io.issueBits.rs1_data := 0.U
}
