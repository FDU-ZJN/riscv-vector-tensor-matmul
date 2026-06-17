package Modules

import chisel3._
import chisel3.util._
import Config.Config._
import Hardcode.Hardcode._

class VectorEngine extends Module {
  val io = IO(new Bundle {
    val start = Input(Bool())
    val cmd = Input(new id2vecBits)

    val vrfRead1 = new vecReadPort
    val vrfRead2 = new vecReadPort
    val vrfWrite = new vecWritePort

    val memAddr = Output(UInt(DATA_ADDR_BUS_WIDTH.W))
    val memWdata = Output(UInt(DATA_BUS_WIDTH.W))
    val memWmask = Output(UInt(BYTE_SEL_BUS_WIDTH.W))
    val memEn = Output(Bool())
    val memWen = Output(Bool())
    val memRdata = Input(UInt(DATA_BUS_WIDTH.W))
    val memValid = Input(Bool())
    val memVecAddr = Output(UInt(DATA_ADDR_BUS_WIDTH.W))
    val memVecWdata = Output(Vec(VMAC_LANES, UInt(DATA_BUS_WIDTH.W)))
    val memVecWmask = Output(Vec(VMAC_LANES, UInt(BYTE_SEL_BUS_WIDTH.W)))
    val memVecEn = Output(Bool())
    val memVecWen = Output(Bool())
    val memVecRdata = Input(Vec(VMAC_LANES, UInt(DATA_BUS_WIDTH.W)))
    val memVecValid = Input(Bool())

    val scalarWrite = new vec2regBits
    val busy = Output(Bool())
    val done = Output(Bool())
    val vl = Output(UInt(REG_BUS_WIDTH.W))
  })

  val sIdle :: sExec :: sMulWrite :: sFinish :: Nil = Enum(4)
  val state = RegInit(sIdle)

  val opReg = RegInit(VEC_NONE)
  val baseReg = RegInit(0.U(REG_BUS_WIDTH.W))
  val rdReg = RegInit(0.U(REG_ADDR_BUS_WIDTH.W))
  val vdReg = RegInit(0.U(VREG_ADDR_BUS_WIDTH.W))
  val vs1Reg = RegInit(0.U(VREG_ADDR_BUS_WIDTH.W))
  val vs2Reg = RegInit(0.U(VREG_ADDR_BUS_WIDTH.W))
  val vlReg = RegInit(0.U(REG_BUS_WIDTH.W))
  val vtypeReg = RegInit(0.U(11.W))
  val accReg = RegInit(0.U(REG_BUS_WIDTH.W))
  val scalarWeReg = RegInit(false.B)
  val scalarAddrReg = RegInit(0.U(REG_ADDR_BUS_WIDTH.W))
  val scalarDataReg = RegInit(0.U(REG_BUS_WIDTH.W))
  val mulOpReg = RegInit(VEC_NONE)

  io.vrfRead1.addr := Mux(opReg === VEC_STORE32 || opReg === VEC_MACCVX, vdReg, vs1Reg)
  io.vrfRead2.addr := vs2Reg
  io.vrfWrite.en := VecInit(Seq.fill(VLEN_ELEMS)(false.B))
  io.vrfWrite.addr := vdReg
  io.vrfWrite.data := VecInit(Seq.fill(VLEN_ELEMS)(0.U(REG_BUS_WIDTH.W)))

  io.memAddr := 0.U
  io.memWdata := 0.U
  io.memWmask := 0.U
  io.memEn := false.B
  io.memWen := false.B
  io.memVecAddr := baseReg
  io.memVecWdata := VecInit((0 until VMAC_LANES).map(i => io.vrfRead1.data(i)))
  io.memVecWmask := VecInit(Seq.fill(VMAC_LANES)("b1111".U(BYTE_SEL_BUS_WIDTH.W)))
  io.memVecEn := false.B
  io.memVecWen := false.B

  io.scalarWrite.we := scalarWeReg
  io.scalarWrite.waddr := scalarAddrReg
  io.scalarWrite.wdata := scalarDataReg
  io.busy := state =/= sIdle
  io.done := state === sFinish
  io.vl := vlReg

  val reqVl = Mux(io.cmd.rs1_data > VLEN_ELEMS.U, VLEN_ELEMS.U, io.cmd.rs1_data)
  val laneActive = VecInit((0 until VLEN_ELEMS).map(i => i.U < vlReg))

  when(io.start) {
    opReg := io.cmd.op
    baseReg := io.cmd.rs1_data
    rdReg := io.cmd.rd
    vdReg := io.cmd.vd
    vs1Reg := io.cmd.vs1
    vs2Reg := io.cmd.vs2
    accReg := 0.U
    scalarWeReg := false.B
    scalarAddrReg := 0.U
    scalarDataReg := 0.U
    mulOpReg := io.cmd.op
    state := sExec
    when(io.cmd.op === VEC_SETVL) {
      vlReg := reqVl
      vtypeReg := io.cmd.inst(30, 20)
      scalarWeReg := io.cmd.rd =/= 0.U
      scalarAddrReg := io.cmd.rd
      scalarDataReg := reqVl
      state := sFinish
    }
  }

  when(state === sExec) {
    switch(opReg) {
      is(VEC_LOAD32) {
        io.memVecEn := true.B
        io.vrfWrite.en := VecInit((0 until VLEN_ELEMS).map(i => io.memVecValid && laneActive(i)))
        io.vrfWrite.addr := vdReg
        io.vrfWrite.data := VecInit((0 until VLEN_ELEMS).map(i => io.memVecRdata(i)))
        when(io.memVecValid) {
          state := sFinish
        }
      }
      is(VEC_STORE32) {
        io.memVecEn := true.B
        io.memVecWen := true.B
        io.memVecWmask := VecInit((0 until VMAC_LANES).map(i => Mux(laneActive(i), "b1111".U(BYTE_SEL_BUS_WIDTH.W), 0.U(BYTE_SEL_BUS_WIDTH.W))))
        when(io.memVecValid) {
          state := sFinish
        }
      }
      is(VEC_ADDVV) {
        io.vrfWrite.en := laneActive
        io.vrfWrite.addr := vdReg
        io.vrfWrite.data := VecInit((0 until VLEN_ELEMS).map(i => io.vrfRead1.data(i) + io.vrfRead2.data(i)))
        state := sFinish
      }
      is(VEC_MULVV) {
        mulOpReg := VEC_MULVV
        state := sMulWrite
      }
      is(VEC_MACCVX) {
        mulOpReg := VEC_MACCVX
        state := sMulWrite
      }
      is(VEC_REDSUM) {
        val sum = io.vrfRead1.data(0) + io.vrfRead2.data.reduce(_ +& _)(REG_BUS_WIDTH - 1, 0)
        io.vrfWrite.en := VecInit(Seq.tabulate(VLEN_ELEMS)(i => (i == 0).B))
        io.vrfWrite.addr := vdReg
        io.vrfWrite.data := VecInit(Seq.tabulate(VLEN_ELEMS)(i => if (i == 0) sum else 0.U))
        state := sFinish
      }
      is(VEC_MV_X_S) {
        scalarWeReg := rdReg =/= 0.U
        scalarAddrReg := rdReg
        scalarDataReg := io.vrfRead2.data(0)
        state := sFinish
      }
    }
  }

  when(state === sMulWrite) {
    io.vrfWrite.en := laneActive
    io.vrfWrite.addr := vdReg
    io.vrfWrite.data := VecInit((0 until VLEN_ELEMS).map(i =>
      Mux(mulOpReg === VEC_MACCVX, io.vrfRead1.data(i) + (baseReg * io.vrfRead2.data(i)), io.vrfRead1.data(i) * io.vrfRead2.data(i))
    ))
    state := sFinish
  }

  when(state === sFinish) {
    state := sIdle
    scalarWeReg := false.B
  }
}
