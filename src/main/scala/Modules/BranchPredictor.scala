package Modules

import chisel3._
import chisel3.util._
import Config.Config._

class BranchPredictor extends Module {
  val io = IO(new Bundle {
    val pc = Input(UInt(INST_ADDR_BUS_WIDTH.W))
    val inst = Input(UInt(INST_BUS_WIDTH.W))
    val valid = Input(Bool())
    val predTaken = Output(Bool())
    val predTarget = Output(UInt(INST_ADDR_BUS_WIDTH.W))
  })

  val opcode = io.inst(6, 0)
  val isBranch = opcode === "b1100011".U
  val isJal = opcode === "b1101111".U

  val bImm = Cat(Fill(19, io.inst(31)), io.inst(31), io.inst(7), io.inst(30, 25), io.inst(11, 8), 0.U(1.W))
  val jImm = Cat(Fill(11, io.inst(31)), io.inst(31), io.inst(19, 12), io.inst(20), io.inst(30, 21), 0.U(1.W))
  val branchTarget = io.pc + bImm
  val jalTarget = io.pc + jImm

  io.predTaken := io.valid && (isJal || (isBranch && branchTarget < io.pc))
  io.predTarget := Mux(isJal, jalTarget, branchTarget)
}
