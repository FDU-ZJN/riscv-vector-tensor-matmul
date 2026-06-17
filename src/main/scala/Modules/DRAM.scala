package Modules

import chisel3._
import chisel3.util.HasBlackBoxResource
import Config.Config._

class DRAMIO extends Bundle {
  val clock = Input(Clock())
  val bank_addr = Input(Vec(VMAC_LANES, UInt(DATA_ADDR_BUS_WIDTH.W)))
  val bank_wdata = Input(Vec(VMAC_LANES, UInt(DATA_BUS_WIDTH.W)))
  val bank_wmask = Input(Vec(VMAC_LANES, UInt(BYTE_SEL_BUS_WIDTH.W)))
  val bank_en = Input(Vec(VMAC_LANES, Bool()))
  val bank_wen = Input(Vec(VMAC_LANES, Bool()))
  val bank_rdata = Output(Vec(VMAC_LANES, UInt(DATA_BUS_WIDTH.W)))
  val bank_valid = Output(Vec(VMAC_LANES, Bool()))
}

class DRAMSimBB extends BlackBox with HasBlackBoxResource {
  val io = IO(new DRAMIO)
  override def desiredName: String = "DRAM"
  addResource("DRAM.v")
}

class DRAMFpgaBB extends BlackBox with HasBlackBoxResource {
  val io = IO(new DRAMIO)
  override def desiredName: String = "DRAM"
  addResource("DRAMFpga.sv")
}

class DRAMWrap extends Module {
  val io = IO(new DRAMIO)

  if (isFpga) {
    val impl = Module(new DRAMFpgaBB)
    impl.io.clock := io.clock
    impl.io.bank_addr := io.bank_addr
    impl.io.bank_wdata := io.bank_wdata
    impl.io.bank_wmask := io.bank_wmask
    impl.io.bank_en := io.bank_en
    impl.io.bank_wen := io.bank_wen
    io.bank_rdata := impl.io.bank_rdata
    io.bank_valid := impl.io.bank_valid
  } else {
    val impl = Module(new DRAMSimBB)
    impl.io.clock := io.clock
    impl.io.bank_addr := io.bank_addr
    impl.io.bank_wdata := io.bank_wdata
    impl.io.bank_wmask := io.bank_wmask
    impl.io.bank_en := io.bank_en
    impl.io.bank_wen := io.bank_wen
    io.bank_rdata := impl.io.bank_rdata
    io.bank_valid := impl.io.bank_valid
  }
}
