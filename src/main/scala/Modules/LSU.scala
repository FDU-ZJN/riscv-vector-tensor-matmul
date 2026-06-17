package Modules

import chisel3._
import chisel3.util._
import Config.Config._
import Hardcode.Hardcode._
class LSU extends Module {
  val io = IO(new Bundle {
    val ramAXI = new AXIIO
    val mem2ram = Flipped (new mem2ramBits)
  })
  val sIdle :: sWriteAddr :: sWriteData :: sWriteResp :: sReadAddr :: sReadData :: Nil = Enum(6)
  val state = RegInit(sIdle)
state := MuxLookup(state, sIdle, Seq(
  sIdle -> Mux(io.mem2ram.mem_ce_o,
    Mux(io.mem2ram.mem_isWrite, Mux(io.ramAXI.awready,sWriteAddr,sIdle), Mux(io.ramAXI.arready,sReadAddr,sIdle))
    ,sIdle),
  sWriteAddr -> Mux(io.ramAXI.wready, sWriteData, sWriteAddr),
  sWriteData -> Mux(io.ramAXI.bvalid, sWriteResp, sWriteData),
  sWriteResp -> sIdle,
  sReadAddr -> Mux(io.ramAXI.rvalid, sIdle, sReadAddr),
))
io.ramAXI.araddr := io.mem2ram.mem_addr_o
io.ramAXI.arsize := io.mem2ram.mem_arsize
io.ramAXI.arvalid := state === sIdle && !io.mem2ram.mem_isWrite && io.ramAXI.araddr =/= 0.U
io.ramAXI.rready := state === sReadAddr
io.ramAXI.awaddr := io.mem2ram.mem_addr_o
io.ramAXI.awvalid := state === sIdle && io.mem2ram.mem_isWrite && io.ramAXI.awaddr =/= 0.U
io.ramAXI.awsize  := io.mem2ram.mem_awsize
io.ramAXI.wdata := io.mem2ram.mem_data_o
io.ramAXI.wstrb := io.mem2ram.mem_sel_o
io.ramAXI.wvalid := state === sWriteAddr
io.ramAXI.bready := state === sWriteData
io.mem2ram.mem_req_ready := state === sIdle && Mux(io.mem2ram.mem_isWrite, io.ramAXI.awready, io.ramAXI.arready)
io.mem2ram.mem_data_valid := (io.ramAXI.rready&&io.ramAXI.rvalid) || state === sWriteResp//may be not right
  io.mem2ram.mem_data_i  := io.ramAXI.rdata
}
