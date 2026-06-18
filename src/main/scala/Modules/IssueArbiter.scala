package Modules

import chisel3._
import chisel3.util._

class IssueArbiter extends Module {
  val io = IO(new Bundle {
    val scalarIssue = Flipped(Decoupled(new id2exBits))
    val vectorIssue = Flipped(Decoupled(new id2vecBits))
    val tensorIssue = Flipped(Decoupled(new id2tensorBits))
    val scalarSink = Decoupled(new id2exBits)
    val vectorSink = Decoupled(new id2vecBits)
    val tensorSink = Decoupled(new id2tensorBits)
    val issueReady = Output(Bool())
  })

  val tensorSelected = io.tensorIssue.valid
  val vectorSelected = io.vectorIssue.valid && !tensorSelected
  val scalarSelected = io.scalarIssue.valid && !vectorSelected && !tensorSelected

  io.scalarSink.valid := scalarSelected
  io.scalarSink.bits := io.scalarIssue.bits
  io.vectorSink.valid := vectorSelected
  io.vectorSink.bits := io.vectorIssue.bits
  io.tensorSink.valid := tensorSelected
  io.tensorSink.bits := io.tensorIssue.bits

  io.scalarIssue.ready := scalarSelected && io.scalarSink.ready
  io.vectorIssue.ready := vectorSelected && io.vectorSink.ready
  io.tensorIssue.ready := tensorSelected && io.tensorSink.ready
  io.issueReady := Mux(tensorSelected, io.tensorSink.ready,
    Mux(vectorSelected, io.vectorSink.ready, Mux(scalarSelected, io.scalarSink.ready, true.B)))
}
