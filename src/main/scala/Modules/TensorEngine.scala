package Modules

import chisel3._
import chisel3.util._
import Config.Config._
import Hardcode.Hardcode._

class TensorStreamingMac extends Module {
  val io = IO(new Bundle {
    val a = Input(UInt(REG_BUS_WIDTH.W))
    val b = Input(UInt(REG_BUS_WIDTH.W))
    val c = Input(UInt(REG_BUS_WIDTH.W))
    val p = Output(UInt(REG_BUS_WIDTH.W))
  })

  val aS0 = RegNext(io.a)
  val bS0 = RegNext(io.b)
  val cS0 = RegNext(io.c)
  val cS1 = RegNext(cS0)
  val imac = Module(new IMAC)

  imac.io.clock := clock
  imac.io.a := aS0
  imac.io.b := bS0
  imac.io.c := cS1
  io.p := imac.io.p
}

class TensorEngine extends Module {
  private val tileDim = TENSOR_DIM
  private val matrixDim = TENSOR_MATRIX_DIM
  private val tileElems = tileDim * tileDim
  private val matrixElems = matrixDim * matrixDim
  private val outputTileCount = (matrixDim / tileDim) * (matrixDim / tileDim)
  private val contextCount = outputTileCount
  private val kStepsPerTile = matrixDim
  private val totalMmaOps = outputTileCount * kStepsPerTile
  private val beatWidth = math.max(1, log2Ceil(TENSOR_MEM_BEATS))
  private val tensorMacLatency = VEC_MAC_IP_LATENCY + 1
  private val mmaIssueWidth = math.max(1, log2Ceil(totalMmaOps + 1))
  private val quadrantWidth = math.max(1, log2Ceil(outputTileCount))

  val io = IO(new Bundle {
    val cmd = Flipped(Decoupled(new id2tensorBits))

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

    val busy = Output(Bool())
    val memBusy = Output(Bool())
    val done = Output(Bool())
  })

  val activeReg = RegInit(false.B)
  val opReg = RegInit(TENSOR_NONE)
  val slotReg = RegInit(0.U(2.W))
  val baseReg = RegInit(0.U(DATA_ADDR_BUS_WIDTH.W))
  val beatReg = RegInit(0.U(beatWidth.W))
  val loadRespValidPipe = RegInit(false.B)
  val loadRespBeatPipe = RegInit(0.U(beatWidth.W))
  val mmaLaunchCountReg = RegInit(0.U(mmaIssueWidth.W))
  val mmaRetireCountReg = RegInit(0.U(mmaIssueWidth.W))
  val mmaFinalizeReg = RegInit(false.B)

  val matrixA = RegInit(VecInit(Seq.fill(matrixElems)(0.S(8.W))))
  val matrixB = RegInit(VecInit(Seq.fill(matrixElems)(0.S(8.W))))
  val matrixC = RegInit(VecInit(Seq.fill(matrixElems)(0.U(REG_BUS_WIDTH.W))))
  val contextAccums = RegInit(VecInit(Seq.fill(contextCount)(VecInit(Seq.fill(tileElems)(0.U(REG_BUS_WIDTH.W))))))
  val mmaValidPipe = RegInit(VecInit(Seq.fill(tensorMacLatency)(false.B)))
  val mmaQuadrantPipe = RegInit(VecInit(Seq.fill(tensorMacLatency)(0.U(quadrantWidth.W))))
  val macUnits = Seq.fill(tileElems)(Module(new TensorStreamingMac))

  def matrixIndex(row: UInt, col: UInt): UInt = (row << log2Ceil(matrixDim)) + col

  val isMemOp = opReg === TENSOR_LOAD || opReg === TENSOR_STORE
  val isLoadOp = opReg === TENSOR_LOAD
  val isStoreOp = opReg === TENSOR_STORE
  val memBeatActive = activeReg && isMemOp && beatReg < TENSOR_MEM_BEATS.U
  val memReqFire = io.memReqValid && io.memReqReady
  val beatBaseIndex = beatReg << log2Ceil(VMAC_LANES)
  val loadRespComplete = loadRespValidPipe && io.memRespValid.asUInt.andR
  val respBeatBaseIndex = loadRespBeatPipe << log2Ceil(VMAC_LANES)
  val mmaActive = activeReg && opReg === TENSOR_MMA
  val mmaCanLaunch = mmaActive && mmaLaunchCountReg < totalMmaOps.U
  val issueQuadrant = mmaLaunchCountReg(1, 0)
  val issuePhase = mmaLaunchCountReg >> 2
  val issueTileBaseRow = Mux(issueQuadrant(1), tileDim.U, 0.U)
  val issueTileBaseCol = Mux(issueQuadrant(0), tileDim.U, 0.U)
  val issueKBase = Mux(issuePhase(2), tileDim.U, 0.U)
  val issueKLocal = issuePhase(1, 0)
  val mmaRetire = mmaActive && mmaValidPipe.last
  val retireQuadrant = mmaQuadrantPipe.last
  val issueContextAccum = Wire(Vec(tileElems, UInt(REG_BUS_WIDTH.W)))

  for (index <- 0 until tileElems) {
    issueContextAccum(index) := Mux1H((0 until contextCount).map(context =>
      (issueQuadrant === context.U) -> contextAccums(context)(index)))
  }

  for (index <- 0 until tileElems) {
    val row = index / tileDim
    val col = index % tileDim
    val aRow = issueTileBaseRow + row.U
    val aCol = issueKBase + issueKLocal
    val bRow = issueKBase + issueKLocal
    val bCol = issueTileBaseCol + col.U
    macUnits(index).io.a := matrixA(matrixIndex(aRow, aCol))(7, 0).asUInt.pad(REG_BUS_WIDTH)
    macUnits(index).io.b := matrixB(matrixIndex(bRow, bCol))(7, 0).asUInt.pad(REG_BUS_WIDTH)
    macUnits(index).io.c := issueContextAccum(index)
  }

  io.cmd.ready := !activeReg
  io.memReqValid := memBeatActive
  io.memReqAddr := VecInit((0 until VMAC_LANES).map(lane =>
    baseReg + ((beatBaseIndex + lane.U) << 2).pad(DATA_ADDR_BUS_WIDTH)))
  io.memReqWdata := VecInit((0 until VMAC_LANES).map(lane =>
    matrixC(beatBaseIndex + lane.U)))
  io.memReqWmask := VecInit((0 until VMAC_LANES).map(_ => "b1111".U(BYTE_SEL_BUS_WIDTH.W)))
  io.memReqLaneEn := VecInit(Seq.fill(VMAC_LANES)(memBeatActive))
  io.memReqWen := isStoreOp
  io.memRespAddr := VecInit((0 until VMAC_LANES).map(lane =>
    baseReg + ((respBeatBaseIndex + lane.U) << 2).pad(DATA_ADDR_BUS_WIDTH)))
  io.memRespLaneEn := VecInit(Seq.fill(VMAC_LANES)(loadRespValidPipe))
  io.busy := activeReg
  io.memBusy := activeReg && isMemOp
  io.done := false.B

  loadRespValidPipe := memReqFire && isLoadOp
  when(memReqFire && isLoadOp) {
    loadRespBeatPipe := beatReg
  }

  if (tensorMacLatency > 1) {
    for (stage <- tensorMacLatency - 1 to 1 by -1) {
      mmaValidPipe(stage) := mmaValidPipe(stage - 1)
      mmaQuadrantPipe(stage) := mmaQuadrantPipe(stage - 1)
    }
  }
  mmaValidPipe(0) := mmaCanLaunch
  mmaQuadrantPipe(0) := issueQuadrant

  when(memReqFire) {
    when(isStoreOp && beatReg === (TENSOR_MEM_BEATS - 1).U) {
      activeReg := false.B
      io.done := true.B
    }
    beatReg := beatReg + 1.U
  }

  when(mmaFinalizeReg) {
    for (index <- 0 until tileElems) {
      val row = index / tileDim
      val col = index % tileDim
      matrixC(row * matrixDim + col) := contextAccums(0)(index)
      matrixC(row * matrixDim + (col + tileDim)) := contextAccums(1)(index)
      matrixC((row + tileDim) * matrixDim + col) := contextAccums(2)(index)
      matrixC((row + tileDim) * matrixDim + (col + tileDim)) := contextAccums(3)(index)
    }
    mmaFinalizeReg := false.B
    activeReg := false.B
    io.done := true.B
  }

  when(loadRespComplete) {
    for (lane <- 0 until VMAC_LANES) {
      val index = respBeatBaseIndex + lane.U
      when(slotReg === 0.U) {
        matrixA(index) := io.memRespData(lane)(7, 0).asSInt
      }.elsewhen(slotReg === 1.U) {
        matrixB(index) := io.memRespData(lane)(7, 0).asSInt
      }.otherwise {
        matrixC(index) := io.memRespData(lane)
      }
    }

    when(loadRespBeatPipe === (TENSOR_MEM_BEATS - 1).U) {
      activeReg := false.B
      io.done := true.B
    }
  }

  when(mmaCanLaunch) {
    mmaLaunchCountReg := mmaLaunchCountReg + 1.U
  }

  when(mmaRetire) {
    for (index <- 0 until tileElems) {
      contextAccums(retireQuadrant)(index) := macUnits(index).io.p
    }
    when(mmaRetireCountReg === (totalMmaOps - 1).U) {
      mmaFinalizeReg := true.B
    }.otherwise {
      mmaRetireCountReg := mmaRetireCountReg + 1.U
    }
  }

  when(io.cmd.fire) {
    activeReg := true.B
    opReg := io.cmd.bits.op
    slotReg := io.cmd.bits.slot
    baseReg := io.cmd.bits.base
    beatReg := 0.U

    when(io.cmd.bits.op === TENSOR_LOAD || io.cmd.bits.op === TENSOR_STORE) {
      loadRespValidPipe := false.B
    }.elsewhen(io.cmd.bits.op === TENSOR_MMA) {
      loadRespValidPipe := false.B
      mmaLaunchCountReg := 0.U
      mmaRetireCountReg := 0.U
      mmaFinalizeReg := false.B
      for (index <- 0 until tileElems) {
        val row = index / tileDim
        val col = index % tileDim
        contextAccums(0)(index) := matrixC(row * matrixDim + col)
        contextAccums(1)(index) := matrixC(row * matrixDim + (col + tileDim))
        contextAccums(2)(index) := matrixC((row + tileDim) * matrixDim + col)
        contextAccums(3)(index) := matrixC((row + tileDim) * matrixDim + (col + tileDim))
      }
    }.otherwise {
      activeReg := false.B
      io.done := true.B
    }
  }
}
