package Unit

import chisel3._
import chisel3.util._
import Config.Config._
import Modules._
import Utils._
import Unit._
import chisel3.experimental._

class Clint extends Module {
  val io = IO(new Bundle {
    val slave       = Flipped(new AXI4)
  })
  val mtime = RegInit(0.U(64.W))

  val tick = RegInit(false.B)
  tick := !tick

  when(tick) {
    mtime := mtime + 1.U
  }
  val sIdle  :: sRead :: Nil = Enum(2)
  val addr = RegInit(0.U(32.W))
  val state = RegInit(sIdle)
  state := MuxLookup(state, sIdle, Seq(
    sIdle -> Mux(io.slave.arready && io.slave.arvalid,sRead,sIdle),
    sRead -> Mux(io.slave.rvalid && io.slave.rready, sIdle, sRead),
  ))
  io.slave.arready := state === sIdle
  io.slave.rvalid := state === sRead
  addr := Mux(state===sIdle && io.slave.arready && io.slave.arvalid,io.slave.araddr,addr)
  io.slave.rdata := Mux(addr(2),mtime(63,32),mtime(32,0))
  io.slave.rid := 0.U
  io.slave.rresp := 0.U
  io.slave.rlast := 0.U
  // no-use
  io.slave.awready := false.B
  io.slave.wready := false.B
  io.slave.bvalid := false.B
  io.slave.bresp  := 0.U
  io.slave.bid   := 0.U
}
