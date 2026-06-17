package Utils

import chisel3._
import chisel3.util._
import Config.Config._
import Modules._


class PerformanceCounter extends BlackBox with HasBlackBoxResource{
    val io = IO( new Bundle{
      val clk = Input(Clock())
      val wb_valid    = Input(Bool())
      val ifu_valid = Input(Bool())
      val id_valid  = Input(Bool())
      val id_inst_type = Input(UInt(3.W))
      val icache_hit = Input(Bool())
    })
  addResource("/PerformanceCounter.v")
}