package Config

import chisel3._
import chisel3.util._

object Config {
  val INST_BUS_WIDTH = 32
  val INST_ADDR_BUS_WIDTH = 32
  val DATA_BUS_WIDTH = 32
  val DATA_ADDR_BUS_WIDTH = 32
  val BYTE_SEL_BUS_WIDTH = 4
  val REG_BUS_WIDTH = 32
  val REG_ADDR_BUS_WIDTH = 5
  val REG_NUM = 32
  val ALU_OP_BUS_WIDTH = 8
  val ALU_SEL_BUS_WIDTH = 3
  val VREG_NUM = 32
  val VLEN_BITS = 256
  val VLEN_ELEMS = VLEN_BITS / REG_BUS_WIDTH
  val VREG_ADDR_BUS_WIDTH = 5
  val VEC_OP_BUS_WIDTH = 4
  val VMAC_LANES = VLEN_ELEMS
  val VEC_MUL_USE_IP = false


  val AXI_ADDR_BUS_WIDTH = 32
  val AXI_DATA_BUS_WIDTH = 32
  val AXI_MASK_BUS_WIDTH = 4
  val AXI_ID_BUS_WIDTH = 2


  val CACHE_SETS = 8
  val CACHE_WAYS = 2
  val BLOCK_SIZE_B = 8
  val SET_BITS = log2Up(CACHE_SETS)
  val OFFSET_BITS = log2Up(BLOCK_SIZE_B)
  val TAG_BITS = INST_ADDR_BUS_WIDTH - SET_BITS - OFFSET_BITS
}
