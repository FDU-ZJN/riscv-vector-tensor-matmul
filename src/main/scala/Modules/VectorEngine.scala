package Modules

import chisel3._
import chisel3.util._
import Config.Config._
import Hardcode.Hardcode._

class VectorEngine extends Module {
  // The MAC inputs are first captured into macA/B/C regs, then IMAC itself is pipelined.
  // Completion therefore needs one extra cycle beyond the IMAC internal latency.
  private val macResultLatency = VEC_MAC_IP_LATENCY + 1

  val io = IO(new Bundle {
    val cmd_valid = Input(Bool())
    val cmd_ready = Output(Bool())
    val cmd = Input(new id2vecBits)

    val vrfRead1 = new vecReadPort
    val vrfRead2 = new vecReadPort
    val vrfWrite = new vecWritePort

    val memReqValid = Output(Bool())
    val memReqReady = Input(Bool())
    val memReqAddr = Output(Vec(VMAC_LANES, UInt(DATA_ADDR_BUS_WIDTH.W)))
    val memReqWdata = Output(Vec(VMAC_LANES, UInt(DATA_BUS_WIDTH.W)))
    val memReqWmask = Output(Vec(VMAC_LANES, UInt(BYTE_SEL_BUS_WIDTH.W)))
    val memReqLaneEn = Output(Vec(VMAC_LANES, Bool()))
    val memReqWen = Output(Bool())
    val memRespAddr = Output(Vec(VMAC_LANES, UInt(DATA_ADDR_BUS_WIDTH.W)))
    val memRespLaneEn = Output(Vec(VMAC_LANES, Bool()))
    val memRespData = Input(Vec(VMAC_LANES, UInt(DATA_BUS_WIDTH.W)))
    val memRespValid = Input(Vec(VMAC_LANES, Bool()))

    val scalarWrite = new vec2regBits
    val busy = Output(Bool())
    val memBusy = Output(Bool())
    val done = Output(Bool())
    val vl = Output(UInt(REG_BUS_WIDTH.W))
  })

  val activeValidReg = RegInit(false.B)
  val memWaitReg = RegInit(false.B)
  val macWaitReg = RegInit(false.B)
  val opReg = RegInit(VEC_NONE)
  val baseReg = RegInit(0.U(REG_BUS_WIDTH.W))
  val rdReg = RegInit(0.U(REG_ADDR_BUS_WIDTH.W))
  val vdReg = RegInit(0.U(VREG_ADDR_BUS_WIDTH.W))
  val vs1Reg = RegInit(0.U(VREG_ADDR_BUS_WIDTH.W))
  val vs2Reg = RegInit(0.U(VREG_ADDR_BUS_WIDTH.W))
  val vlReg = RegInit(0.U(REG_BUS_WIDTH.W))
  val scalarWe = Wire(Bool())
  val scalarAddr = Wire(UInt(REG_ADDR_BUS_WIDTH.W))
  val scalarData = Wire(UInt(REG_BUS_WIDTH.W))
  val done = Wire(Bool())
  val macValidPipe = RegInit(VecInit(Seq.fill(macResultLatency)(false.B)))
  val macUnits = Seq.fill(VLEN_ELEMS)(Module(new IMAC))

  def isMemOp(op: UInt): Bool = op === VEC_LOAD32 || op === VEC_STORE32
  def isStoreOp(op: UInt): Bool = op === VEC_STORE32
  def isMacOp(op: UInt): Bool = op === VEC_MACCVX

  val incomingMemOp = isMemOp(io.cmd.op)
  val incomingMacOp = isMacOp(io.cmd.op)
  val backendFree = !activeValidReg
  val activeLaneActive = VecInit((0 until VLEN_ELEMS).map(i => i.U < vlReg))
  val memCompleteNow = activeValidReg && memWaitReg &&
    VecInit((0 until VMAC_LANES).map(i => !activeLaneActive(i) || io.memRespValid(i))).asUInt.andR
  val macCompleteNow = activeValidReg && macWaitReg && macValidPipe.last
  val issueSlotOpen = backendFree || memCompleteNow || macCompleteNow

  val readOp = Wire(UInt(VEC_OP_BUS_WIDTH.W))
  val readBase = Wire(UInt(REG_BUS_WIDTH.W))
  val readVd = Wire(UInt(VREG_ADDR_BUS_WIDTH.W))
  val readVs1 = Wire(UInt(VREG_ADDR_BUS_WIDTH.W))
  val readVs2 = Wire(UInt(VREG_ADDR_BUS_WIDTH.W))
  val readVl = Wire(UInt(REG_BUS_WIDTH.W))

  when(issueSlotOpen) {
    readOp := io.cmd.op
    readBase := io.cmd.rs1_data
    readVd := io.cmd.vd
    readVs1 := io.cmd.vs1
    readVs2 := io.cmd.vs2
    readVl := vlReg
  }.otherwise {
    readOp := opReg
    readBase := baseReg
    readVd := vdReg
    readVs1 := vs1Reg
    readVs2 := vs2Reg
    readVl := vlReg
  }

  val issueLaneActive = VecInit((0 until VLEN_ELEMS).map(i => i.U < readVl))
  val memReqValid = io.cmd_valid && issueSlotOpen && incomingMemOp

  io.vrfRead1.addr := Mux(readOp === VEC_STORE32 || readOp === VEC_MACCVX, readVd, readVs1)
  io.vrfRead2.addr := readVs2
  io.vrfWrite.en := VecInit(Seq.fill(VLEN_ELEMS)(false.B))
  io.vrfWrite.addr := readVd
  io.vrfWrite.data := VecInit(Seq.fill(VLEN_ELEMS)(0.U(REG_BUS_WIDTH.W)))

  io.memReqValid := memReqValid
  io.memReqAddr := VecInit((0 until VMAC_LANES).map(i => readBase + (i.U << 2)))
  io.memReqWdata := VecInit((0 until VMAC_LANES).map(i => io.vrfRead1.data(i)))
  io.memReqWmask := VecInit((0 until VMAC_LANES).map(i => Mux(issueLaneActive(i), "b1111".U(BYTE_SEL_BUS_WIDTH.W), 0.U(BYTE_SEL_BUS_WIDTH.W))))
  io.memReqLaneEn := issueLaneActive
  io.memReqWen := isStoreOp(readOp)
  io.memRespAddr := VecInit((0 until VMAC_LANES).map(i => baseReg + (i.U << 2)))
  io.memRespLaneEn := activeLaneActive

  for (lane <- 0 until VLEN_ELEMS) {
    macUnits(lane).io.clock := clock
    macUnits(lane).io.a := Mux(issueSlotOpen, io.cmd.rs1_data, baseReg)
    macUnits(lane).io.b := io.vrfRead2.data(lane)
    macUnits(lane).io.c := io.vrfRead1.data(lane)
  }

  scalarWe := false.B
  scalarAddr := 0.U
  scalarData := 0.U
  done := false.B

  io.scalarWrite.we := scalarWe
  io.scalarWrite.waddr := scalarAddr
  io.scalarWrite.wdata := scalarData
  io.busy := activeValidReg && !memCompleteNow && !macCompleteNow
  io.memBusy := activeValidReg && memWaitReg && !memCompleteNow
  io.done := done
  io.vl := vlReg
  io.cmd_ready := issueSlotOpen && (!incomingMemOp || io.memReqReady)

  if (macResultLatency > 1) {
    for (stage <- macResultLatency - 1 to 1 by -1) {
      macValidPipe(stage) := macValidPipe(stage - 1)
    }
  }
  macValidPipe(0) := io.cmd_valid && io.cmd_ready && incomingMacOp

  when(memCompleteNow) {
    when(opReg === VEC_LOAD32) {
      io.vrfWrite.en := VecInit((0 until VLEN_ELEMS).map(i => i.U < vlReg))
      io.vrfWrite.addr := vdReg
      io.vrfWrite.data := VecInit((0 until VLEN_ELEMS).map(i => io.memRespData(i)))
    }
    activeValidReg := false.B
    memWaitReg := false.B
    done := true.B
  }.elsewhen(macCompleteNow) {
    io.vrfWrite.en := VecInit((0 until VLEN_ELEMS).map(i => i.U < vlReg))
    io.vrfWrite.addr := vdReg
    io.vrfWrite.data := VecInit((0 until VLEN_ELEMS).map(i => macUnits(i).io.p))
    activeValidReg := false.B
    macWaitReg := false.B
    done := true.B
  }.elsewhen(activeValidReg && !memWaitReg && !macWaitReg) {
    switch(opReg) {
      is(VEC_SETVL) {
        vlReg := Mux(baseReg > VLEN_ELEMS.U, VLEN_ELEMS.U, baseReg)
        scalarWe := rdReg =/= 0.U
        scalarAddr := rdReg
        scalarData := Mux(baseReg > VLEN_ELEMS.U, VLEN_ELEMS.U, baseReg)
      }
    }
    activeValidReg := false.B
    done := true.B
  }

  when(io.cmd_valid && io.cmd_ready) {
    opReg := io.cmd.op
    baseReg := io.cmd.rs1_data
    rdReg := io.cmd.rd
    vdReg := io.cmd.vd
    vs1Reg := io.cmd.vs1
    vs2Reg := io.cmd.vs2
    activeValidReg := true.B
    memWaitReg := isMemOp(io.cmd.op)
    macWaitReg := isMacOp(io.cmd.op)
  }
}
