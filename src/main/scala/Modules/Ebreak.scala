package Modules

import chisel3._
import chisel3.util.HasBlackBoxResource
import chisel3.util.experimental.BoringUtils

class Ebreak extends BlackBox with HasBlackBoxResource {
  val io = IO(new Bundle {
    val clock = Input(Clock())
    val inst = Input(UInt(32.W))
    val pc = Input(UInt(32.W))
  })

  // trigger dpic ebreak
  addResource("Ebreak.v")
}