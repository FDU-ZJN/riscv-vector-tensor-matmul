package CPU

import chisel3._
import chisel3.util._
import Config.Config._
import Modules._
import Hardcode.Hardcode._

class CPU extends Module {
  val io = IO(new Bundle {
    val debug_pc_o = Output(UInt(INST_ADDR_BUS_WIDTH.W))
    val debug_inst_o = Output(UInt(INST_BUS_WIDTH.W))
    val debug_iregs_o = Output(Vec(REG_NUM, UInt(REG_BUS_WIDTH.W)))
    val wreg_o = Output(Bool())
  })

  val pcReg = Module(new PC_REG(0x80000000L))
  val irom = Module(new IROM)
  val id = Module(new ID)
  val regfile = Module(new RegFile)
  val ex = Module(new EX)
  val mem = Module(new MEM)
  val dram = Module(new DRAM)
  val vecRegfile = Module(new VectorRegFile)
  val vecEngine = Module(new VectorEngine)
  val csr = Module(new CSR)
  val wb = Module(new WB)
  val ebreak = Module(new Ebreak)

  val if_pc = RegInit(0.U(INST_ADDR_BUS_WIDTH.W))
  val if_inst = RegInit(0.U(INST_BUS_WIDTH.W))

  val id2exReg = RegInit(0.U.asTypeOf(new id2exBits))
  val ex2memReg = RegInit(0.U.asTypeOf(new ex2memBits))
  val mem2wbReg = RegInit(0.U.asTypeOf(new mem2wbBits))
  val memValidReg = RegNext(mem.io.mem_valid, true.B)
  val vecPendingReg = RegInit(false.B)
  val vecCmdReg = RegInit(0.U.asTypeOf(new id2vecBits))
  val vecIssuedReg = RegInit(false.B)
  val vecBusyReg = RegNext(vecEngine.io.busy, false.B)
  val vecResume = vecBusyReg && !vecEngine.io.busy

  val pipelineBusy = id2exReg.valid || ex2memReg.valid || mem2wbReg.valid || wb.io.wb_valid
  val vecReq = id.io.id2vec.valid && !ex.io.ex2pc.br_taken
  val vecCapture = vecReq && !vecPendingReg && !vecEngine.io.busy
  val vecReadyReq = vecPendingReg
  val vecWait = vecReadyReq && pipelineBusy && !vecEngine.io.busy
  val vecLaunch = vecReadyReq && !vecEngine.io.busy && !pipelineBusy
  val vecFrontHold = vecCapture || vecPendingReg || vecWait || vecIssuedReg || vecResume || vecEngine.io.busy || vecLaunch

  when(vecLaunch) {
    vecPendingReg := false.B
    vecIssuedReg := true.B
  }.elsewhen(vecCapture) {
    vecPendingReg := true.B
    vecCmdReg := id.io.id2vec
  }.elsewhen(ex.io.ex2pc.br_taken) {
    vecPendingReg := false.B
  }
  when(vecEngine.io.busy) {
    vecIssuedReg := false.B
  }

  pcReg.io.ex2pc <> ex.io.ex2pc
  pcReg.io.SlaveValid := true.B
  pcReg.io.mem_valid := ((mem.io.mem_valid && !id.io.stallreq && !vecEngine.io.busy) && !vecReq && !vecWait && !vecPendingReg && !vecIssuedReg && !vecResume)

  irom.io.addr := pcReg.io.pc
  when(vecFrontHold) {
    if_pc := 0.U
    if_inst := 0.U
  }.otherwise {
    if_pc := Mux(ex.io.ex2pc.br_taken, 0.U, pcReg.io.pc)
    if_inst := Mux(ex.io.ex2pc.br_taken, 0.U, irom.io.inst)
  }

  id.io.rom2id.pc := if_pc
  id.io.rom2id.inst := if_inst
  id.io.br_taken := ex.io.ex2pc.br_taken

  regfile.io.id2reg <> id.io.id2reg
  regfile.io.vec2reg <> vecEngine.io.scalarWrite
  vecRegfile.io.read1 <> vecEngine.io.vrfRead1
  vecRegfile.io.read2 <> vecEngine.io.vrfRead2
  vecRegfile.io.write <> vecEngine.io.vrfWrite

  vecEngine.io.start := vecLaunch
  vecEngine.io.cmd := Mux(vecPendingReg, vecCmdReg, id.io.id2vec)

  when(mem.io.mem_valid && !vecEngine.io.busy) {
    id2exReg := Mux(vecWait || vecPendingReg, 0.U.asTypeOf(new id2exBits), id.io.id2ex)
  }
  ex.io.id2ex <> id2exReg
  ex.io.ex2id <> id.io.ex2id

  when(mem.io.mem_valid && !vecEngine.io.busy) {
    ex2memReg := ex.io.ex2mem
  }
  mem.io.ex2mem <> ex2memReg
  mem.io.mem2id <> id.io.mem2id

  dram.io.clock := clock
  dram.io.addr := mem.io.mem2ram.mem_addr_o
  dram.io.wdata := mem.io.mem2ram.mem_data_o
  dram.io.wmask := mem.io.mem2ram.mem_sel_o
  dram.io.en := mem.io.mem2ram.mem_ce_o
  dram.io.wen := mem.io.mem2ram.mem_isWrite
  mem.io.mem2ram.mem_data_i := dram.io.rdata
  mem.io.mem2ram.mem_data_valid := dram.io.valid
  vecEngine.io.memRdata := dram.io.rdata
  vecEngine.io.memValid := dram.io.valid
  dram.io.vec_addr := vecEngine.io.memVecAddr
  dram.io.vec_wdata <> vecEngine.io.memVecWdata
  dram.io.vec_wmask <> vecEngine.io.memVecWmask
  dram.io.vec_en := vecEngine.io.memVecEn
  dram.io.vec_wen := vecEngine.io.memVecWen
  vecEngine.io.memVecRdata <> dram.io.vec_rdata
  vecEngine.io.memVecValid := dram.io.vec_valid

  when(mem.io.mem_valid && !vecEngine.io.busy) {
    mem2wbReg := mem.io.mem2wb
  }

  wb.io.valid := memValidReg
  wb.io.mem_waddr := mem2wbReg.waddr
  wb.io.mem_wdata := mem2wbReg.wdata
  wb.io.mem_wreg := mem2wbReg.we
  wb.io.inst_valid := mem2wbReg.valid
  wb.io.mem_csr_wr_en := mem2wbReg.csr_wr_en
  wb.io.mem_csr_wr_addr := mem2wbReg.csr_wr_addr
  wb.io.mem_csr_wr_data := mem2wbReg.csr_wr_data
  wb.io.mem_csr_ecall_en := mem2wbReg.csr_ecall_en
  wb.io.pc := mem2wbReg.pc
  wb.io.inst := mem2wbReg.inst

  regfile.io.wb2reg.waddr := wb.io.wb_waddr
  regfile.io.wb2reg.wdata := wb.io.wb_wdata
  regfile.io.wb2reg.we := wb.io.wb_wreg

  csr.io.id2csr <> id.io.id2csr
  csr.io.wb2csr.ecall_en := wb.io.csr_ecall_en
  csr.io.wb2csr.wr_en := wb.io.csr_wr_en
  csr.io.wb2csr.wr_addr := wb.io.csr_wr_addr
  csr.io.wb2csr.wr_data := wb.io.csr_wr_data
  csr.io.wb2csr.pc := wb.io.wb_pc

  ebreak.io.clock := clock
  ebreak.io.inst := wb.io.wb_inst
  ebreak.io.pc := wb.io.wb_pc

  io.debug_pc_o := wb.io.wb_pc
  io.debug_inst_o := wb.io.wb_inst
  io.debug_iregs_o := regfile.io.debug_regs
  io.wreg_o := (wb.io.wb_valid && wb.io.wb_wreg) || vecEngine.io.scalarWrite.we
}

object main extends App {
  emitVerilog(new CPU(), Array("--target-dir", "build/CPU"))
}
