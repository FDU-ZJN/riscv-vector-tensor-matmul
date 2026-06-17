package Modules

import chisel3._
import chisel3.util._
import Config.Config._
import firrtl.transforms.BlackBoxPathAnno

class Icache extends Module {

  val io = IO(new Bundle {
    val pc         = Input(UInt(INST_ADDR_BUS_WIDTH.W))
    val pc_o       = Output(UInt(INST_ADDR_BUS_WIDTH.W))
    val inst       = Output(UInt(INST_BUS_WIDTH.W))
    val valid      = Output(Bool())
    val req_valid  = Output(Bool())
    val req_addr   = Output(UInt(INST_ADDR_BUS_WIDTH.W))
    val req_rst    = Output(Bool())
    val resp_valid = Input(Bool())
    val resp_data  = Input(UInt((BLOCK_SIZE_B * 8).W))
    val br_taken   = Input(Bool())
    val ifu_ready  = Input(Bool())
    val Perf_hit   = Output(Bool())
  })


  val valid_regs = RegInit(VecInit(Seq.fill(CACHE_SETS)(VecInit(Seq.fill(CACHE_WAYS)(false.B)))))
  val tag_regs   = Reg(Vec(CACHE_SETS, Vec(CACHE_WAYS, UInt(TAG_BITS.W))))
  val data_regs  = Reg(Vec(CACHE_SETS, Vec(CACHE_WAYS, UInt((BLOCK_SIZE_B * 8).W))))
  val lru_bits   = RegInit(VecInit(Seq.fill(CACHE_SETS)(0.U(1.W))))
  val PC_REG     = RegInit(0.U(INST_ADDR_BUS_WIDTH.W))


  val pc_index = io.pc(OFFSET_BITS + SET_BITS - 1, OFFSET_BITS)
  val pc_tag   = io.pc(INST_ADDR_BUS_WIDTH - 1, OFFSET_BITS + SET_BITS)
  val pc_offset_bit = io.pc(OFFSET_BITS - 1) * INST_BUS_WIDTH.U

  val s0_cached_tags  = tag_regs(pc_index)
  val s0_valid_bits   = valid_regs(pc_index)
  val s0_cached_datas = data_regs(pc_index)
  val s0_lru_bit      = lru_bits(pc_index)



  val hit_w0 = s0_valid_bits(0) && (s0_cached_tags(0) === pc_tag)
  val hit_w1 = s0_valid_bits(1) && (s0_cached_tags(1) === pc_tag)
  val hit    = hit_w0||hit_w1


  val hit_way = Mux(hit_w0, 0.U(1.W), 1.U(1.W))
  val repl_way = s0_lru_bit

  val cache_data_out = Mux(hit_w0, s0_cached_datas(0), s0_cached_datas(1))
  val inst_extracted = (cache_data_out >> pc_offset_bit)(INST_BUS_WIDTH - 1, 0)

  val s_IDLE :: s_REFILL :: Nil = Enum(2)
  val state = RegInit(s_IDLE)

  io.valid     := false.B
  io.inst      := 0.U
  io.req_valid := false.B
  io.req_rst   := false.B
  io.pc_o      := 0.U
  io.Perf_hit  := false.B
  io.req_addr  := Cat(pc_tag, pc_index, 0.U(OFFSET_BITS.W))

  switch(state) {
    is(s_IDLE) {
      when(io.br_taken) {
        state := s_IDLE
      }
        .elsewhen(hit) {
          io.valid  := true.B
          io.Perf_hit := true.B
          io.inst   := inst_extracted
          io.pc_o   := io.pc
          lru_bits(pc_index) := ~hit_way
          state := s_IDLE
        }.otherwise {
          when(!io.ifu_ready) {
            state := s_IDLE
          } .otherwise {
            state := s_REFILL
            PC_REG := io.pc
            io.req_valid   := true.B
          }
        }
    }

    is(s_REFILL) {
      when(io.br_taken) {
        state := s_IDLE
        io.req_rst := true.B
      }
        .elsewhen(io.resp_valid) {
          val index = pc_index
          val data  = io.resp_data
          val fill_inst_extracted = (data >> pc_offset_bit)(INST_BUS_WIDTH - 1, 0)
          valid_regs(index)(repl_way) := true.B
          tag_regs(index)(repl_way)   := pc_tag
          data_regs(index)(repl_way)  := data
          lru_bits(index) := ~repl_way
          io.pc_o  := PC_REG
          io.valid := true.B
          io.inst  := fill_inst_extracted
          state := s_IDLE
        }
    }
  }
}