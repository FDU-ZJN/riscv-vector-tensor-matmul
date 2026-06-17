package Modules

import chisel3._
import chisel3.util._
import Config.Config._

class PC_REG (val START_ADDR: Long = 0x80000000L) extends Module {
  val io = IO(new Bundle {
    // for branch
    val ex2pc      = Flipped(new ex2pcBits)
    val pc         = Output(UInt(INST_ADDR_BUS_WIDTH.W))
    val SlaveValid = Input(Bool())
    val mem_valid   = Input(Bool())
  })


  // PC logic
  val pc_reg = RegInit(UInt(INST_ADDR_BUS_WIDTH.W),(START_ADDR - 4).U)

pc_reg := MuxCase(pc_reg, Array(
        (!io.mem_valid) -> (pc_reg), // mem valid, pc + 4
        (io.SlaveValid && !io.ex2pc.br_taken) -> (pc_reg + 4.U), // shake hand success, not jump
        (io.ex2pc.br_taken) -> (io.ex2pc.br_addr), // jump judge complete
    ))
  io.pc := pc_reg
}
