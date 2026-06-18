package Modules

import chisel3._
import chisel3.util._
import Config.Config._
import Utils._
import Unit._
class Core(val startAddr: Long = 0x80000000L) extends Module {
  val io = IO(new Bundle {
    val slave        = Flipped(new AXI4)
    val master       = new AXI4
    val interrupt   = Input(Bool())
  })
  val pc_reg = Module(new PC_REG(startAddr))
  val ifu    = Module(new IFU)
  val id = Module(new ID)
  val regfile = Module(new RegFile)
  val ex = Module(new EX) 
  val mem = Module(new MEM) 
  val csr = Module(new CSR)
  val wb  = Module(new WB)
  val lsu = Module(new LSU)
  val arbiter = Module(new AXIArbiter)
  val PerfCtr = Module(new PerformanceCounter)
  val icache = Module(new Icache)
  val idExPipe = Module(new PipelineRegister(new id2exBits))
  val exMemPipe = Module(new PipelineRegister(new ex2memBits))
  val memWbPipe = Module(new PipelineRegister(new mem2wbBits))
  /////////////////////////////////////////////////////////////////////////////

  pc_reg.io.ex2pc   <> ex.io.ex2pc
  pc_reg.io.pred_taken := false.B
  pc_reg.io.pred_addr := 0.U
  pc_reg.io.req.ready := mem.io.mem_valid && !id.io.stallreq
  /////////////////////////////////////////////////////////////////////////////
  icache.io.pc := pc_reg.io.req.bits
  icache.io.resp_data := ifu.io.resp_data
  icache.io.resp_valid := ifu.io.MasterValid
  icache.io.br_taken := ex.io.ex2pc.br_taken
  icache.io.ifu_ready := ifu.io.ifu_ready
  /////////////////////////////////////////////////////////////////////////////
  ifu.io.pc     <> icache.io.req_addr
  ifu.io.req_valid := icache.io.req_valid
  ifu.io.req_rst := icache.io.req_rst
  /////////////////////////////////////////////////////////////////////////////
  id.io.rom2id.pc   :=  RegEnable(icache.io.pc_o,mem.io.mem_valid&& !id.io.stallreq)
  id.io.rom2id.inst :=  RegEnable(icache.io.inst,mem.io.mem_valid&& !id.io.stallreq)
  id.io.br_taken    <> ex.io.ex2pc.br_taken
  id.io.scalarHazard := false.B
  id.io.vectorHazard := false.B
  id.io.tensorHazard := false.B
  id.io.predTaken := false.B

  /////////////////////////////////////////////////////////////////////////////

  // io.wreg_o := regfile.io.wb2reg.we
  regfile.io.id2reg<>id.io.id2reg

  /////////////////////////////////////////////////////////////////////////////

  ex.io.upstream <> idExPipe.io.downstream
  ex.io.ex2id   <>  id.io.ex2id
 
  /////////////////////////////////////////////////////////////////////////////
  //MEM
  mem.io.upstream <> exMemPipe.io.downstream
  mem.io.mem2id    <>  id.io.mem2id
  /////////////////////////////////////////////////////////////////////////////
  //WB
  wb.io.upstream <> memWbPipe.io.downstream
  idExPipe.io.flush := false.B
  exMemPipe.io.flush := false.B
  memWbPipe.io.flush := false.B
  idExPipe.io.upstream.valid := id.io.scalarIssue.valid
  idExPipe.io.upstream.bits := id.io.scalarIssue.bits
  id.io.scalarIssue.ready := idExPipe.io.upstream.ready
  id.io.vectorIssue.ready := false.B
  id.io.tensorIssue.ready := false.B
  exMemPipe.io.upstream <> ex.io.downstream
  memWbPipe.io.upstream <> mem.io.downstream
  /////////////////////////////////////////////////////////////////////////////
  regfile.io.wb2reg.waddr<>  wb.io.wb_waddr
  regfile.io.wb2reg.wdata<>  wb.io.wb_wdata
  regfile.io.wb2reg.we   <>  wb.io.wb_wreg
  //RAM
  mem.io.mem2ram<>lsu.io.mem2ram
  /////////////////////////////////////////////////////////////////////////////
  arbiter.io.AXI_LSU <> lsu.io.ramAXI
  arbiter.io.AXI_IFU <> ifu.io.axi
  io.master.araddr  := arbiter.io.AXI_CPU.araddr
  io.master.arvalid := arbiter.io.AXI_CPU.arvalid
  arbiter.io.AXI_CPU.arready  := io.master.arready

  // R 
  arbiter.io.AXI_CPU.rdata    := io.master.rdata
  arbiter.io.AXI_CPU.rresp    := io.master.rresp
  arbiter.io.AXI_CPU.rvalid   := io.master.rvalid
  io.master.rready  := arbiter.io.AXI_CPU.rready

  // AW 
  io.master.awaddr  := arbiter.io.AXI_CPU.awaddr
  io.master.awvalid := arbiter.io.AXI_CPU.awvalid
  arbiter.io.AXI_CPU.awready  := io.master.awready

  // W 
  io.master.wdata   := arbiter.io.AXI_CPU.wdata
  io.master.wstrb   := arbiter.io.AXI_CPU.wstrb
  io.master.wvalid  := arbiter.io.AXI_CPU.wvalid
  arbiter.io.AXI_CPU.wready   := io.master.wready

  // B 
  arbiter.io.AXI_CPU.bvalid   := io.master.bvalid
  arbiter.io.AXI_CPU.bresp    := io.master.bresp
  io.master.bready  := arbiter.io.AXI_CPU.bready
//no-use
  // AW 
  io.master.awid    := 0.U 
  io.master.awlen   := 0.U 
  io.master.awsize  := arbiter.io.AXI_CPU.awsize 
  io.master.awburst := 1.U 

  // W 
  io.master.wlast   := true.B

  // AR 
  io.master.arid    := 0.U    
  io.master.arlen   := 0.U    
  io.master.arsize  := arbiter.io.AXI_CPU.arsize
  io.master.arburst := 1.U   
//Slave not use
  io.slave.awready := false.B
  io.slave.wready  := false.B
  io.slave.bvalid  := false.B
  io.slave.bresp   := 0.U
  io.slave.bid     := 0.U
  io.slave.arready := false.B
  io.slave.rvalid  := false.B
  io.slave.rdata   := 0.U
  io.slave.rresp   := 0.U
  io.slave.rid     := 0.U
  io.slave.rlast   := false.B
  /////////////////////////////////////////////////////////////////////////////

  csr.io.id2csr<>id.io.id2csr
  csr.io.wb2csr.ecall_en<>wb.io.csr_ecall_en
  csr.io.wb2csr.wr_en<>wb.io.csr_wr_en
  csr.io.wb2csr.wr_addr<>wb.io.csr_wr_addr
  csr.io.wb2csr.wr_data<>wb.io.csr_wr_data
  csr.io.wb2csr.pc <> wb.io.wb_pc
  // csr.io.debug <>io.debug_csr
  /////////////////////////////////////////////////////////////////////////////
  val Dpic = Module(new DpicStub) 
  val Ebreak = Module(new Ebreak)
  Ebreak.io.clock := clock
  Ebreak.io.inst  := wb.io.wb_inst
  Ebreak.io.pc:= wb.io.wb_pc
  PerfCtr.io.wb_valid := wb.io.wb_valid
  PerfCtr.io.clk := clock
  PerfCtr.io.ifu_valid := icache.io.valid&&mem.io.mem_valid&& !id.io.stallreq
  PerfCtr.io.id_valid := ex.io.downstream.valid && ex.io.downstream.ready
  PerfCtr.io.id_inst_type := ex.io.downstream.bits.alusel
  PerfCtr.io.icache_hit := icache.io.Perf_hit&&mem.io.mem_valid&& !id.io.stallreq
}
