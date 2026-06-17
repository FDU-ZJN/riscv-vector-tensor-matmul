package Modules

import chisel3._
import chisel3.util.HasBlackBoxResource
import Config.Config._

class IROMIO extends Bundle {
  val clock = Input(Clock())
  val addr = Input(UInt(INST_ADDR_BUS_WIDTH.W))
  val en = Input(Bool())
  val inst = Output(UInt(INST_BUS_WIDTH.W))
  val valid = Output(Bool())
  val resp_addr = Output(UInt(INST_ADDR_BUS_WIDTH.W))
}

class IROMSimBB extends BlackBox with HasBlackBoxResource {
  val io = IO(new IROMIO)
  override def desiredName: String = "IROM"
  addResource("IROM.v")
}

class IROMFpgaBB extends BlackBox with HasBlackBoxResource {
  val io = IO(new IROMIO)
  override def desiredName: String = "IROM"
  addResource("IROMFpga.sv")
}

class IROMWrap extends Module {
  val io = IO(new IROMIO)

  if (isFpga) {
    val impl = Module(new IROMFpgaBB)
    impl.io.clock := io.clock
    impl.io.addr := io.addr
    impl.io.en := io.en
    io.inst := impl.io.inst
    io.valid := impl.io.valid
    io.resp_addr := impl.io.resp_addr
  } else {
    val impl = Module(new IROMSimBB)
    impl.io.clock := io.clock
    impl.io.addr := io.addr
    impl.io.en := io.en
    io.inst := impl.io.inst
    io.valid := impl.io.valid
    io.resp_addr := impl.io.resp_addr
  }
}
