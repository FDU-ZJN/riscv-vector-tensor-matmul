package Modules

import chisel3._
import chisel3.util._
import Config.Config._
import Hardcode.Hardcode._

class EX extends Module {
  val io = IO(new Bundle {
    // Inputs
    val upstream = Flipped(Decoupled(new id2exBits))
    val ex2id = new ex2idBits
    val ex2pc = new ex2pcBits
    val downstream = Decoupled(new ex2memBits)
  })

  io.upstream.ready := io.downstream.ready
  val stageValid = io.upstream.valid

  val logicout = Wire(UInt(REG_BUS_WIDTH.W))
  logicout := MuxCase(0.U, Seq(
    (io.upstream.bits.aluop === EXE_OR_OP)   -> (io.upstream.bits.reg1 | io.upstream.bits.reg2),
    (io.upstream.bits.aluop === EXE_AND_OP)  -> (io.upstream.bits.reg1 & io.upstream.bits.reg2),
    (io.upstream.bits.aluop === EXE_XOR_OP)  -> (io.upstream.bits.reg1 ^ io.upstream.bits.reg2),
  ))
  val shiftres = Wire(UInt(REG_BUS_WIDTH.W))
  shiftres := MuxCase(0.U, Seq(
    (io.upstream.bits.aluop === EXE_SLL_OP) -> (io.upstream.bits.reg1 << io.upstream.bits.reg2(4, 0)),
    (io.upstream.bits.aluop === EXE_SRL_OP) -> (io.upstream.bits.reg1 >> io.upstream.bits.reg2(4, 0)),
    (io.upstream.bits.aluop === EXE_SRA_OP) -> (io.upstream.bits.reg1.asSInt >> io.upstream.bits.reg2(4, 0)).asUInt
  ))

  // 算术操作结果 (ADD, SUB, SLT, SLTU, SAVE)
  val arithmeticres = Wire(UInt(REG_BUS_WIDTH.W))
  arithmeticres := MuxCase(0.U, Seq(
    (io.upstream.bits.aluop === EXE_ADD_OP) -> (io.upstream.bits.reg1 + io.upstream.bits.reg2),
    (io.upstream.bits.aluop === EXE_SUB_OP) -> (io.upstream.bits.reg1 - io.upstream.bits.reg2),
    (io.upstream.bits.aluop === EXE_SLT_OP) -> (io.upstream.bits.reg1.asSInt < io.upstream.bits.reg2.asSInt).asUInt,
    (io.upstream.bits.aluop === EXE_SLTU_OP) -> (io.upstream.bits.reg1 < io.upstream.bits.reg2).asUInt,
    (io.upstream.bits.aluop === EXE_SAVE_OP) -> io.upstream.bits.reg2
  ))

  // --- 2. Branch Condition Check ---
  val br = Module(new BrCond)
  br.io.rs1_data := io.upstream.bits.rs1_data
  br.io.rs2_data := io.upstream.bits.rs2_data
  br.io.br_type := io.upstream.bits.br_type
  val actualTaken = br.io.br_taken
  val actualTarget = arithmeticres
  val redirectTarget = Mux(actualTaken, actualTarget, io.upstream.bits.pc + 4.U)
  io.ex2pc.br_taken := stageValid && (actualTaken =/= io.upstream.bits.pred_taken)
  io.ex2pc.br_addr := redirectTarget

  val mem_addr = MuxCase(0.U,Seq(
    (io.upstream.bits.inst(6,0) === EXE_IL_INST) ->
      (Cat(Fill(21,io.upstream.bits.inst(31)),io.upstream.bits.inst(30,20)) + io.upstream.bits.reg1),
    (io.upstream.bits.inst(6,0) === EXE_S_INST)  ->
      (Cat(Fill(21,io.upstream.bits.inst(31)),io.upstream.bits.inst(30,25),io.upstream.bits.inst(11,7)) + io.upstream.bits.reg1)
  ))
  io.downstream.bits.mem_addr := mem_addr

  val linkaddr = io.upstream.bits.pc + 4.U

  val wdataUncontrolled = MuxLookup(io.upstream.bits.alusel, 0.U,Seq(
    EXE_RES_LOGIC        -> logicout,
    EXE_RES_SHIFT        -> shiftres,
    EXE_RES_ARITHMETIC   -> arithmeticres,
    EXE_RES_BRANCH       -> arithmeticres, // Branch target address (if used as link register)
    EXE_RES_JUMP         -> linkaddr       // JAL/JALR link address
  ))
  io.downstream.valid := stageValid
  io.downstream.bits.wdata := Mux(stageValid, wdataUncontrolled, 0.U)

  // Ex to Mem outputs
  io.downstream.bits.pc        := Mux(actualTaken, actualTarget, io.upstream.bits.pc + 4.U)
  io.downstream.bits.inst      := io.upstream.bits.inst
  io.downstream.bits.aluop     := Mux(stageValid, io.upstream.bits.aluop, 0.U)
  io.downstream.bits.reg2      := Mux(stageValid, io.upstream.bits.reg2, 0.U)
  io.downstream.bits.wd        := Mux(stageValid, io.upstream.bits.wd, 0.U)
  io.downstream.bits.wreg      := Mux(stageValid, io.upstream.bits.wreg, 0.U)
  io.downstream.bits.alusel    := Mux(stageValid, io.upstream.bits.alusel, 0.U)
  // CSR related outputs
  io.downstream.bits.csr_ecall_en := Mux(stageValid, io.upstream.bits.csr_ecall_en, 0.U)
  io.downstream.bits.csr_wr_en    := Mux(stageValid, io.upstream.bits.csr_wr_en, 0.U)
  io.downstream.bits.csr_wr_addr  := Mux(stageValid, io.upstream.bits.csr_wr_addr, 0.U)
  io.downstream.bits.csr_wr_data  := Mux(stageValid, io.upstream.bits.csr_wr_data, 0.U)


  io.ex2id.by_wdata   := io.downstream.bits.wdata
  io.ex2id.by_alusel  := Mux(stageValid, io.upstream.bits.alusel, 0.U)
  io.ex2id.by_wreg    := Mux(stageValid, io.upstream.bits.wreg, 0.U)
  io.ex2id.by_wd      := Mux(stageValid, io.upstream.bits.wd, 0.U)
}
