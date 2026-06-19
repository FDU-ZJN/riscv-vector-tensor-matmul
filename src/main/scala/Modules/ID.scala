package Modules

import chisel3._
import chisel3.util._
import Hardcode.Hardcode._
import Config.Config._

class ID extends Module {
  val io = IO(new Bundle {

    // Instruction and PC inputs
    val rom2id = new rom2idBits

    val id2reg = new id2regBits

    // Data to EX module
    val scalarIssue = Decoupled(new id2exBits)
    val vectorIssue = Decoupled(new id2vecBits)
    val tensorIssue = Decoupled(new id2tensorBits)

    val ex2id  = Flipped(new ex2idBits)

    // Result from MEM module
    val mem2id = Flipped(new mem2idBits)

    val id2csr = Flipped(new Id2CsrBundle())

    val stallreq = Output(Bool())
    val br_taken = Input(Bool())
    val scalarHazard = Input(Bool())
    val vectorHazard = Input(Bool())
    val tensorHazard = Input(Bool())
    val vectorDecoded = Output(Bool())
    val tensorDecoded = Output(Bool())
    val scalarMemDecoded = Output(Bool())
    val predTaken = Input(Bool())

  })

  val scalarDecoder = Module(new ScalarDecoder)
  scalarDecoder.io.inst := io.rom2id.inst
  scalarDecoder.io.pc := io.rom2id.pc
  scalarDecoder.io.predTaken := io.predTaken

  val vectorDecoderOpt = if (ENABLE_VECTOR) Some(Module(new VectorDecoder)) else None
  val tensorDecoder = Module(new TensorDecoder)
  tensorDecoder.io.inst := io.rom2id.inst
  tensorDecoder.io.pc := io.rom2id.pc

  val vectorDecoded = WireDefault(false.B)
  val vectorScalarRs1Read = WireDefault(false.B)
  val vectorIssueBits = WireDefault(0.U.asTypeOf(new id2vecBits))
  vectorDecoderOpt.foreach { decoder =>
    decoder.io.inst := io.rom2id.inst
    decoder.io.pc := io.rom2id.pc
    vectorDecoded := decoder.io.decoded
    vectorScalarRs1Read := decoder.io.scalarRs1Read
    vectorIssueBits := decoder.io.issueBits
  }
  val isVectorInst = vectorDecoded
  val isTensorOp = tensorDecoder.io.decoded
  io.vectorDecoded := vectorDecoded
  io.tensorDecoded := isTensorOp
  val pre_inst_is_load = (io.ex2id.by_alusel === EXE_RES_LOAD)
  val mem_inst_waiting_load = (io.mem2id.by_alusel === EXE_RES_LOAD) && io.mem2id.by_stall
  io.scalarMemDecoded := scalarDecoder.io.scalarMemDecoded
  io.scalarIssue.bits := scalarDecoder.io.decodedIssue
  val reg1_sel = scalarDecoder.io.reg1Sel
  val reg2_sel = scalarDecoder.io.reg2Sel
  io.id2reg.reg1_read := Mux(isVectorInst || isTensorOp,
    vectorScalarRs1Read || tensorDecoder.io.scalarRs1Read,
    scalarDecoder.io.reg1Read)
  io.id2reg.reg2_read := Mux(isVectorInst || isTensorOp, false.B, scalarDecoder.io.reg2Read)
  val imm_sel = scalarDecoder.io.immSel
  val Csr_sel = scalarDecoder.io.csrSel

  io.id2reg.reg1_addr := io.rom2id.inst(19,15)
  io.id2reg.reg2_addr := io.rom2id.inst(24,20)

  io.scalarIssue.bits.wd     := io.rom2id.inst(11,7)
  io.scalarIssue.valid  := !isVectorInst && !isTensorOp && !io.br_taken && io.rom2id.pc =/= 0.U && !io.stallreq

  io.vectorIssue.valid := isVectorInst && !io.br_taken && io.rom2id.pc =/= 0.U && !io.stallreq
  io.tensorIssue.valid := isTensorOp && !io.br_taken && io.rom2id.pc =/= 0.U && !io.stallreq
  io.tensorIssue.bits := tensorDecoder.io.issueBits

  val reg1_data = Wire(UInt(32.W))
  val reg2_data = Wire(UInt(32.W))
  reg1_data := 0.U
  reg2_data := 0.U
  io.scalarIssue.bits.rs1_data := reg1_data
  io.scalarIssue.bits.rs2_data := reg2_data

  val Iimm = Cat(Fill(20,io.rom2id.inst(31)),io.rom2id.inst(31, 20))
  val Simm = Cat(Fill(20,io.rom2id.inst(31)),io.rom2id.inst(31, 25), io.rom2id.inst(11, 7))
  val Bimm = Cat(Fill(20,io.rom2id.inst(31)), io.rom2id.inst(7), io.rom2id.inst(30, 25), io.rom2id.inst(11, 8), 0.U(1.W))
  val Uimm = Cat(io.rom2id.inst(31, 12), 0.U(12.W))
  val Jimm = Cat(Fill(12,io.rom2id.inst(31)), io.rom2id.inst(19, 12), io.rom2id.inst(20), io.rom2id.inst(30,21), 0.U(1.W))
  val Zimm = Cat(Fill(27,io.rom2id.inst(19)),io.rom2id.inst(19,15))
  val Csr  = io.rom2id.inst(31,20)

  val imm  = MuxLookup(imm_sel, 0.U ,
    Seq(IMM_I -> Iimm, IMM_S -> Simm, IMM_B -> Bimm, IMM_U -> Uimm, IMM_J -> Jimm,IMM_Z ->Zimm)
  )

  val stallreq_for_reg1_loadrelate = Wire(Bool())
  val stallreq_for_reg2_loadrelate = Wire(Bool())
  stallreq_for_reg1_loadrelate := false.B
  stallreq_for_reg2_loadrelate := false.B


  when(io.id2reg.reg1_read && io.id2reg.reg1_addr === io.ex2id.by_wd && io.ex2id.by_wreg && io.id2reg.reg1_addr =/= 0.U) {
    reg1_data := io.ex2id.by_wdata
  }.elsewhen(io.id2reg.reg1_read && io.id2reg.reg1_addr === io.mem2id.by_wd && io.mem2id.by_wreg && io.id2reg.reg1_addr =/= 0.U) {
    reg1_data := io.mem2id.by_wdata
  }.elsewhen(io.id2reg.reg1_read) {
    reg1_data := io.id2reg.reg1_data
  }.otherwise {
    reg1_data := 0.U
  }
  when(io.id2reg.reg1_read && io.id2reg.reg1_addr === io.ex2id.by_wd && pre_inst_is_load &&io.id2reg.reg1_addr=/=0.U) {
    stallreq_for_reg1_loadrelate := true.B
  }.elsewhen(io.id2reg.reg1_read && io.id2reg.reg1_addr === io.mem2id.by_wd && mem_inst_waiting_load && io.id2reg.reg1_addr =/= 0.U) {
    stallreq_for_reg1_loadrelate := true.B
  }.otherwise{
  io.scalarIssue.bits.reg1 := Mux(reg1_sel === REG1_PC, io.rom2id.pc, reg1_data)
  }

  when(Csr_sel =/= 0.U){
    reg2_data := io.id2csr.rd_data
  }.elsewhen(io.id2reg.reg2_read && io.ex2id.by_wd === io.id2reg.reg2_addr && io.ex2id.by_wreg && io.id2reg.reg2_addr =/= 0.U) {
    reg2_data := io.ex2id.by_wdata
  }.elsewhen(io.id2reg.reg2_read && io.mem2id.by_wd === io.id2reg.reg2_addr && io.mem2id.by_wreg && io.id2reg.reg2_addr =/= 0.U) {
    reg2_data := io.mem2id.by_wdata
  }.elsewhen(io.id2reg.reg2_read){
    reg2_data := io.id2reg.reg2_data;
  }.otherwise {
    reg2_data := 0.U
  }
  when(io.id2reg.reg2_read && io.id2reg.reg2_addr === io.ex2id.by_wd && pre_inst_is_load && io.id2reg.reg2_addr=/=0.U) {
    stallreq_for_reg2_loadrelate := true.B
  }.elsewhen(io.id2reg.reg2_read && io.id2reg.reg2_addr === io.mem2id.by_wd && mem_inst_waiting_load && io.id2reg.reg2_addr =/= 0.U) {
    stallreq_for_reg2_loadrelate := true.B
  }.otherwise{
  io.scalarIssue.bits.reg2 := Mux(reg2_sel === REG2_IMM, imm, reg2_data)
  }

  io.stallreq := stallreq_for_reg2_loadrelate | stallreq_for_reg1_loadrelate |
    io.scalarHazard | (if (ENABLE_VECTOR) isVectorInst && io.vectorHazard else false.B) | (isTensorOp && io.tensorHazard)
//Csr
  io.id2csr.rd_addr := MuxLookup(Csr_sel,Csr,Seq(CSR_ECALL->MTVEC,CSR_MRET->MEPC))
//delay dangerous TD0
  val wr_data = MuxLookup(Csr_sel,0.U,
  Seq(CSR_RW->io.scalarIssue.bits.reg1,CSR_RS->(io.scalarIssue.bits.reg1| io.id2csr.rd_data),CSR_ECALL->io.rom2id.pc))
  val wr_addr = MuxLookup(Csr_sel,Csr,Seq(CSR_ECALL->MEPC))
  val wr_en   = Csr_sel =/= 0.U
  val ecall_en= Csr_sel === CSR_ECALL


  io.scalarIssue.bits.csr_wr_data := wr_data
  io.scalarIssue.bits.csr_wr_addr := wr_addr
  io.scalarIssue.bits.csr_wr_en   := wr_en
  io.scalarIssue.bits.csr_ecall_en:= ecall_en
  vectorIssueBits.rs1_data := reg1_data
  io.vectorIssue.bits := vectorIssueBits
  io.tensorIssue.bits.base := reg1_data + Iimm

}
