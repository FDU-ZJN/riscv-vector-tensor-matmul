package Modules

import chisel3._
import chisel3.util._
import Config.Config._
import Utils._

class IFU extends Module {
  val io = IO(new Bundle {
    val axi  = new AXIIO
    val pc   = Input(UInt(INST_ADDR_BUS_WIDTH.W))
    val req_valid = Input(Bool())
    val req_rst   = Input(Bool())
    val MasterValid = Output(Bool())
    val resp_data = Output(UInt((BLOCK_SIZE_B * 8).W))
    val pc_o = Output(UInt(INST_ADDR_BUS_WIDTH.W))
    val ifu_ready = Output(Bool())
  })

  val s_idle :: s_read_addr :: s_wait_data :: s_read_complete :: Nil = Enum(4)
  val ar_state = RegInit(s_idle)
  val pcreg = RegInit(0.U(INST_ADDR_BUS_WIDTH.W))
  val READ_SIZE_B = 4
  val TIMES_TO_READ = BLOCK_SIZE_B / READ_SIZE_B
  val read_count = RegInit(0.U(log2Ceil(TIMES_TO_READ + 1).W))
  val resp_data_reg = RegInit(0.U((BLOCK_SIZE_B * 8).W))

  val ignore = RegInit(false.B)

  io.axi.araddr := 0.U
  io.axi.arvalid := false.B
  io.axi.rready := false.B
  io.MasterValid := false.B
  io.resp_data := resp_data_reg
  when(io.req_rst &&(ar_state===s_read_addr || ar_state===s_wait_data))
  {
    ignore := true.B
  }
  when(io.axi.rvalid)
  {
    ignore := false.B
  }
  switch(ar_state) {
    is(s_idle) {
      when(io.req_valid) {
        ar_state := s_read_addr
        read_count := 0.U
        resp_data_reg := 0.U
      }
      pcreg := io.pc
    }

    is(s_read_addr) {
      val current_addr = pcreg + (read_count * READ_SIZE_B.U)
      io.axi.araddr := current_addr

      when(io.axi.arready) {
        ar_state := s_wait_data
      }
    }

    is(s_wait_data) {

      when(io.axi.rvalid && io.axi.rready) {
        val shift_amount = read_count * READ_SIZE_B.U * 8.U // 转换为位移
        resp_data_reg := resp_data_reg | (io.axi.rdata << shift_amount)

        read_count := read_count + 1.U

        when(read_count === (TIMES_TO_READ - 1).U) {
          ar_state := s_read_complete
        } .otherwise {
          ar_state := s_read_addr
        }
      }
    }

    is(s_read_complete) {
      ar_state := s_idle
    }
  }
  io.MasterValid := (ar_state === s_read_complete) && !ignore
  io.pc_o := Mux(io.MasterValid, pcreg, 0.U)
  io.ifu_ready := ar_state === s_idle
  io.axi.rready := ar_state === s_wait_data
  io.axi.arvalid := ar_state === s_read_addr

  io.axi.arsize := 2.U
  io.axi.awsize := 2.U

  io.axi.awaddr := 0.U
  io.axi.awvalid := false.B
  io.axi.wdata := 0.U
  io.axi.wstrb := 0.U
  io.axi.wvalid := false.B
  io.axi.bready := false.B
}