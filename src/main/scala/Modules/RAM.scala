package Modules

import chisel3._
import chisel3.util._
import Config.Config._
import Hardcode.Hardcode._
class RAM extends BlackBox with HasBlackBoxResource {
  val io = IO(new Bundle {
  val clock = Input(Clock())

  // AXI4-Lite Write Address Channel
  val AWADDR = Input(UInt(32.W))
  val AWVALID = Input(Bool())
  val AWREADY = Output(Bool())

  // AXI4-Lite Write Data Channel
  val WDATA = Input(UInt(32.W))
  val WSTRB = Input(UInt(4.W))  // Byte-wise write enable
  val WVALID = Input(Bool())
  val WREADY = Output(Bool())

  // AXI4-Lite Write Response Channel
  val BRESP = Output(UInt(2.W))  // 2'b00: OKAY, 2'b10: SLVERR
  val BVALID = Output(Bool())
  val BREADY = Input(Bool())

  // AXI4-Lite Read Address Channel
  val ARADDR = Input(UInt(32.W))
  val ARVALID = Input(Bool())
  val ARREADY = Output(Bool())

  // AXI4-Lite Read Data Channel
  val RDATA = Output(UInt(32.W))
  val RRESP = Output(UInt(2.W))  // 2'b00: OKAY, 2'b10: SLVERR
  val RVALID = Output(Bool())
  val RREADY = Input(Bool())
  })

  addResource("RAM.v")
}
