package Modules

import chisel3._
import chisel3.util._
import Config.Config._
class ROM extends BlackBox with HasBlackBoxResource{
    val io =IO(new Bundle{
    val clock= Input(Clock())
    val araddr = Input(UInt(AXI_ADDR_BUS_WIDTH.W))
    val arready= Output(Bool())
    val arvalid= Input(Bool())
    //R
    val rready = Input(Bool())
    val rdata  = Output(UInt(AXI_DATA_BUS_WIDTH.W))
    val rresp  = Output(UInt(AXI_ID_BUS_WIDTH.W))
    val rvalid = Output(Bool())
    })
  addResource("ROM.v")
}