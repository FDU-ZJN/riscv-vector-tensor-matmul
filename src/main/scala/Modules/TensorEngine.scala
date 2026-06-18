package Modules

import chisel3._
import chisel3.util._
import Config.Config._
import Hardcode.Hardcode._

class TensorEngine extends Module {
  private val tileElems = TENSOR_DIM * TENSOR_DIM
  private val beatWidth = math.max(1, log2Ceil(TENSOR_MEM_BEATS))
  private val cycleWidth = log2Ceil(3 * TENSOR_DIM - 2)
  private val lastSystolicCycle = 3 * TENSOR_DIM - 3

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
  val requestPendingReg = RegInit(false.B)
  val responsePendingReg = RegInit(false.B)
  val systolicCycleReg = RegInit(0.U(cycleWidth.W))

  val reqAddrReg = Reg(Vec(VMAC_LANES, UInt(DATA_ADDR_BUS_WIDTH.W)))
  val reqWdataReg = Reg(Vec(VMAC_LANES, UInt(DATA_BUS_WIDTH.W)))
  val reqWmaskReg = Reg(Vec(VMAC_LANES, UInt(BYTE_SEL_BUS_WIDTH.W)))
  val respAddrReg = Reg(Vec(VMAC_LANES, UInt(DATA_ADDR_BUS_WIDTH.W)))

  val tensorA = RegInit(VecInit(Seq.fill(tileElems)(0.S(8.W))))
  val tensorB = RegInit(VecInit(Seq.fill(tileElems)(0.S(8.W))))
  val tensorC = RegInit(VecInit(Seq.fill(tileElems)(0.S(REG_BUS_WIDTH.W))))
  val aPipe = RegInit(VecInit(Seq.fill(tileElems)(0.S(8.W))))
  val bPipe = RegInit(VecInit(Seq.fill(tileElems)(0.S(8.W))))
  val accPipe = RegInit(VecInit(Seq.fill(tileElems)(0.S(REG_BUS_WIDTH.W))))

  val isMemOp = opReg === TENSOR_LOAD || opReg === TENSOR_STORE
  val responseComplete = responsePendingReg && io.memRespValid.asUInt.andR

  io.cmd.ready := !activeReg
  io.memReqValid := requestPendingReg
  io.memReqAddr := reqAddrReg
  io.memReqWdata := reqWdataReg
  io.memReqWmask := reqWmaskReg
  io.memReqLaneEn := VecInit(Seq.fill(VMAC_LANES)(requestPendingReg))
  io.memReqWen := opReg === TENSOR_STORE
  io.memRespAddr := respAddrReg
  io.memRespLaneEn := VecInit(Seq.fill(VMAC_LANES)(responsePendingReg))
  io.busy := activeReg
  io.memBusy := activeReg && isMemOp
  io.done := false.B

  when(requestPendingReg && io.memReqReady) {
    requestPendingReg := false.B
    responsePendingReg := true.B
  }

  when(responseComplete) {
    responsePendingReg := false.B

    when(opReg === TENSOR_LOAD) {
      for (lane <- 0 until VMAC_LANES) {
        val index = beatReg * VMAC_LANES.U + lane.U
        when(slotReg === 0.U) {
          tensorA(index) := io.memRespData(lane)(7, 0).asSInt
        }.elsewhen(slotReg === 1.U) {
          tensorB(index) := io.memRespData(lane)(7, 0).asSInt
        }.otherwise {
          tensorC(index) := io.memRespData(lane).asSInt
        }
      }
    }

    when(beatReg === (TENSOR_MEM_BEATS - 1).U) {
      activeReg := false.B
      io.done := true.B
    }.otherwise {
      beatReg := beatReg + 1.U
      requestPendingReg := true.B
      for (lane <- 0 until VMAC_LANES) {
        val nextIndex = VMAC_LANES + lane
        reqAddrReg(lane) := baseReg + (nextIndex * 4).U
        respAddrReg(lane) := baseReg + (nextIndex * 4).U
        reqWdataReg(lane) := tensorC(nextIndex).asUInt
        reqWmaskReg(lane) := "b1111".U
      }
    }
  }

  when(activeReg && opReg === TENSOR_MMA) {
    val nextA = Wire(Vec(tileElems, SInt(8.W)))
    val nextB = Wire(Vec(tileElems, SInt(8.W)))
    val nextAcc = Wire(Vec(tileElems, SInt(REG_BUS_WIDTH.W)))

    for (row <- 0 until TENSOR_DIM) {
      for (col <- 0 until TENSOR_DIM) {
        val index = row * TENSOR_DIM + col
        val aIn = if (col == 0) {
          val k = systolicCycleReg - row.U
          Mux(systolicCycleReg >= row.U && systolicCycleReg < (row + TENSOR_DIM).U,
            tensorA((row * TENSOR_DIM).U + k), 0.S(8.W))
        } else {
          aPipe(index - 1)
        }
        val bIn = if (row == 0) {
          val k = systolicCycleReg - col.U
          Mux(systolicCycleReg >= col.U && systolicCycleReg < (col + TENSOR_DIM).U,
            tensorB((k << log2Ceil(TENSOR_DIM)) + col.U), 0.S(8.W))
        } else {
          bPipe(index - TENSOR_DIM)
        }
        val product = aIn * bIn

        nextA(index) := aIn
        nextB(index) := bIn
        nextAcc(index) := accPipe(index) + product
      }
    }

    aPipe := nextA
    bPipe := nextB
    accPipe := nextAcc

    when(systolicCycleReg === lastSystolicCycle.U) {
      tensorC := nextAcc
      activeReg := false.B
      io.done := true.B
    }.otherwise {
      systolicCycleReg := systolicCycleReg + 1.U
    }
  }

  when(io.cmd.fire) {
    activeReg := true.B
    opReg := io.cmd.bits.op
    slotReg := io.cmd.bits.slot
    baseReg := io.cmd.bits.base
    beatReg := 0.U

    when(io.cmd.bits.op === TENSOR_LOAD || io.cmd.bits.op === TENSOR_STORE) {
      requestPendingReg := true.B
      responsePendingReg := false.B
      for (lane <- 0 until VMAC_LANES) {
        reqAddrReg(lane) := io.cmd.bits.base + (lane * 4).U
        respAddrReg(lane) := io.cmd.bits.base + (lane * 4).U
        reqWdataReg(lane) := tensorC(lane).asUInt
        reqWmaskReg(lane) := "b1111".U
      }
    }.elsewhen(io.cmd.bits.op === TENSOR_MMA) {
      requestPendingReg := false.B
      responsePendingReg := false.B
      systolicCycleReg := 0.U
      for (index <- 0 until tileElems) {
        aPipe(index) := 0.S
        bPipe(index) := 0.S
        accPipe(index) := tensorC(index)
      }
    }.otherwise {
      activeReg := false.B
      io.done := true.B
    }
  }
}
