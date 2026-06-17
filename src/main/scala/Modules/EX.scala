package Modules

import chisel3._
import chisel3.util._
import Config.Config._
import Hardcode.Hardcode._

class EX extends Module {
  val io = IO(new Bundle {
    // Inputs
    val id2ex = Flipped(new id2exBits)
    val ex2id = new ex2idBits
    val ex2pc = new ex2pcBits
    val ex2mem= new ex2memBits
  })

  val logicout = Wire(UInt(REG_BUS_WIDTH.W))
  logicout := MuxCase(0.U, Seq(
    (io.id2ex.aluop === EXE_OR_OP)   -> (io.id2ex.reg1 | io.id2ex.reg2),
    (io.id2ex.aluop === EXE_AND_OP)  -> (io.id2ex.reg1 & io.id2ex.reg2),
    (io.id2ex.aluop === EXE_XOR_OP)  -> (io.id2ex.reg1 ^ io.id2ex.reg2),
  ))
  val shiftres = Wire(UInt(REG_BUS_WIDTH.W))
  shiftres := MuxCase(0.U, Seq(
    (io.id2ex.aluop === EXE_SLL_OP) -> (io.id2ex.reg1 << io.id2ex.reg2(4, 0)),
    (io.id2ex.aluop === EXE_SRL_OP) -> (io.id2ex.reg1 >> io.id2ex.reg2(4, 0)),
    (io.id2ex.aluop === EXE_SRA_OP) -> (io.id2ex.reg1.asSInt >> io.id2ex.reg2(4, 0)).asUInt
  ))

  // 算术操作结果 (ADD, SUB, SLT, SLTU, SAVE)
  val arithmeticres = Wire(UInt(REG_BUS_WIDTH.W))
  arithmeticres := MuxCase(0.U, Seq(
    (io.id2ex.aluop === EXE_ADD_OP) -> (io.id2ex.reg1 + io.id2ex.reg2),
    (io.id2ex.aluop === EXE_SUB_OP) -> (io.id2ex.reg1 - io.id2ex.reg2),
    (io.id2ex.aluop === EXE_SLT_OP) -> (io.id2ex.reg1.asSInt < io.id2ex.reg2.asSInt).asUInt,
    (io.id2ex.aluop === EXE_SLTU_OP) -> (io.id2ex.reg1 < io.id2ex.reg2).asUInt,
    (io.id2ex.aluop === EXE_SAVE_OP) -> io.id2ex.reg2
  ))

  // --- 2. Branch Condition Check ---
  val br = Module(new BrCond)
  br.io.rs1_data := io.id2ex.rs1_data
  br.io.rs2_data := io.id2ex.rs2_data
  br.io.br_type := io.id2ex.br_type
  io.ex2pc.br_taken := Mux(io.id2ex.valid, br.io.br_taken, 0.U)
  io.ex2pc.br_addr := arithmeticres

  val mem_addr = MuxCase(0.U,Seq(
    (io.id2ex.inst(6,0) === EXE_IL_INST) ->
      (Cat(Fill(21,io.id2ex.inst(31)),io.id2ex.inst(30,20)) + io.id2ex.reg1),
    (io.id2ex.inst(6,0) === EXE_S_INST)  ->
      (Cat(Fill(21,io.id2ex.inst(31)),io.id2ex.inst(30,25),io.id2ex.inst(11,7)) + io.id2ex.reg1)
  ))
  io.ex2mem.mem_addr := mem_addr

  val linkaddr = io.id2ex.pc + 4.U

  val wdata_uncontrolled = MuxLookup(io.id2ex.alusel, 0.U,Seq(
    EXE_RES_LOGIC        -> logicout,
    EXE_RES_SHIFT        -> shiftres,
    EXE_RES_ARITHMETIC   -> arithmeticres,
    EXE_RES_BRANCH       -> arithmeticres, // Branch target address (if used as link register)
    EXE_RES_JUMP         -> linkaddr       // JAL/JALR link address
  ))
  io.ex2mem.wdata := Mux(io.id2ex.valid, wdata_uncontrolled, 0.U)
  io.ex2mem.valid     := io.id2ex.valid

  // Ex to Mem outputs
  io.ex2mem.pc        := Mux(io.ex2pc.br_taken, io.ex2pc.br_addr, io.id2ex.pc + 4.U)
  io.ex2mem.inst      := io.id2ex.inst
  io.ex2mem.aluop     := Mux(io.id2ex.valid, io.id2ex.aluop, 0.U)
  io.ex2mem.reg2      := Mux(io.id2ex.valid, io.id2ex.reg2, 0.U)
  io.ex2mem.wd        := Mux(io.id2ex.valid, io.id2ex.wd, 0.U)
  io.ex2mem.wreg      := Mux(io.id2ex.valid, io.id2ex.wreg, 0.U)
  io.ex2mem.alusel    := Mux(io.id2ex.valid, io.id2ex.alusel, 0.U)
  // CSR related outputs
  io.ex2mem.csr_ecall_en := Mux(io.id2ex.valid, io.id2ex.csr_ecall_en, 0.U)
  io.ex2mem.csr_wr_en    := Mux(io.id2ex.valid, io.id2ex.csr_wr_en, 0.U)
  io.ex2mem.csr_wr_addr  := Mux(io.id2ex.valid, io.id2ex.csr_wr_addr, 0.U)
  io.ex2mem.csr_wr_data  := Mux(io.id2ex.valid, io.id2ex.csr_wr_data, 0.U)


  io.ex2id.by_wdata   := io.ex2mem.wdata
  io.ex2id.by_alusel  := Mux(io.id2ex.valid, io.id2ex.alusel, 0.U)
  io.ex2id.by_wreg    := Mux(io.id2ex.valid, io.id2ex.wreg, 0.U)
  io.ex2id.by_wd      := Mux(io.id2ex.valid, io.id2ex.wd, 0.U)
}