package Modules

import chisel3._
import chisel3.util._
import Config.Config._
import Utils._
import Unit._

class NPC extends Module{
  val io = IO(new Bundle {})
  val core = Module(new Core(0x80000000L))
  val mem  = Module(new RAM)

  mem.io.clock := clock
  // AXI4-Lite Write Address Channel
  mem.io.AWADDR := core.io.master.awaddr
  mem.io.AWVALID := core.io.master.awvalid
  mem.io.AWREADY <> core.io.master.awready

  // AXI4-Lite Write Data Channel
  mem.io.WDATA := core.io.master.wdata
  mem.io.WSTRB := core.io.master.wstrb
  mem.io.WVALID := core.io.master.wvalid
  mem.io.WREADY <> core.io.master.wready

  // AXI4-Lite Write Response Channel
  mem.io.BRESP <> core.io.master.bresp
  mem.io.BVALID <> core.io.master.bvalid
  mem.io.BREADY := core.io.master.bready

  // AXI4-Lite Read Address Channel
  mem.io.ARADDR := core.io.master.araddr
  mem.io.ARVALID := core.io.master.arvalid
  mem.io.ARREADY <> core.io.master.arready

  // AXI4-Lite Read Data Channel
  mem.io.RDATA <> core.io.master.rdata
  mem.io.RRESP <> core.io.master.rresp
  mem.io.RVALID <> core.io.master.rvalid
  mem.io.RREADY := core.io.master.rready

  core.io.master.bid :=0.U
  core.io.master.rlast:=0.U
  core.io.master.rid :=0.U

  core.io.slave.wstrb := 0.U
  core.io.slave.awvalid := false.B
  core.io.slave.awid := 0.U
  core.io.slave.wvalid := false.B
  core.io.slave.arvalid := false.B
  core.io.slave.arlen := 0.U
  core.io.slave.awaddr := 0.U
  core.io.slave.arsize := 0.U
  core.io.slave.awlen := 0.U
  core.io.slave.wlast := false.B
  core.io.slave.wdata := 0.U
  core.io.slave.awburst := 0.U
  core.io.slave.arburst := 0.U
  core.io.slave.awsize := 0.U
  core.io.slave.rready := false.B
  core.io.slave.bready := false.B
  core.io.slave.arid := 0.U
  core.io.slave.araddr := 0.U

  // 中断信号
  core.io.interrupt := false.B
}
