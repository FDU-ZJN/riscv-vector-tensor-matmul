package Modules

import chisel3._
import chisel3.util._ // Import util for convenience, though not strictly required here
import Hardcode.Hardcode._
import Config.Config._


class WB extends Module {
  val io = IO(new Bundle {
    // Inputs from MEM stage or previous stage
    val valid = Input(Bool())
    val mem_wreg = Input(Bool())
    val pc = Input(UInt(INST_ADDR_BUS_WIDTH.W))
    val mem_waddr = Input(UInt(REG_ADDR_BUS_WIDTH.W))
    val mem_wdata = Input(UInt(REG_BUS_WIDTH.W))

    // CSR Inputs
    val mem_csr_wr_en = Input(Bool())
    val mem_csr_wr_addr = Input(UInt(12.W))
    val mem_csr_wr_data = Input(UInt(32.W))
    val mem_csr_ecall_en = Input(Bool())

    val inst_valid = Input(Bool())
    val inst = Input(UInt(INST_BUS_WIDTH.W))

    // Outputs to RegFile/CSRs
    val wb_wreg = Output(Bool())
    val wb_waddr = Output(UInt(REG_ADDR_BUS_WIDTH.W))
    val wb_wdata = Output(UInt(REG_BUS_WIDTH.W))

    // CSR Outputs
    val csr_wr_en = Output(Bool())
    val csr_wr_addr = Output(UInt(12.W))
    val csr_wr_data = Output(UInt(32.W))
    val csr_ecall_en = Output(Bool())

    val wb_pc = Output(UInt(INST_ADDR_BUS_WIDTH.W))
    val wb_inst = Output(UInt(INST_BUS_WIDTH.W))
    val wb_valid = Output(Bool())
  })

  // Implementation of the combinational logic (equivalent to Verilog's always@(*))

  when(io.valid) {
    // Pass-through when valid is high
    io.wb_wreg       := io.mem_wreg
    io.wb_waddr      := io.mem_waddr
    io.wb_wdata      := io.mem_wdata
    io.csr_ecall_en  := io.mem_csr_ecall_en
    io.csr_wr_addr   := io.mem_csr_wr_addr
    io.csr_wr_data   := io.mem_csr_wr_data
    io.csr_wr_en     := io.mem_csr_wr_en
    io.wb_pc         := io.pc
    io.wb_inst       := io.inst
    io.wb_valid      := io.inst_valid
  } .otherwise {
    // Zero out outputs when valid is low (Bubble/Stall)
    io.wb_wreg       := false.B
    io.wb_waddr      := 0.U
    io.wb_wdata      := 0.U
    io.csr_ecall_en  := false.B
    io.csr_wr_addr   := 0.U
    io.csr_wr_data   := 0.U
    io.csr_wr_en     := false.B
    io.wb_pc         := 0.U
    io.wb_inst       := 0.U
    io.wb_valid      := false.B
  }
}