package Unit

import chisel3._
import chisel3.util._
import Config.Config._
import Utils._
import Modules._

class AXIArbiter extends Module{
    val io = IO(new Bundle{
        val AXI_IFU  = Flipped(new AXIIO)
        val AXI_LSU  = Flipped(new AXIIO)
        val AXI_CPU  = new AXIIO
    })
  val no_request :: ifu_only :: lsu_only :: Nil = Enum(3)
  val ArbiterBusy = RegInit(false.B)
    val ArbiterState = RegInit(lsu_only)
    ArbiterState := Mux(ArbiterBusy, ArbiterState ,MuxCase(no_request, Array(
        ((!io.AXI_IFU.arvalid) && (!io.AXI_LSU.arvalid)) -> (no_request),
        (  io.AXI_IFU.arvalid  && (!io.AXI_LSU.arvalid)) -> (ifu_only),
        ((!io.AXI_IFU.arvalid) &&   io.AXI_LSU.arvalid ) -> (lsu_only),
        (  io.AXI_IFU.arvalid  &&   io.AXI_LSU.arvalid ) -> (lsu_only)
    )))

ArbiterBusy := ArbiterState =/= no_request  && !io.AXI_CPU.rvalid
//AR
io.AXI_CPU.arvalid := Mux(ArbiterBusy,MuxCase(false.B, Array(
        (ArbiterState === no_request)   -> (false.B),
        (ArbiterState === ifu_only)     -> (io.AXI_IFU.arvalid),
        (ArbiterState === lsu_only)     -> (io.AXI_LSU.arvalid),
    )),false.B)
io.AXI_CPU.araddr := MuxCase(0.U, Array(
        (ArbiterState === no_request)   -> (0.U),
        (ArbiterState === ifu_only)     -> (io.AXI_IFU.araddr),
        (ArbiterState === lsu_only)     -> (io.AXI_LSU.araddr),
    ))
io.AXI_CPU.arsize := MuxCase(0.U, Array(
    (ArbiterState === no_request)   -> (0.U),
    (ArbiterState === ifu_only)     -> (io.AXI_IFU.arsize),
    (ArbiterState === lsu_only)     -> (io.AXI_LSU.arsize),
))
//R
io.AXI_CPU.rready := MuxCase(false.B, Array(
        (ArbiterState === no_request)   -> (false.B),
        (ArbiterState === ifu_only)     -> (io.AXI_IFU.rready),
        (ArbiterState === lsu_only)     -> (io.AXI_LSU.rready),
    ))
io.AXI_IFU.rvalid := ArbiterState === ifu_only && io.AXI_CPU.rvalid
io.AXI_LSU.rvalid := ArbiterState === lsu_only && io.AXI_CPU.rvalid
io.AXI_IFU.rdata := Mux(ArbiterState === ifu_only, io.AXI_CPU.rdata, 0.U)
io.AXI_LSU.rdata := Mux(ArbiterState === lsu_only, io.AXI_CPU.rdata, 0.U)
io.AXI_IFU.rresp := Mux(ArbiterState === ifu_only, io.AXI_CPU.rresp, 0.U)
io.AXI_LSU.rresp := Mux(ArbiterState === lsu_only, io.AXI_CPU.rresp, 0.U)

io.AXI_IFU.arready := Mux(ArbiterBusy,ArbiterState === ifu_only && io.AXI_CPU.arready,false.B)
io.AXI_LSU.arready := Mux(ArbiterBusy,ArbiterState === lsu_only && io.AXI_CPU.arready,false.B)

io.AXI_IFU.awready  := false.B
io.AXI_IFU.wready   := false.B
io.AXI_IFU.bvalid   := false.B
io.AXI_IFU.bresp    := 0.U

io.AXI_CPU.awaddr<>io.AXI_LSU.awaddr
io.AXI_CPU.awvalid<>io.AXI_LSU.awvalid
io.AXI_CPU.awready<>io.AXI_LSU.awready
io.AXI_CPU.awsize<>io.AXI_LSU.awsize

io.AXI_CPU.wdata<>io.AXI_LSU.wdata
io.AXI_CPU.wstrb<>io.AXI_LSU.wstrb
io.AXI_CPU.wvalid<>io.AXI_LSU.wvalid
io.AXI_CPU.wready<>io.AXI_LSU.wready

io.AXI_CPU.bready<>io.AXI_LSU.bready
io.AXI_CPU.bvalid<>io.AXI_LSU.bvalid
io.AXI_CPU.bresp<>io.AXI_LSU.bresp



}