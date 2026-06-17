package Modules

import chisel3._
import chisel3.util.HasBlackBoxResource
import Config.Config._

class DRAM extends BlackBox with HasBlackBoxResource {
  val io = IO(new Bundle {
    val clock = Input(Clock())
    val addr = Input(UInt(DATA_ADDR_BUS_WIDTH.W))
    val wdata = Input(UInt(DATA_BUS_WIDTH.W))
    val wmask = Input(UInt(BYTE_SEL_BUS_WIDTH.W))
    val en = Input(Bool())
    val wen = Input(Bool())
    val rdata = Output(UInt(DATA_BUS_WIDTH.W))
    val valid = Output(Bool())
    val vec_addr = Input(UInt(DATA_ADDR_BUS_WIDTH.W))
    val vec_wdata = Input(Vec(VMAC_LANES, UInt(DATA_BUS_WIDTH.W)))
    val vec_wmask = Input(Vec(VMAC_LANES, UInt(BYTE_SEL_BUS_WIDTH.W)))
    val vec_en = Input(Bool())
    val vec_wen = Input(Bool())
    val vec_rdata = Output(Vec(VMAC_LANES, UInt(DATA_BUS_WIDTH.W)))
    val vec_valid = Output(Bool())
  })

  addResource("DRAM.v")
}
