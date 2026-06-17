package Modules

import chisel3._
import chisel3.util._
import Config.Config._
import Hardcode.Hardcode._

class MEM extends Module {
  val io = IO(new Bundle {
    // Data from EX module
    val upstream = Flipped(Decoupled(new ex2memBits))

    // result
    val mem2id  = new mem2idBits

    // For exterior data RAM
    val mem2ram = new mem2ramBits

    val downstream = Decoupled(new mem2wbBits)

    val mem_valid = Output(Bool())
  })

  val reqSentReg = RegInit(false.B)

  
  // Default values for the registers
  val mem_wd = Wire(UInt(REG_ADDR_BUS_WIDTH.W))
  val mem_wreg = Wire(Bool())
  val mem_wdata = Wire(UInt(REG_BUS_WIDTH.W))
  val mem_addr = Wire(UInt(REG_BUS_WIDTH.W))
  val mem_sel = Wire(UInt(BYTE_SEL_BUS_WIDTH.W))
  val mem_data = Wire(UInt(REG_BUS_WIDTH.W))
  val mem_ce = Wire(Bool())
  val stageValid = io.upstream.valid

  // Default values to avoid uninitialized values
  mem_wd := 0.U
  mem_wreg := false.B
  mem_wdata := 0.U
  mem_addr := 0.U
  mem_sel := 0.U
  mem_data := 0.U
  mem_ce := false.B
  val isStore = io.upstream.bits.aluop === EXE_SB_OP || io.upstream.bits.aluop === EXE_SH_OP || io.upstream.bits.aluop === EXE_SW_OP
  val isLoad = io.upstream.bits.alusel === EXE_RES_LOAD
  val isMemOp = stageValid && (isLoad || isStore)

  // Combinational logic for memory operations
  mem_wd := io.upstream.bits.wd
  mem_wreg := io.upstream.bits.wreg
  mem_wdata := io.upstream.bits.wdata
  mem_addr := 0.U
  mem_sel := 0.U
  mem_data := 0.U
  mem_ce := false.B
io.mem2ram.mem_arsize := 2.U
io.mem2ram.mem_awsize := 2.U
  // Load and store operations based on ALU operation
  switch(io.upstream.bits.aluop) {
      is(EXE_LB_OP) {
        mem_addr := io.upstream.bits.mem_addr
        mem_ce := true.B
        val byte_data = MuxLookup(io.upstream.bits.mem_addr(1, 0), 0.U(8.W), Seq(
        0.U -> io.mem2ram.mem_data_i(7, 0),    
        1.U -> io.mem2ram.mem_data_i(15, 8),   
        2.U -> io.mem2ram.mem_data_i(23, 16),  
        3.U -> io.mem2ram.mem_data_i(31, 24)  
      ))
        io.mem2ram.mem_arsize := 0.U
        mem_wdata := Cat(Fill(24,  byte_data(7)), byte_data(7, 0))
      }
      is(EXE_LH_OP) {
        mem_addr := io.upstream.bits.mem_addr
        mem_ce := true.B
        val halfData = Mux(io.upstream.bits.mem_addr(1),
        io.mem2ram.mem_data_i(31, 16),
        io.mem2ram.mem_data_i(15, 0))
        io.mem2ram.mem_arsize := 1.U
        mem_wdata := Cat(Fill(16, halfData(15)), halfData(15, 0)) 
       }
  
      is(EXE_LW_OP) {
        mem_addr := io.upstream.bits.mem_addr
        mem_ce := true.B
        io.mem2ram.mem_arsize := 2.U
        mem_wdata := io.mem2ram.mem_data_i
      }
  
      is(EXE_LBU_OP) {
        mem_addr := io.upstream.bits.mem_addr
        mem_ce := true.B
        val byte_data = MuxLookup(io.upstream.bits.mem_addr(1, 0), 0.U(8.W), Seq(
          0.U -> io.mem2ram.mem_data_i(7, 0),    
          1.U -> io.mem2ram.mem_data_i(15, 8),   
          2.U -> io.mem2ram.mem_data_i(23, 16),  
          3.U -> io.mem2ram.mem_data_i(31, 24)  
        ))
        io.mem2ram.mem_arsize := 0.U
        mem_wdata := Cat(Fill(24, 0.U), byte_data(7, 0)) 
      }
      
      is(EXE_LHU_OP) {
        mem_addr := io.upstream.bits.mem_addr
        mem_ce := true.B
        val halfData = Mux(io.upstream.bits.mem_addr(1),
          io.mem2ram.mem_data_i(31, 16),
          io.mem2ram.mem_data_i(15, 0))
        io.mem2ram.mem_arsize := 1.U
        mem_wdata := Cat(Fill(16, 0.U), halfData(15, 0)) 
      }
      is(EXE_SB_OP) {
        mem_addr := io.upstream.bits.mem_addr
        mem_ce := true.B
      switch(io.upstream.bits.mem_addr(1,0)) {
        is(0.U) { mem_sel := "b0001".U }
        is(1.U) { mem_sel := "b0010".U } 
        is(2.U) { mem_sel := "b0100".U }
        is(3.U) { mem_sel := "b1000".U } 
      }
      io.mem2ram.mem_awsize := 0.U
      mem_data := io.upstream.bits.reg2 << (Cat(io.upstream.bits.mem_addr(1,0), 0.U(3.W))) 
      }
      is(EXE_SH_OP) {
        mem_addr := io.upstream.bits.mem_addr
        mem_ce := true.B
        switch(io.upstream.bits.mem_addr(1)) {
        is(false.B) { mem_sel := "b0011".U }
        is(true.B) { mem_sel := "b1100".U } 
      }
      io.mem2ram.mem_awsize := 1.U
      mem_data := io.upstream.bits.reg2 << (Cat(io.upstream.bits.mem_addr(1), 0.U(4.W)))
      }
      is(EXE_SW_OP) {
        mem_addr := io.upstream.bits.mem_addr
        mem_ce := true.B
        mem_data := io.upstream.bits.reg2
        mem_sel := "b1111".U
        io.mem2ram.mem_awsize := 2.U
      }
    }

  when(!stageValid || !isMemOp) {
    reqSentReg := false.B
  }.elsewhen(!reqSentReg && mem_ce && io.mem2ram.mem_req_ready) {
    reqSentReg := true.B
  }.elsewhen(reqSentReg && io.mem2ram.mem_data_valid) {
    reqSentReg := false.B
  }

  io.mem_valid:= !isMemOp || (reqSentReg && io.mem2ram.mem_data_valid)
  io.upstream.ready := io.downstream.ready && io.mem_valid

  // Output values to MEM module
  io.mem2id.by_wd:= mem_wd
  io.mem2id.by_wreg := mem_wreg && stageValid && io.mem_valid
  io.mem2id.by_wdata := mem_wdata
  io.mem2id.by_alusel:= Mux(stageValid, io.upstream.bits.alusel, 0.U)
  io.mem2id.by_stall := isMemOp && !io.mem_valid

  io.downstream.valid := stageValid && io.mem_valid
  io.downstream.bits.waddr:= mem_wd
  io.downstream.bits.we := mem_wreg
  io.downstream.bits.wdata := mem_wdata
  io.downstream.bits.pc    := io.upstream.bits.pc
  io.downstream.bits.inst  := io.upstream.bits.inst
  io.downstream.bits.csr_wr_en := Mux(stageValid, io.upstream.bits.csr_wr_en, 0.U)
  io.downstream.bits.csr_wr_addr := Mux(stageValid, io.upstream.bits.csr_wr_addr, 0.U)
  io.downstream.bits.csr_wr_data := Mux(stageValid, io.upstream.bits.csr_wr_data, 0.U)
  io.downstream.bits.csr_ecall_en := Mux(stageValid, io.upstream.bits.csr_ecall_en, 0.U)

  io.mem2ram.mem_addr_o := mem_addr
  io.mem2ram.mem_sel_o := mem_sel
  io.mem2ram.mem_data_o := mem_data
  io.mem2ram.mem_ce_o := mem_ce && !reqSentReg
  io.mem2ram.mem_isWrite := isStore
}
