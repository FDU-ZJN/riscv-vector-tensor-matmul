package Modules

import chisel3._
import chisel3.util._
import Config.Config._
import Hardcode.Hardcode._

class MEM extends Module {
  val io = IO(new Bundle {
    // Data from EX module
    val ex2mem = Flipped(new ex2memBits)

    // result
    val mem2id  = new mem2idBits

    // For exterior data RAM
    val mem2ram = new mem2ramBits

    val mem2wb  = new mem2wbBits

    val mem_valid = Output(Bool())
  })

  
  // Default values for the registers
  val mem_wd = Wire(UInt(REG_ADDR_BUS_WIDTH.W))
  val mem_wreg = Wire(Bool())
  val mem_wdata = Wire(UInt(REG_BUS_WIDTH.W))
  val mem_addr = Wire(UInt(REG_BUS_WIDTH.W))
  val mem_sel = Wire(UInt(BYTE_SEL_BUS_WIDTH.W))
  val mem_data = Wire(UInt(REG_BUS_WIDTH.W))
  val mem_ce = Wire(Bool())

  // Default values to avoid uninitialized values
  mem_wd := 0.U
  mem_wreg := false.B
  mem_wdata := 0.U
  mem_addr := 0.U
  mem_sel := 0.U
  mem_data := 0.U
  mem_ce := false.B

  // Combinational logic for memory operations
  mem_wd := io.ex2mem.wd
  mem_wreg := io.ex2mem.wreg
  mem_wdata := io.ex2mem.wdata
  mem_addr := 0.U
  mem_sel := 0.U
  mem_data := 0.U
  mem_ce := false.B
io.mem2ram.mem_arsize := 2.U
io.mem2ram.mem_awsize := 2.U
  // Load and store operations based on ALU operation
  switch(io.ex2mem.aluop) {
      is(EXE_LB_OP) {
        mem_addr := io.ex2mem.mem_addr
        mem_ce := true.B
        val byte_data = MuxLookup(io.ex2mem.mem_addr(1, 0), 0.U(8.W), Seq(
        0.U -> io.mem2ram.mem_data_i(7, 0),    
        1.U -> io.mem2ram.mem_data_i(15, 8),   
        2.U -> io.mem2ram.mem_data_i(23, 16),  
        3.U -> io.mem2ram.mem_data_i(31, 24)  
      ))
        io.mem2ram.mem_arsize := 0.U
        mem_wdata := Cat(Fill(24,  byte_data(7)), byte_data(7, 0))
      }
      is(EXE_LH_OP) {
        mem_addr := io.ex2mem.mem_addr
        mem_ce := true.B
        val half_data = Mux(io.ex2mem.mem_addr(1),
        io.mem2ram.mem_data_i(31, 16),
        io.mem2ram.mem_data_i(15, 0))
        io.mem2ram.mem_arsize := 1.U
        mem_wdata := Cat(Fill(16, half_data(15)), half_data(15, 0)) 
       }
  
      is(EXE_LW_OP) {
        mem_addr := io.ex2mem.mem_addr
        mem_ce := true.B
        io.mem2ram.mem_arsize := 2.U
        mem_wdata := io.mem2ram.mem_data_i
      }
  
      is(EXE_LBU_OP) {
        mem_addr := io.ex2mem.mem_addr
        mem_ce := true.B
        val byte_data = MuxLookup(io.ex2mem.mem_addr(1, 0), 0.U(8.W), Seq(
          0.U -> io.mem2ram.mem_data_i(7, 0),    
          1.U -> io.mem2ram.mem_data_i(15, 8),   
          2.U -> io.mem2ram.mem_data_i(23, 16),  
          3.U -> io.mem2ram.mem_data_i(31, 24)  
        ))
        io.mem2ram.mem_arsize := 0.U
        mem_wdata := Cat(Fill(24, 0.U), byte_data(7, 0)) 
      }
      
      is(EXE_LHU_OP) {
        mem_addr := io.ex2mem.mem_addr
        mem_ce := true.B
        val half_data = Mux(io.ex2mem.mem_addr(1),
          io.mem2ram.mem_data_i(31, 16),
          io.mem2ram.mem_data_i(15, 0))
        io.mem2ram.mem_arsize := 1.U
        mem_wdata := Cat(Fill(16, 0.U), half_data(15, 0)) 
      }
      is(EXE_SB_OP) {
        mem_addr := io.ex2mem.mem_addr
        mem_ce := true.B
      switch(io.ex2mem.mem_addr(1,0)) {
        is(0.U) { mem_sel := "b0001".U }
        is(1.U) { mem_sel := "b0010".U } 
        is(2.U) { mem_sel := "b0100".U }
        is(3.U) { mem_sel := "b1000".U } 
      }
      io.mem2ram.mem_awsize := 0.U
      mem_data := io.ex2mem.reg2 << (Cat(io.ex2mem.mem_addr(1,0), 0.U(3.W))) 
      }
      is(EXE_SH_OP) {
        mem_addr := io.ex2mem.mem_addr
        mem_ce := true.B
        switch(io.ex2mem.mem_addr(1)) {
        is(false.B) { mem_sel := "b0011".U }
        is(true.B) { mem_sel := "b1100".U } 
      }
      io.mem2ram.mem_awsize := 1.U
      mem_data := io.ex2mem.reg2 << (Cat(io.ex2mem.mem_addr(1), 0.U(4.W)))
      }
      is(EXE_SW_OP) {
        mem_addr := io.ex2mem.mem_addr
        mem_ce := true.B
        mem_data := io.ex2mem.reg2
        mem_sel := "b1111".U
        io.mem2ram.mem_awsize := 2.U
      }
    }

  // Output values to MEM module
  io.mem2id.by_wd:= mem_wd
  io.mem2id.by_wreg := mem_wreg && io.mem_valid
  io.mem2id.by_wdata := mem_wdata
  io.mem2id.by_alusel:= io.ex2mem.alusel
  io.mem2id.by_stall := !io.mem2ram.mem_data_valid

  io.mem2wb.waddr:= mem_wd
  io.mem2wb.we := mem_wreg
  io.mem2wb.wdata := mem_wdata
  io.mem2wb.pc    := io.ex2mem.pc
  io.mem2wb.inst  := io.ex2mem.inst
  io.mem2wb.valid := io.ex2mem.valid && io.mem_valid
  io.mem2wb.csr_wr_en := io.ex2mem.csr_wr_en
  io.mem2wb.csr_wr_addr := io.ex2mem.csr_wr_addr
  io.mem2wb.csr_wr_data := io.ex2mem.csr_wr_data
  io.mem2wb.csr_ecall_en := io.ex2mem.csr_ecall_en

  io.mem2ram.mem_addr_o := mem_addr
  io.mem2ram.mem_sel_o := mem_sel
  io.mem2ram.mem_data_o := mem_data
  io.mem2ram.mem_ce_o := mem_ce
  io.mem2ram.mem_isWrite := io.ex2mem.aluop === EXE_SB_OP || io.ex2mem.aluop === EXE_SH_OP || io.ex2mem.aluop === EXE_SW_OP
  io.mem_valid:=Mux(io.mem2ram.mem_ce_o,io.mem2ram.mem_data_valid,true.B)
}
