package Modules

import chisel3._
import chisel3.util._
import Config.Config._

class RegFile extends Module {
  val io = IO(new Bundle {
    // Write port inputs
    val wb2reg  = Flipped(new wb2regBits)
    val vec2reg = Flipped(new vec2regBits)
    val id2reg  = Flipped(new id2regBits)
    val debug_regs = Output(Vec(REG_NUM, UInt(REG_BUS_WIDTH.W)))
  })

  val regs = RegInit(VecInit(Seq.fill(REG_NUM)(0.U(REG_BUS_WIDTH.W))))

  // Write port
  when(io.wb2reg.we && io.wb2reg.waddr =/= 0.U) {
    regs(io.wb2reg.waddr) := io.wb2reg.wdata
  }
  when(io.vec2reg.we && io.vec2reg.waddr =/= 0.U) {
    regs(io.vec2reg.waddr) := io.vec2reg.wdata
  }

  io.id2reg.reg1_data := Mux(io.id2reg.reg1_addr === 0.U, 0.U, // Read zero register address (register 0)
    Mux(io.id2reg.reg1_read && io.id2reg.reg1_addr === io.vec2reg.waddr && io.vec2reg.we, io.vec2reg.wdata,
      Mux(io.id2reg.reg1_read && io.id2reg.reg1_addr === io.wb2reg.waddr && io.wb2reg.we, io.wb2reg.wdata, // For RAW hazard
      Mux(io.id2reg.reg1_read, regs(io.id2reg.reg1_addr), 0.U) // Regular read
      )
    )
  )

  io.id2reg.reg2_data := Mux(io.id2reg.reg2_addr === 0.U, 0.U, // Read zero register address (register 0)
    Mux(io.id2reg.reg2_read && io.id2reg.reg2_addr === io.vec2reg.waddr && io.vec2reg.we, io.vec2reg.wdata,
      Mux(io.id2reg.reg2_read && io.id2reg.reg2_addr === io.wb2reg.waddr && io.wb2reg.we, io.wb2reg.wdata, // For RAW hazard
      Mux(io.id2reg.reg2_read, regs(io.id2reg.reg2_addr), 0.U) // Regular read
      )
    )
  )

  io.debug_regs := regs

}
