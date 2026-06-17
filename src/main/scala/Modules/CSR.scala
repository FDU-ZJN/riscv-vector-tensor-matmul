package Modules
import chisel3._
import chisel3.util._



class PrivilegeBundle extends Bundle {
  val rd_data = Output(UInt(2.W)) 
}

class CSR extends Module {
  val io = IO(new Bundle {
    val id2csr = new Id2CsrBundle()
    val wb2csr = Flipped(new wb2csrBits())
    // val privilege = new PrivilegeBundle()
  })

  val mtvec = RegInit(0.U(32.W)) // mtvec
  val mcause = RegInit(0.U(32.W)) // mcause
  val mepc = RegInit(0.U(32.W)) // mepc
  val mstatus = RegInit("h1800".U(32.W)) // mstatu
  val mvendorid = RegInit(0x79737978.U(32.W))
  val marchid = RegInit(0x17dc686.U(32.W))




  when(io.wb2csr.ecall_en)
  {
    mcause:= 11.U
    mepc  := io.wb2csr.pc
  }
  when(io.wb2csr.wr_en) {
      switch(io.wb2csr.wr_addr(11, 0)) {
        is("h305".U) { mtvec := io.wb2csr.wr_data } // MTVEC
        is("h342".U) { mcause := io.wb2csr.wr_data } // MCAUSE
        is("h341".U) { mepc := io.wb2csr.wr_data } // MEPC
        is("h300".U) { mstatus := io.wb2csr.wr_data } // MSTATUS
      }
    }
io.id2csr.rd_data := 0.U

    switch(io.id2csr.rd_addr(11, 0)) {
      is("h305".U) { io.id2csr.rd_data := mtvec } // MTVEC
      is("h342".U) { io.id2csr.rd_data := mcause } // MCAUSE
      is("h341".U) { io.id2csr.rd_data := mepc } // MEPC
      is("h300".U) { io.id2csr.rd_data := mstatus } // MSTATUS
      is("hf11".U) { io.id2csr.rd_data := mvendorid }
      is("hf12".U) { io.id2csr.rd_data := marchid }
    }
}