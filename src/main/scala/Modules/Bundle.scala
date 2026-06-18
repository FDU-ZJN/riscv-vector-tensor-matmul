package Modules

import chisel3._
import chisel3.util._
import Config.Config._

//from pc
class pc2romBits extends Bundle
{
    val pc = Output(UInt(INST_ADDR_BUS_WIDTH.W))
    val ce = Output(Bool())
}
class pc2debugBits extends Bundle
{
    val pc = Output(UInt(INST_ADDR_BUS_WIDTH.W))
}
//from rom
class rom2idBits extends Bundle{
    val pc = Input(UInt(INST_ADDR_BUS_WIDTH.W))
    val inst = Input(UInt(INST_BUS_WIDTH.W))
}
//from ID
class id2regBits extends Bundle{
    // Data from regfile
    val reg1_data = Input(UInt(REG_BUS_WIDTH.W))
    val reg2_data = Input(UInt(REG_BUS_WIDTH.W))
    // Data to regfile
    val reg1_read = Output(Bool())
    val reg2_read = Output(Bool())
    val reg1_addr = Output(UInt(REG_ADDR_BUS_WIDTH.W))
    val reg2_addr = Output(UInt(REG_ADDR_BUS_WIDTH.W))
}
class vec2regBits extends Bundle{
    val we = Output(Bool())
    val waddr = Output(UInt(REG_ADDR_BUS_WIDTH.W))
    val wdata = Output(UInt(REG_BUS_WIDTH.W))
}
class id2exBits extends Bundle{
    val pc   = Output(UInt(INST_ADDR_BUS_WIDTH.W))
    val inst = Output(UInt(INST_BUS_WIDTH.W))
    val pred_taken = Output(Bool())
    val aluop = Output(UInt(ALU_OP_BUS_WIDTH.W))
    val alusel = Output(UInt(ALU_SEL_BUS_WIDTH.W))
    val reg1 = Output(UInt(REG_BUS_WIDTH.W))
    val rs1_data  = Output(UInt(REG_BUS_WIDTH.W))
    val reg2 = Output(UInt(REG_BUS_WIDTH.W))
    val rs2_data  = Output(UInt(REG_BUS_WIDTH.W))
    val wd = Output(UInt(REG_ADDR_BUS_WIDTH.W))
    val wreg = Output(Bool())
    val br_type = Output(UInt(3.W))
    val csr_wr_en = Output(Bool())
    val csr_wr_addr = Output(UInt(12.W))
    val csr_wr_data = Output(UInt(32.W))
    val csr_ecall_en = Output(Bool())
}

class id2vecBits extends Bundle{
    val op = Output(UInt(VEC_OP_BUS_WIDTH.W))
    val inst = Output(UInt(INST_BUS_WIDTH.W))
    val pc = Output(UInt(INST_ADDR_BUS_WIDTH.W))
    val rd = Output(UInt(REG_ADDR_BUS_WIDTH.W))
    val vd = Output(UInt(VREG_ADDR_BUS_WIDTH.W))
    val vs1 = Output(UInt(VREG_ADDR_BUS_WIDTH.W))
    val vs2 = Output(UInt(VREG_ADDR_BUS_WIDTH.W))
    val rs1_data = Output(UInt(REG_BUS_WIDTH.W))
}
class id2tensorBits extends Bundle {
    val op = Output(UInt(2.W))
    val inst = Output(UInt(INST_BUS_WIDTH.W))
    val pc = Output(UInt(INST_ADDR_BUS_WIDTH.W))
    val slot = Output(UInt(2.W))
    val base = Output(UInt(DATA_ADDR_BUS_WIDTH.W))
}
class Id2CsrBundle extends Bundle {
  val rd_addr = Input(UInt(12.W)) 
  val rd_data = Output(UInt(32.W))

}
//from EX
class ex2memBits extends Bundle{
    val pc   = Output(UInt(INST_ADDR_BUS_WIDTH.W))
    val inst = Output(UInt(INST_BUS_WIDTH.W))
    val wd = Output(UInt(REG_ADDR_BUS_WIDTH.W))
    val wreg = Output(Bool())
    val wdata = Output(UInt(REG_BUS_WIDTH.W))
    val aluop = Output(UInt(ALU_OP_BUS_WIDTH.W))
    val alusel= Output(UInt(ALU_SEL_BUS_WIDTH.W))
    val mem_addr = Output(UInt(REG_BUS_WIDTH.W))
    val reg2 = Output(UInt(REG_BUS_WIDTH.W))
    val csr_wr_en = Output(Bool())
    val csr_wr_addr = Output(UInt(12.W))
    val csr_wr_data = Output(UInt(32.W))
    val csr_ecall_en = Output(Bool())
}
class ex2idBits extends Bundle{
        // Result from EX module
    val by_wreg = Output(Bool())
    val by_wdata = Output(UInt(REG_BUS_WIDTH.W))
    val by_wd = Output(UInt(REG_ADDR_BUS_WIDTH.W))
    val by_alusel = Output(UInt(ALU_SEL_BUS_WIDTH.W))
}
class ex2pcBits extends Bundle
{
    val br_addr = Output(UInt(INST_ADDR_BUS_WIDTH.W))
    val br_taken = Output(Bool())
}
//from MEM
class mem2idBits extends Bundle{
    val by_wreg = Output(Bool())
    val by_wdata = Output(UInt(REG_BUS_WIDTH.W))
    val by_wd = Output(UInt(REG_ADDR_BUS_WIDTH.W))
    val by_alusel = Output(UInt(REG_ADDR_BUS_WIDTH.W))
    val by_stall  = Output(Bool())
}
class mem2ramBits extends Bundle
{
    val mem_data_i = Input(UInt(DATA_BUS_WIDTH.W))
    val mem_addr_o = Output(UInt(DATA_ADDR_BUS_WIDTH.W))
    val mem_sel_o = Output(UInt(BYTE_SEL_BUS_WIDTH.W)) // Decide which byte to choose
    val mem_data_o = Output(UInt(DATA_BUS_WIDTH.W))
    val mem_ce_o = Output(Bool()) // Decide whether to work (enable)
    val mem_isWrite = Output(Bool())
    val mem_req_ready = Input(Bool())
    val mem_data_valid = Input(Bool())
    val mem_awsize = Output(UInt(2.W))
    val mem_arsize = Output(UInt(2.W))
}
class mem2wbBits extends Bundle{
    val pc   = Output(UInt(INST_ADDR_BUS_WIDTH.W))
    val inst = Output(UInt(INST_BUS_WIDTH.W))
    val we = Output(Bool())  // Write enable
    val waddr = Output(UInt(REG_ADDR_BUS_WIDTH.W))  // Write address
    val wdata = Output(UInt(REG_BUS_WIDTH.W))  // Write data
    val csr_wr_en = Output(Bool())
    val csr_wr_addr = Output(UInt(12.W))
    val csr_wr_data = Output(UInt(32.W))
    val csr_ecall_en = Output(Bool())
}
//from WB
class wb2regBits extends Bundle{
    val we = Output(Bool())  // Write enable
    val waddr = Output(UInt(REG_ADDR_BUS_WIDTH.W))  // Write address
    val wdata = Output(UInt(REG_BUS_WIDTH.W))  // Write data
}
class vecReadPort extends Bundle{
    val addr = Output(UInt(VREG_ADDR_BUS_WIDTH.W))
    val data = Input(Vec(VLEN_ELEMS, UInt(REG_BUS_WIDTH.W)))
}
class vecWritePort extends Bundle{
    val en = Output(Vec(VLEN_ELEMS, Bool()))
    val addr = Output(UInt(VREG_ADDR_BUS_WIDTH.W))
    val data = Output(Vec(VLEN_ELEMS, UInt(REG_BUS_WIDTH.W)))
}
class wb2csrBits extends Bundle{
  val wr_en   = Output(Bool()) 
  val wr_addr = Output(UInt(12.W)) 
  val wr_data = Output(UInt(32.W)) 
  val pc = Output(UInt(32.W)) 
  val ecall_en= Output(Bool())
}
//from debug
class debugBits extends Bundle
{
    val pc_diff = Output(UInt(INST_ADDR_BUS_WIDTH.W))
}
//AXI4-Lite
class AXIIO extends Bundle
{
    //AR
    val araddr = Output(UInt(AXI_ADDR_BUS_WIDTH.W))
    val arready= Input(Bool())
    val arvalid= Output(Bool())
    val arsize = Output(UInt(2.W))
    //R
    val rready = Output(Bool())
    val rdata  = Input(UInt(AXI_DATA_BUS_WIDTH.W))
    val rresp  = Input(UInt(AXI_ID_BUS_WIDTH.W))
    val rvalid = Input(Bool())
    //AW
    val awaddr = Output(UInt(AXI_ADDR_BUS_WIDTH.W))
    val awready= Input(Bool())
    val awvalid= Output(Bool())
    val awsize = Output(UInt(2.W))
    //W
    val wdata  = Output(UInt(AXI_DATA_BUS_WIDTH.W))
    val wstrb  = Output(UInt(AXI_MASK_BUS_WIDTH.W))
    val wready = Input(Bool())
    val wvalid = Output(Bool())
    //B
    val bready = Output(Bool())
    val bvalid = Input(Bool())
    val bresp  = Input(UInt(AXI_ID_BUS_WIDTH.W))
}
class AXI4 extends Bundle{

    val awready = Input(Bool())
    val awvalid = Output(Bool())
    val awaddr = Output(UInt(32.W))
    val awid = Output(UInt(4.W))
    val awlen = Output(UInt(8.W))
    val awsize = Output(UInt(3.W))
    val awburst = Output(UInt(2.W))

    val wready = Input(Bool())
    val wvalid = Output(Bool())
    val wdata = Output(UInt(32.W))
    val wstrb = Output(UInt(4.W))
    val wlast = Output(Bool())



    val bready = Output(Bool())
    val bvalid = Input(Bool())
    val bresp = Input(UInt(2.W))
    val bid = Input(UInt(4.W))



    val arready = Input(Bool())
    val arvalid = Output(Bool())
    val araddr = Output(UInt(32.W))
    val arid = Output(UInt(4.W))
    val arlen = Output(UInt(8.W))
    val arsize = Output(UInt(3.W))
    val arburst = Output(UInt(2.W))



    val rready = Output(Bool())
    val rvalid = Input(Bool())
    val rresp = Input(UInt(2.W))
    val rdata = Input(UInt(32.W))
    val rlast = Input(Bool())
    val rid = Input(UInt(4.W))

}
