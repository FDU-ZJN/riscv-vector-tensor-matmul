package Modules

import chisel3._
import chisel3.util._ // Import util for convenience, though not strictly required here
import Hardcode.Hardcode._
import Config.Config._


class WB extends Module {
  val io = IO(new Bundle {
    val upstream = Flipped(Decoupled(new mem2wbBits))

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

  io.upstream.ready := true.B

  when(io.upstream.valid) {
    // Pass-through when valid is high
    io.wb_wreg       := io.upstream.bits.we
    io.wb_waddr      := io.upstream.bits.waddr
    io.wb_wdata      := io.upstream.bits.wdata
    io.csr_ecall_en  := io.upstream.bits.csr_ecall_en
    io.csr_wr_addr   := io.upstream.bits.csr_wr_addr
    io.csr_wr_data   := io.upstream.bits.csr_wr_data
    io.csr_wr_en     := io.upstream.bits.csr_wr_en
    io.wb_pc         := io.upstream.bits.pc
    io.wb_inst       := io.upstream.bits.inst
    io.wb_valid      := io.upstream.valid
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
