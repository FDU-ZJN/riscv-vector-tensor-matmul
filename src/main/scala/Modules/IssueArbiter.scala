package Modules

import chisel3._
import chisel3.util._

class IssueArbiter extends Module {
  val io = IO(new Bundle {
    val scalarIssue = Flipped(Decoupled(new id2exBits))
    val vectorIssue = Flipped(Decoupled(new id2vecBits))
    val scalarSink = Decoupled(new id2exBits)
    val vectorSink = Decoupled(new id2vecBits)
    val issueReady = Output(Bool())
  })

  val vectorSelected = io.vectorIssue.valid
  val scalarSelected = io.scalarIssue.valid && !vectorSelected

  io.scalarSink.valid := scalarSelected
  io.scalarSink.bits := io.scalarIssue.bits
  io.vectorSink.valid := vectorSelected
  io.vectorSink.bits := io.vectorIssue.bits

  io.scalarIssue.ready := scalarSelected && io.scalarSink.ready
  io.vectorIssue.ready := vectorSelected && io.vectorSink.ready
  io.issueReady := Mux(vectorSelected, io.vectorSink.ready, Mux(scalarSelected, io.scalarSink.ready, true.B))
}
