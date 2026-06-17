package Unit

import chisel3._
import chisel3.util._

class RingBuffIO[T <: Bundle](dataT: () => T, rchannel: Int) extends Bundle {
  val full    = Output(Bool())
  val empty   = Output(Bool())
  val push1   = Input(Bool())
  val wdata1  = Input(dataT())
  val push2   = Input(Bool())
  val wdata2  = Input(dataT())
  
  val pop     = Input(Bool())
  val popN    = Input(UInt(1.W))
  val rdatas  = Output(Vec(rchannel, dataT()))
  val rvalids = Output(Vec(rchannel, Bool()))
  val clear   = Input(Bool())
}

class RingBuff[T <: Bundle](dataT: ()=> T, len: Int, rchannel: Int, debug_id: Int) extends Module{
    require((len&(len-1))==0)
    val io = IO(new RingBuffIO(dataT, rchannel))
    val buff = Reg(Vec(len, dataT()))
    val buff_head = RegInit(0.U(log2Up(len).W))
    val buff_tail = RegInit(0.U(log2Up(len).W))
    val buff_valid = RegInit(VecInit.fill(len)(false.B))
    val empty = !buff_valid(buff_head)
    val full = buff_valid(buff_tail) || buff_valid(buff_tail+1.U)

    io.empty := empty
    io.full := full

    for(i <- 0 until rchannel){
        io.rdatas(i) := buff(buff_head+i.U)
        io.rvalids(i) := buff_valid(buff_head+i.U)
    }

    when(io.clear){
        buff_head := 0.U
        buff_tail := 0.U
        for(i <- 0 until len)
            buff_valid(i) := false.B
    }.otherwise{
        when(io.push1 && io.push2 && !full){
            buff_tail := buff_tail + 2.U
            buff(buff_tail) := io.wdata1
            buff(buff_tail+1.U):=io.wdata2
            buff_valid(buff_tail) := true.B
            buff_valid(buff_tail+1.U) :=true.B
        }
        .elsewhen(io.push1 && !full)
        {
            buff_tail := buff_tail+1.U
            buff(buff_tail) := io.wdata1
            buff_valid(buff_tail) := true.B
        }

        when(io.pop){
            for(i <- 0 until rchannel){
                when(io.popN === i.U){
                    buff_head := buff_head + (i+1).U
                    for(j <- 0 to i){
                        buff_valid(buff_head + j.U) := false.B
                    }
                }
            }
        }
  }
}
