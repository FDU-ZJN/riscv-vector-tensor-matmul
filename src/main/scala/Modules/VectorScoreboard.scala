package Modules

import chisel3._
import chisel3.util._
import Config.Config._
import Hardcode.Hardcode._

class VectorScoreboard extends Module {
  val io = IO(new Bundle {
    val queryValid = Input(Bool())
    val queryCmd = Input(new id2vecBits)
    val queryHazard = Output(Bool())

    val issueFire = Input(Bool())
    val issueCmd = Input(new id2vecBits)

    val cancel = Input(Bool())
    val cancelCmd = Input(new id2vecBits)

    val complete = Input(Bool())
    val completeCmd = Input(new id2vecBits)

    val scalarBusy = Output(Vec(REG_NUM, Bool()))
    val vectorBusy = Output(Vec(VREG_NUM, Bool()))
  })

  val scalarBusyCount = RegInit(VecInit(Seq.fill(REG_NUM)(0.U(2.W))))
  val vectorBusyCount = RegInit(VecInit(Seq.fill(VREG_NUM)(0.U(2.W))))

  private def usesScalarRs1(op: UInt): Bool = {
    op === VEC_SETVL || op === VEC_LOAD32 || op === VEC_STORE32 || op === VEC_MACCVX
  }

  private def writesScalarRd(op: UInt, rd: UInt): Bool = {
    op === VEC_SETVL && rd =/= 0.U
  }

  private def writesVectorRd(op: UInt): Bool = {
    op === VEC_LOAD32 || op === VEC_MACCVX
  }

  private def readVec1En(op: UInt): Bool = {
    op === VEC_STORE32 || op === VEC_MACCVX
  }

  private def readVec1Addr(cmd: id2vecBits): UInt = {
    Mux(cmd.op === VEC_STORE32 || cmd.op === VEC_MACCVX, cmd.vd, cmd.vs1)
  }

  private def readVec2En(op: UInt): Bool = {
    op === VEC_MACCVX
  }

  private def readVec2Addr(cmd: id2vecBits): UInt = cmd.vs2

  val queryScalarAddr = io.queryCmd.inst(19, 15)
  val queryVec1Addr = readVec1Addr(io.queryCmd)
  val queryVec2Addr = readVec2Addr(io.queryCmd)

  val queryScalarHazard = usesScalarRs1(io.queryCmd.op) && io.queryValid && scalarBusyCount(queryScalarAddr) =/= 0.U
  val queryScalarWaw = writesScalarRd(io.queryCmd.op, io.queryCmd.rd) && io.queryValid && scalarBusyCount(io.queryCmd.rd) =/= 0.U
  val queryVec1Hazard = readVec1En(io.queryCmd.op) && io.queryValid && vectorBusyCount(queryVec1Addr) =/= 0.U
  val queryVec2Hazard = readVec2En(io.queryCmd.op) && io.queryValid && vectorBusyCount(queryVec2Addr) =/= 0.U
  val queryVecWaw = writesVectorRd(io.queryCmd.op) && io.queryValid && vectorBusyCount(io.queryCmd.vd) =/= 0.U

  io.queryHazard := queryScalarHazard || queryScalarWaw || queryVec1Hazard || queryVec2Hazard || queryVecWaw

  for (i <- 0 until REG_NUM) {
    val issueHit = io.issueFire && writesScalarRd(io.issueCmd.op, io.issueCmd.rd) && io.issueCmd.rd === i.U
    val cancelHit = io.cancel && writesScalarRd(io.cancelCmd.op, io.cancelCmd.rd) && io.cancelCmd.rd === i.U
    val completeHit = io.complete && writesScalarRd(io.completeCmd.op, io.completeCmd.rd) && io.completeCmd.rd === i.U
    val inc = issueHit.asUInt
    val dec = cancelHit.asUInt + completeHit.asUInt
    when(inc > dec) {
      scalarBusyCount(i) := scalarBusyCount(i) + 1.U
    }.elsewhen(dec > inc) {
      scalarBusyCount(i) := scalarBusyCount(i) - 1.U
    }
    io.scalarBusy(i) := scalarBusyCount(i) =/= 0.U
  }

  for (i <- 0 until VREG_NUM) {
    val issueHit = io.issueFire && writesVectorRd(io.issueCmd.op) && io.issueCmd.vd === i.U
    val cancelHit = io.cancel && writesVectorRd(io.cancelCmd.op) && io.cancelCmd.vd === i.U
    val completeHit = io.complete && writesVectorRd(io.completeCmd.op) && io.completeCmd.vd === i.U
    val inc = issueHit.asUInt
    val dec = cancelHit.asUInt + completeHit.asUInt
    when(inc > dec) {
      vectorBusyCount(i) := vectorBusyCount(i) + 1.U
    }.elsewhen(dec > inc) {
      vectorBusyCount(i) := vectorBusyCount(i) - 1.U
    }
    io.vectorBusy(i) := vectorBusyCount(i) =/= 0.U
  }
}
