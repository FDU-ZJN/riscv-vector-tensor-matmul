package Modules

import chisel3._
import chisel3.util._
import chisel3.util.HasBlackBoxResource
import Config.Config._

class IMACIO extends Bundle {
  val clock = Input(Clock())
  val a = Input(UInt(REG_BUS_WIDTH.W))
  val b = Input(UInt(REG_BUS_WIDTH.W))
  val c = Input(UInt(REG_BUS_WIDTH.W))
  val p = Output(UInt(REG_BUS_WIDTH.W))
}

class IMACSim extends Module {
  val io = IO(new IMACIO)
  val a8 = io.a(7, 0).asSInt
  val b8 = io.b(7, 0).asSInt
  val mulS0 = RegNext((a8 * b8).asUInt.pad(REG_BUS_WIDTH))
  val addS1 = RegNext(mulS0 + io.c)
  io.p := addS1
}

class IMACFpga extends BlackBox with HasBlackBoxResource {
  val io = IO(new IMACIO)
  addResource("IMACFpga.v")
}

class IMAC extends Module {
  val io = IO(new IMACIO)

  if (isFpga) {
    val bb = Module(new IMACFpga)
    bb.io.clock := io.clock
    bb.io.a := io.a
    bb.io.b := io.b
    bb.io.c := io.c
    io.p := bb.io.p
  } else {
    val rtl = Module(new IMACSim)
    rtl.io.clock := io.clock
    rtl.io.a := io.a
    rtl.io.b := io.b
    rtl.io.c := io.c
    io.p := rtl.io.p
  }
}
