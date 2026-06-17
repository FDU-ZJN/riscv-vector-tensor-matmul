package Modules

import chisel3._
import chisel3.util._
import Config.Config._

class VectorRegFile extends Module {
  val io = IO(new Bundle {
    val read1 = Flipped(new vecReadPort)
    val read2 = Flipped(new vecReadPort)
    val write = Flipped(new vecWritePort)
  })

  val regs = RegInit(VecInit(Seq.fill(VREG_NUM)(VecInit(Seq.fill(VLEN_ELEMS)(0.U(REG_BUS_WIDTH.W))))))

  for (i <- 0 until VLEN_ELEMS) {
    when(io.write.en(i)) {
      regs(io.write.addr)(i) := io.write.data(i)
    }
  }

  io.read1.data := regs(io.read1.addr)
  io.read2.data := regs(io.read2.addr)
}
