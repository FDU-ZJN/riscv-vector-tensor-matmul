package Modules

import chisel3._
import chisel3.util._

class PipelineRegister[T <: Data](gen: T) extends Module {
  val io = IO(new Bundle {
    val upstream = Flipped(Decoupled(gen.cloneType))
    val downstream = Decoupled(gen.cloneType)
    val flush = Input(Bool())
  })

  val validReg = RegInit(false.B)
  val bitsReg = Reg(gen.cloneType)

  io.upstream.ready := !validReg || io.downstream.ready
  io.downstream.valid := validReg
  io.downstream.bits := bitsReg

  when(io.flush) {
    validReg := false.B
  }.elsewhen(io.upstream.fire) {
    validReg := true.B
    bitsReg := io.upstream.bits
  }.elsewhen(io.downstream.fire) {
    validReg := false.B
  }
}
