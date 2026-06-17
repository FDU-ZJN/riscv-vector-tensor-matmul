package Modules

import chisel3._
import chisel3.util.HasBlackBoxResource
import Config.Config._

class IROM extends BlackBox with HasBlackBoxResource {
  val io = IO(new Bundle {
    val addr = Input(UInt(INST_ADDR_BUS_WIDTH.W))
    val inst = Output(UInt(INST_BUS_WIDTH.W))
  })

  addResource("IROM.v")
}
