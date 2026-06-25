package CPU

import chisel3._
import chisel3.util._
import Config.Config._
import Modules._

class CPU extends Module {
  val io = IO(new Bundle {
    val debug_pc_o = Output(UInt(INST_ADDR_BUS_WIDTH.W))
    val debug_inst_o = Output(UInt(INST_BUS_WIDTH.W))
    val debug_iregs_o = Output(Vec(REG_NUM, UInt(REG_BUS_WIDTH.W)))
    val wreg_o = Output(Bool())
  })

  val pcReg = Module(new PC_REG(0x80000000L))
  val irom = Module(new IROMWrap)
  val id = Module(new ID)
  val regfile = Module(new RegFile)
  val ex = Module(new EX)
  val mem = Module(new MEM)
  val dram = Module(new DRAMWrap)
  val fetchPredictor = Module(new BranchPredictor)
  val vecRegfileOpt = if (ENABLE_VECTOR) Some(Module(new VectorRegFile)) else None
  val vecEngineOpt = if (ENABLE_VECTOR) Some(Module(new VectorEngine)) else None
  val tensorEngine = Module(new TensorEngine)
  val csr = Module(new CSR)
  val wb = Module(new WB)
  val ebreak = Module(new Ebreak)
  val issueArbiter = Module(new IssueArbiter)
  val vectorScoreboardOpt = if (ENABLE_VECTOR) Some(Module(new VectorScoreboard)) else None
  val idExPipe = Module(new PipelineRegister(new id2exBits))
  val exMemPipe = Module(new PipelineRegister(new ex2memBits))
  val memWbPipe = Module(new PipelineRegister(new mem2wbBits))
  val vectorIssueQueueOpt = if (ENABLE_VECTOR) Some(Module(new PipelineRegister(new id2vecBits))) else None
  val tensorIssueQueue = Module(new PipelineRegister(new id2tensorBits))

  val fetchPtrWidth = log2Ceil(FETCH_QUEUE_DEPTH)
  val fetchCountWidth = log2Ceil(FETCH_QUEUE_DEPTH + 1)
  val fetchEpochReg = RegInit(false.B)
  val fetchReqValidPipe = RegInit(VecInit(Seq.fill(FETCH_PIPE_STAGES)(false.B)))
  val fetchReqEpochPipe = RegInit(VecInit(Seq.fill(FETCH_PIPE_STAGES)(false.B)))
  val fetchHeadReg = RegInit(0.U(fetchPtrWidth.W))
  val fetchTailReg = RegInit(0.U(fetchPtrWidth.W))
  val fetchCountReg = RegInit(0.U(fetchCountWidth.W))
  val fetchQueuePc = Reg(Vec(FETCH_QUEUE_DEPTH, UInt(INST_ADDR_BUS_WIDTH.W)))
  val fetchQueueInst = Reg(Vec(FETCH_QUEUE_DEPTH, UInt(INST_BUS_WIDTH.W)))
  val fetchQueuePredTaken = RegInit(VecInit(Seq.fill(FETCH_QUEUE_DEPTH)(false.B)))
  val vecExecValidReg = RegInit(false.B)
  val vecExecCmdReg = Reg(new id2vecBits)
  val scalarVectorHazard = Wire(Bool())
  val scalarMemReqValid = Wire(Bool())
  val scalarMemBusy = Wire(Bool())
  val scalarMemReqGranted = Wire(Bool())
  val scalarMemBank = Wire(UInt(3.W))
  val vectorMemReqValid = Wire(Bool())
  val vectorMemGranted = Wire(Bool())
  val vectorMemLaneHit = Wire(Vec(VMAC_LANES, Vec(VMAC_LANES, Bool())))
  val vectorMemBankHit = Wire(Vec(VMAC_LANES, Bool()))
  val tensorMemReqValid = Wire(Bool())
  val tensorMemGranted = Wire(Bool())
  val tensorMemLaneHit = Wire(Vec(VMAC_LANES, Vec(VMAC_LANES, Bool())))
  val tensorMemBankHit = Wire(Vec(VMAC_LANES, Bool()))
  val fetchQueueValid = fetchCountReg =/= 0.U
  val fetchQueuePcOut = fetchQueuePc(fetchHeadReg)
  val fetchQueueInstOut = fetchQueueInst(fetchHeadReg)
  val fetchQueueIsEbreak = fetchQueueValid && fetchQueueInstOut === "h00100073".U
  val vectorBusy = WireDefault(false.B)
  val vectorMemBusy = WireDefault(false.B)
  val vectorQueueValid = WireDefault(false.B)
  val vectorQueueOp = WireDefault(Hardcode.Hardcode.VEC_NONE)
  val vectorDecodedHazard = WireDefault(false.B)
  val vectorScalarBusy = WireDefault(VecInit(Seq.fill(REG_NUM)(false.B)))
  val vectorMemReqReadyWire = WireDefault(false.B)
  val vectorMemReqValidWire = WireDefault(false.B)
  val vectorMemReqWenWire = WireDefault(false.B)
  val vectorMemReqAddrWire = WireDefault(VecInit(Seq.fill(VMAC_LANES)(0.U(DATA_ADDR_BUS_WIDTH.W))))
  val vectorMemReqWdataWire = WireDefault(VecInit(Seq.fill(VMAC_LANES)(0.U(DATA_BUS_WIDTH.W))))
  val vectorMemReqWmaskWire = WireDefault(VecInit(Seq.fill(VMAC_LANES)(0.U(BYTE_SEL_BUS_WIDTH.W))))
  val vectorMemReqLaneEnWire = WireDefault(VecInit(Seq.fill(VMAC_LANES)(false.B)))
  val vectorMemRespAddrWire = WireDefault(VecInit(Seq.fill(VMAC_LANES)(0.U(DATA_ADDR_BUS_WIDTH.W))))
  val vectorMemRespDataWire = WireDefault(VecInit(Seq.fill(VMAC_LANES)(0.U(DATA_BUS_WIDTH.W))))
  val vectorMemRespValidWire = WireDefault(VecInit(Seq.fill(VMAC_LANES)(false.B)))
  val vectorMemRespLaneEnWire = WireDefault(VecInit(Seq.fill(VMAC_LANES)(false.B)))
  val vectorScalarWriteWe = WireDefault(false.B)
  val terminalBarrierHazard = fetchQueueIsEbreak &&
    (vectorBusy || vectorMemBusy || tensorEngine.io.busy || tensorEngine.io.memBusy ||
      vectorQueueValid || tensorIssueQueue.io.downstream.valid)

  irom.io.clock := clock

  id.io.rom2id.pc := Mux(fetchQueueValid, fetchQueuePcOut, 0.U)
  id.io.rom2id.inst := Mux(fetchQueueValid, fetchQueueInstOut, 0.U)
  id.io.br_taken := ex.io.ex2pc.br_taken
  id.io.predTaken := Mux(fetchQueueValid, fetchQueuePredTaken(fetchHeadReg), false.B)
  id.io.vectorHazard := vectorDecodedHazard
  id.io.tensorHazard := tensorEngine.io.busy || tensorIssueQueue.io.downstream.valid ||
    ((id.io.tensorIssue.bits.op === Hardcode.Hardcode.TENSOR_LOAD ||
      id.io.tensorIssue.bits.op === Hardcode.Hardcode.TENSOR_STORE) &&
      vectorScalarBusy(id.io.id2reg.reg1_addr))
  id.io.scalarHazard := scalarVectorHazard

  regfile.io.id2reg <> id.io.id2reg
  regfile.io.vec2reg.we := false.B
  regfile.io.vec2reg.waddr := 0.U
  regfile.io.vec2reg.wdata := 0.U
  for {
    vecRegfile <- vecRegfileOpt
    vecEngine <- vecEngineOpt
  } {
    regfile.io.vec2reg <> vecEngine.io.scalarWrite
    vecRegfile.io.read1 <> vecEngine.io.vrfRead1
    vecRegfile.io.read2 <> vecEngine.io.vrfRead2
    vecRegfile.io.write <> vecEngine.io.vrfWrite
    vectorBusy := vecEngine.io.busy
    vectorMemBusy := vecEngine.io.memBusy
    vectorMemReqValidWire := vecEngine.io.memReqValid
    vectorMemReqWenWire := vecEngine.io.memReqWen
    vectorMemReqAddrWire := vecEngine.io.memReqAddr
    vectorMemReqWdataWire := vecEngine.io.memReqWdata
    vectorMemReqWmaskWire := vecEngine.io.memReqWmask
    vectorMemReqLaneEnWire := vecEngine.io.memReqLaneEn
    vectorMemRespAddrWire := vecEngine.io.memRespAddr
    vectorMemRespLaneEnWire := vecEngine.io.memRespLaneEn
    vecEngine.io.memReqReady := vectorMemReqReadyWire
    vecEngine.io.memRespData := vectorMemRespDataWire
    vecEngine.io.memRespValid := vectorMemRespValidWire
    vectorScalarWriteWe := vecEngine.io.scalarWrite.we
  }

  issueArbiter.io.scalarIssue <> id.io.scalarIssue
  issueArbiter.io.vectorIssue <> id.io.vectorIssue
  issueArbiter.io.tensorIssue <> id.io.tensorIssue

  ex.io.upstream <> idExPipe.io.downstream
  ex.io.ex2id <> id.io.ex2id

  mem.io.upstream <> exMemPipe.io.downstream
  mem.io.mem2id <> id.io.mem2id

  vectorScoreboardOpt.foreach { vectorScoreboard =>
    val vectorIssueQueue = vectorIssueQueueOpt.get
    val vecEngine = vecEngineOpt.get
    vectorScoreboard.io.queryValid := fetchQueueValid && id.io.vectorDecoded && !ex.io.ex2pc.br_taken
    vectorScoreboard.io.queryCmd := id.io.vectorIssue.bits
    vectorScoreboard.io.issueFire := vectorIssueQueue.io.upstream.fire
    vectorScoreboard.io.issueCmd := issueArbiter.io.vectorSink.bits
    vectorScoreboard.io.cancel := ex.io.ex2pc.br_taken && vectorIssueQueue.io.downstream.valid
    vectorScoreboard.io.cancelCmd := vectorIssueQueue.io.downstream.bits
    vectorScoreboard.io.complete := vecEngine.io.done && vecExecValidReg
    vectorScoreboard.io.completeCmd := vecExecCmdReg
    vectorDecodedHazard := vectorScoreboard.io.queryHazard
    vectorScalarBusy := vectorScoreboard.io.scalarBusy
  }

  val scalarReg1Hazard = id.io.id2reg.reg1_read && vectorScalarBusy(id.io.id2reg.reg1_addr)
  val scalarReg2Hazard = id.io.id2reg.reg2_read && vectorScalarBusy(id.io.id2reg.reg2_addr)
  val scalarWawHazard = id.io.scalarIssue.bits.wreg && id.io.scalarIssue.bits.wd =/= 0.U && vectorScalarBusy(id.io.scalarIssue.bits.wd)
  val vectorMemOrderingHazard = id.io.scalarMemDecoded &&
    (vectorMemBusy ||
      (vectorQueueValid &&
        (vectorQueueOp === Hardcode.Hardcode.VEC_LOAD32 ||
         vectorQueueOp === Hardcode.Hardcode.VEC_STORE32)) ||
      tensorEngine.io.memBusy ||
      (tensorIssueQueue.io.downstream.valid &&
        (tensorIssueQueue.io.downstream.bits.op === Hardcode.Hardcode.TENSOR_LOAD ||
         tensorIssueQueue.io.downstream.bits.op === Hardcode.Hardcode.TENSOR_STORE)))
  scalarVectorHazard := fetchQueueValid && !id.io.vectorDecoded && !id.io.tensorDecoded &&
    (scalarReg1Hazard || scalarReg2Hazard || scalarWawHazard || vectorMemOrderingHazard || terminalBarrierHazard)

  issueArbiter.io.scalarSink.ready := idExPipe.io.upstream.ready && !ex.io.ex2pc.br_taken
  issueArbiter.io.vectorSink.ready := vectorIssueQueueOpt.map(_.io.upstream.ready).getOrElse(false.B) && !ex.io.ex2pc.br_taken
  issueArbiter.io.tensorSink.ready := tensorIssueQueue.io.upstream.ready && !ex.io.ex2pc.br_taken

  val issueFire = idExPipe.io.upstream.fire ||
    issueArbiter.io.vectorSink.fire ||
    issueArbiter.io.tensorSink.fire
  val fetchConsume = fetchQueueValid && issueFire && !ex.io.ex2pc.br_taken
  val fetchInflightCount = PopCount(fetchReqValidPipe)
  val fetchRespValid = fetchReqValidPipe(FETCH_PIPE_STAGES - 1) &&
    (fetchReqEpochPipe(FETCH_PIPE_STAGES - 1) === fetchEpochReg)
  val fetchRespFire = irom.io.valid && fetchRespValid
  fetchPredictor.io.pc := irom.io.resp_addr
  fetchPredictor.io.inst := irom.io.inst
  fetchPredictor.io.valid := fetchRespFire
  val fetchPredRedirect = fetchRespFire && fetchPredictor.io.predTaken
  val fetchReqReady = (fetchCountReg + fetchInflightCount) < FETCH_QUEUE_DEPTH.U
  val fetchReqFire = pcReg.io.req.fire

  pcReg.io.ex2pc <> ex.io.ex2pc
  pcReg.io.pred_taken := fetchPredRedirect
  pcReg.io.pred_addr := fetchPredictor.io.predTarget
  pcReg.io.req.ready := fetchReqReady

  irom.io.addr := pcReg.io.req.bits
  irom.io.en := fetchReqFire

  when(ex.io.ex2pc.br_taken) {
    fetchEpochReg := !fetchEpochReg
    fetchHeadReg := 0.U
    fetchTailReg := 0.U
    fetchCountReg := 0.U
    fetchReqValidPipe.foreach(_ := false.B)
    fetchReqEpochPipe.foreach(_ := false.B)
  }.elsewhen(fetchPredRedirect) {
    fetchEpochReg := !fetchEpochReg
    fetchReqValidPipe.foreach(_ := false.B)
    fetchReqEpochPipe.foreach(_ := false.B)
    fetchQueuePc(fetchTailReg) := irom.io.resp_addr
    fetchQueueInst(fetchTailReg) := irom.io.inst
    fetchQueuePredTaken(fetchTailReg) := true.B
    when(fetchConsume) {
      fetchHeadReg := fetchHeadReg + 1.U
      fetchTailReg := fetchTailReg + 1.U
    }.otherwise {
      fetchTailReg := fetchTailReg + 1.U
      fetchCountReg := fetchCountReg + 1.U
    }
  }.otherwise {
    if (FETCH_PIPE_STAGES > 1) {
      for (stage <- (FETCH_PIPE_STAGES - 1) to 1 by -1) {
        fetchReqValidPipe(stage) := fetchReqValidPipe(stage - 1)
        fetchReqEpochPipe(stage) := fetchReqEpochPipe(stage - 1)
      }
    }
    fetchReqValidPipe(0) := fetchReqFire
    fetchReqEpochPipe(0) := fetchEpochReg

    when(fetchConsume && !fetchRespFire) {
      fetchHeadReg := fetchHeadReg + 1.U
      fetchCountReg := fetchCountReg - 1.U
    }.elsewhen(!fetchConsume && fetchRespFire) {
      fetchQueuePc(fetchTailReg) := irom.io.resp_addr
      fetchQueueInst(fetchTailReg) := irom.io.inst
      fetchQueuePredTaken(fetchTailReg) := false.B
      fetchTailReg := fetchTailReg + 1.U
      fetchCountReg := fetchCountReg + 1.U
    }.elsewhen(fetchConsume && fetchRespFire) {
      fetchQueuePc(fetchTailReg) := irom.io.resp_addr
      fetchQueueInst(fetchTailReg) := irom.io.inst
      fetchQueuePredTaken(fetchTailReg) := false.B
      fetchHeadReg := fetchHeadReg + 1.U
      fetchTailReg := fetchTailReg + 1.U
    }
  }

  idExPipe.io.flush := false.B
  exMemPipe.io.flush := false.B
  memWbPipe.io.flush := false.B
  vectorIssueQueueOpt.foreach(_.io.flush := ex.io.ex2pc.br_taken)
  tensorIssueQueue.io.flush := ex.io.ex2pc.br_taken

  idExPipe.io.upstream.valid := fetchQueueValid && issueArbiter.io.scalarSink.valid && !ex.io.ex2pc.br_taken
  idExPipe.io.upstream.bits := issueArbiter.io.scalarSink.bits

  exMemPipe.io.upstream <> ex.io.downstream
  memWbPipe.io.upstream <> mem.io.downstream
  vectorIssueQueueOpt.foreach { vectorIssueQueue =>
    vectorIssueQueue.io.upstream.valid := fetchQueueValid && issueArbiter.io.vectorSink.valid && !ex.io.ex2pc.br_taken
    vectorIssueQueue.io.upstream.bits := issueArbiter.io.vectorSink.bits
    vectorIssueQueue.io.downstream.ready := vecEngineOpt.get.io.cmd_ready && !ex.io.ex2pc.br_taken
    vecEngineOpt.get.io.cmd_valid := vectorIssueQueue.io.downstream.valid && !ex.io.ex2pc.br_taken
    vecEngineOpt.get.io.cmd := vectorIssueQueue.io.downstream.bits
    vectorQueueValid := vectorIssueQueue.io.downstream.valid
    vectorQueueOp := vectorIssueQueue.io.downstream.bits.op
  }
  tensorIssueQueue.io.upstream.valid := fetchQueueValid && issueArbiter.io.tensorSink.valid && !ex.io.ex2pc.br_taken
  tensorIssueQueue.io.upstream.bits := issueArbiter.io.tensorSink.bits

  tensorEngine.io.cmd.valid := tensorIssueQueue.io.downstream.valid && !ex.io.ex2pc.br_taken
  tensorEngine.io.cmd.bits := tensorIssueQueue.io.downstream.bits
  tensorIssueQueue.io.downstream.ready := tensorEngine.io.cmd.ready && !ex.io.ex2pc.br_taken

  vecEngineOpt.foreach { vecEngine =>
    val vectorIssueQueue = vectorIssueQueueOpt.get
    when(vectorIssueQueue.io.downstream.fire) {
      vecExecValidReg := true.B
      vecExecCmdReg := vectorIssueQueue.io.downstream.bits
    }.elsewhen(vecEngine.io.done) {
      vecExecValidReg := false.B
    }
  }

  dram.io.clock := clock

  scalarMemReqValid := mem.io.mem2ram.mem_ce_o
  scalarMemBusy := mem.io.upstream.valid && !mem.io.upstream.ready
  scalarMemBank := mem.io.mem2ram.mem_addr_o(4, 2)
  vectorMemReqValid := vectorMemReqValidWire
  tensorMemReqValid := tensorEngine.io.memReqValid

  for (bank <- 0 until VMAC_LANES) {
    for (lane <- 0 until VMAC_LANES) {
      vectorMemLaneHit(bank)(lane) := vectorMemReqValid &&
        vectorMemReqLaneEnWire(lane) &&
        vectorMemReqAddrWire(lane)(4, 2) === bank.U
      tensorMemLaneHit(bank)(lane) := tensorMemReqValid &&
        tensorEngine.io.memReqLaneEn(lane) &&
        tensorEngine.io.memReqAddr(lane)(4, 2) === bank.U
    }
    vectorMemBankHit(bank) := vectorMemLaneHit(bank).asUInt.orR
    tensorMemBankHit(bank) := tensorMemLaneHit(bank).asUInt.orR
  }

  tensorMemGranted := tensorMemReqValid && !scalarMemBusy
  vectorMemGranted := vectorMemReqValid && !scalarMemBusy && !tensorMemReqValid
  scalarMemReqGranted := scalarMemReqValid && !vectorMemGranted && !tensorMemGranted
  mem.io.mem2ram.mem_req_ready := scalarMemReqGranted

  for (bank <- 0 until VMAC_LANES) {
    val laneAddr = Mux1H((0 until VMAC_LANES).map(lane => vectorMemLaneHit(bank)(lane) -> vectorMemReqAddrWire(lane)))
    val laneWdata = Mux1H((0 until VMAC_LANES).map(lane => vectorMemLaneHit(bank)(lane) -> vectorMemReqWdataWire(lane)))
    val laneWmask = Mux1H((0 until VMAC_LANES).map(lane => vectorMemLaneHit(bank)(lane) -> vectorMemReqWmaskWire(lane)))
    val tensorLaneAddr = Mux1H((0 until VMAC_LANES).map(lane => tensorMemLaneHit(bank)(lane) -> tensorEngine.io.memReqAddr(lane)))
    val tensorLaneWdata = Mux1H((0 until VMAC_LANES).map(lane => tensorMemLaneHit(bank)(lane) -> tensorEngine.io.memReqWdata(lane)))
    val tensorLaneWmask = Mux1H((0 until VMAC_LANES).map(lane => tensorMemLaneHit(bank)(lane) -> tensorEngine.io.memReqWmask(lane)))
    val tensorBankGranted = tensorMemGranted && tensorMemBankHit(bank)
    val vectorBankGranted = vectorMemGranted && vectorMemBankHit(bank)
    val scalarBankHit = scalarMemReqGranted && scalarMemBank === bank.U
    dram.io.bank_en(bank) := tensorBankGranted || vectorBankGranted || scalarBankHit
    dram.io.bank_wen(bank) := Mux(tensorBankGranted, tensorEngine.io.memReqWen,
      Mux(vectorBankGranted, vectorMemReqWenWire, mem.io.mem2ram.mem_isWrite))
    dram.io.bank_addr(bank) := Mux(tensorBankGranted, tensorLaneAddr,
      Mux(vectorBankGranted, laneAddr, mem.io.mem2ram.mem_addr_o))
    dram.io.bank_wdata(bank) := Mux(tensorBankGranted, tensorLaneWdata,
      Mux(vectorBankGranted, laneWdata, mem.io.mem2ram.mem_data_o))
    dram.io.bank_wmask(bank) := Mux(tensorBankGranted, tensorLaneWmask,
      Mux(vectorBankGranted, laneWmask, mem.io.mem2ram.mem_sel_o))
  }

  mem.io.mem2ram.mem_data_i := Mux1H((0 until VMAC_LANES).map(bank => (scalarMemBank === bank.U) -> dram.io.bank_rdata(bank)))
  mem.io.mem2ram.mem_data_valid := Mux1H((0 until VMAC_LANES).map(bank => (scalarMemBank === bank.U) -> dram.io.bank_valid(bank)))

  vectorMemReqReadyWire := vectorMemGranted
  tensorEngine.io.memReqReady := tensorMemGranted
  for (lane <- 0 until VMAC_LANES) {
    val respLaneBank = vectorMemRespAddrWire(lane)(4, 2)
    vectorMemRespDataWire(lane) := Mux1H((0 until VMAC_LANES).map(bank => (respLaneBank === bank.U) -> dram.io.bank_rdata(bank)))
    vectorMemRespValidWire(lane) := vectorMemRespLaneEnWire(lane) &&
      Mux1H((0 until VMAC_LANES).map(bank => (respLaneBank === bank.U) -> dram.io.bank_valid(bank)))
    val tensorRespLaneBank = tensorEngine.io.memRespAddr(lane)(4, 2)
    tensorEngine.io.memRespData(lane) := Mux1H((0 until VMAC_LANES).map(bank =>
      (tensorRespLaneBank === bank.U) -> dram.io.bank_rdata(bank)))
    tensorEngine.io.memRespValid(lane) := tensorEngine.io.memRespLaneEn(lane) &&
      Mux1H((0 until VMAC_LANES).map(bank =>
        (tensorRespLaneBank === bank.U) -> dram.io.bank_valid(bank)))
  }

  wb.io.upstream <> memWbPipe.io.downstream

  regfile.io.wb2reg.waddr := wb.io.wb_waddr
  regfile.io.wb2reg.wdata := wb.io.wb_wdata
  regfile.io.wb2reg.we := wb.io.wb_wreg

  csr.io.id2csr <> id.io.id2csr
  csr.io.wb2csr.ecall_en := wb.io.csr_ecall_en
  csr.io.wb2csr.wr_en := wb.io.csr_wr_en
  csr.io.wb2csr.wr_addr := wb.io.csr_wr_addr
  csr.io.wb2csr.wr_data := wb.io.csr_wr_data
  csr.io.wb2csr.pc := wb.io.wb_pc

  ebreak.io.clock := clock
  ebreak.io.inst := wb.io.wb_inst
  ebreak.io.pc := wb.io.wb_pc

  io.debug_pc_o := wb.io.wb_pc
  io.debug_inst_o := wb.io.wb_inst
  io.debug_iregs_o := regfile.io.debug_regs
  io.wreg_o := (wb.io.wb_valid && wb.io.wb_wreg) || vectorScalarWriteWe
}

object main extends App {
  val targetArg = args.find(_.startsWith("--target="))
    .map(_.stripPrefix("--target="))
    .orElse(sys.env.get("RVV_TARGET_MODE"))
    .getOrElse("sim")
  val targetMode = targetArg match {
    case "sim" => TargetSim
    case "fpga" => TargetFpga
    case other => throw new IllegalArgumentException(s"unsupported target: $other")
  }
  val targetDir = if (targetMode == TargetFpga) "build/FPGA" else "build/CPU"
  withTargetMode(targetMode) {
    emitVerilog(new CPU(), Array("--target-dir", targetDir))
  }
}
