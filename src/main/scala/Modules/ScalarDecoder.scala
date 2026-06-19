package Modules

import chisel3._
import chisel3.util._
import Config.Config._
import Hardcode.Hardcode._

class ScalarDecoder extends Module {
  val io = IO(new Bundle {
    val inst = Input(UInt(INST_BUS_WIDTH.W))
    val pc = Input(UInt(INST_ADDR_BUS_WIDTH.W))
    val predTaken = Input(Bool())

    val decodedIssue = Output(new id2exBits)
    val reg1Sel = Output(UInt(1.W))
    val reg2Sel = Output(UInt(1.W))
    val reg1Read = Output(Bool())
    val reg2Read = Output(Bool())
    val immSel = Output(UInt(3.W))
    val csrSel = Output(UInt(3.W))
    val scalarMemDecoded = Output(Bool())
  })

  val ctrlSignals = ListLookup(io.inst, default, map)

  io.decodedIssue.inst := io.inst
  io.decodedIssue.pc := io.pc
  io.decodedIssue.pred_taken := io.predTaken
  io.decodedIssue.wreg := ctrlSignals(6)
  io.decodedIssue.wd := io.inst(11, 7)
  io.decodedIssue.reg1 := 0.U
  io.decodedIssue.reg2 := 0.U
  io.decodedIssue.rs1_data := 0.U
  io.decodedIssue.rs2_data := 0.U
  io.decodedIssue.alusel := ctrlSignals(0)
  io.decodedIssue.aluop := ctrlSignals(1)
  io.decodedIssue.br_type := ctrlSignals(8)
  io.decodedIssue.csr_wr_data := 0.U
  io.decodedIssue.csr_wr_addr := 0.U
  io.decodedIssue.csr_wr_en := false.B
  io.decodedIssue.csr_ecall_en := false.B

  io.reg1Sel := ctrlSignals(2)
  io.reg2Sel := ctrlSignals(3)
  io.reg1Read := ctrlSignals(4)
  io.reg2Read := ctrlSignals(5)
  io.immSel := ctrlSignals(7)
  io.csrSel := ctrlSignals(9)
  io.scalarMemDecoded := ctrlSignals(0) === EXE_RES_LOAD ||
    ctrlSignals(1) === EXE_SB_OP ||
    ctrlSignals(1) === EXE_SH_OP ||
    ctrlSignals(1) === EXE_SW_OP
}
