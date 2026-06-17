package Modules

import chisel3._
import chisel3.util.HasBlackBoxResource
import chisel3.util._
import Config.Config._
class HALT extends BlackBox with HasBlackBoxResource {
  val io = IO(new Bundle {
    val clock = Input(Clock())
    val pc_i = Input(UInt(INST_ADDR_BUS_WIDTH.W))
  })

  // trigger dpic ebreak
  addResource("HALT.v")
} 
