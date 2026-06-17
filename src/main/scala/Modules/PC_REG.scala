package Modules

import chisel3._
import chisel3.util._
import Config.Config._

class PC_REG (val START_ADDR: Long = 0x80000000L) extends Module {
  val io = IO(new Bundle {
    val ex2pc      = Flipped(new ex2pcBits)
    val pred_taken = Input(Bool())
    val pred_addr = Input(UInt(INST_ADDR_BUS_WIDTH.W))
    val req        = Decoupled(UInt(INST_ADDR_BUS_WIDTH.W))
  })


  val pc_reg = RegInit(START_ADDR.U(INST_ADDR_BUS_WIDTH.W))
  val redirect = io.ex2pc.br_taken || io.pred_taken

  when(io.ex2pc.br_taken) {
    pc_reg := io.ex2pc.br_addr
  }.elsewhen(io.pred_taken) {
    pc_reg := io.pred_addr
  }.elsewhen(io.req.fire) {
    pc_reg := pc_reg + 4.U
  }

  io.req.valid := !redirect
  io.req.bits := pc_reg
}
