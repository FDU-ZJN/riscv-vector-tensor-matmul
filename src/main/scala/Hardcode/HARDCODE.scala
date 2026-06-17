package Hardcode

import chisel3._
import Instructions._
import Config.Config._

object Hardcode {
  //ALU_SEL
  // val ALU_SEL_BUS_WIDTH = 2
  val EXE_RES_XXX       = 0.U(ALU_SEL_BUS_WIDTH.W)
  val EXE_RES_LOGIC     = 1.U(ALU_SEL_BUS_WIDTH.W)
  val EXE_RES_SHIFT     = 2.U(ALU_SEL_BUS_WIDTH.W)
  val EXE_RES_ARITHMETIC= 3.U(ALU_SEL_BUS_WIDTH.W)
  val EXE_RES_JUMP      = 4.U(ALU_SEL_BUS_WIDTH.W)
  val EXE_RES_LOAD      = 5.U(ALU_SEL_BUS_WIDTH.W)
  val EXE_RES_STORE      = 6.U(ALU_SEL_BUS_WIDTH.W)
  val EXE_RES_BRANCH      = 7.U(ALU_SEL_BUS_WIDTH.W)
  //ALU_OP
  // val ALU_OP_BUS_WIDTH  = 5
  val EXE_XXX           = 0.U(ALU_OP_BUS_WIDTH.W)
  //logic
  val EXE_OR_OP         = 1.U(ALU_OP_BUS_WIDTH.W)
  val EXE_AND_OP        = 2.U(ALU_OP_BUS_WIDTH.W)
  val EXE_XOR_OP        = 3.U(ALU_OP_BUS_WIDTH.W)
  val EXE_SAVE_OP       = 4.U(ALU_OP_BUS_WIDTH.W)
  //shift
  val EXE_SLL_OP        = 5.U(ALU_OP_BUS_WIDTH.W)
  val EXE_SRL_OP        = 6.U(ALU_OP_BUS_WIDTH.W)
  val EXE_SRA_OP        = 7.U(ALU_OP_BUS_WIDTH.W)
  //arith
  val EXE_ADD_OP        = 8.U(ALU_OP_BUS_WIDTH.W)
  val EXE_SUB_OP        = 9.U(ALU_OP_BUS_WIDTH.W)
  val EXE_SLT_OP        = 10.U(ALU_OP_BUS_WIDTH.W)
  val EXE_SLTU_OP       = 11.U(ALU_OP_BUS_WIDTH.W)
  //mem_lt
  val EXE_LB_OP         = 12.U(ALU_OP_BUS_WIDTH.W)
  val EXE_LH_OP         = 13.U(ALU_OP_BUS_WIDTH.W)
  val EXE_LW_OP         = 14.U(ALU_OP_BUS_WIDTH.W)
  val EXE_LBU_OP        = 15.U(ALU_OP_BUS_WIDTH.W)
  val EXE_LHU_OP        = 16.U(ALU_OP_BUS_WIDTH.W)
  val EXE_IL_INST       = 3.U(7.W)
  //mem_st
  val EXE_SB_OP         = 17.U(ALU_OP_BUS_WIDTH.W)
  val EXE_SH_OP         = 18.U(ALU_OP_BUS_WIDTH.W)
  val EXE_SW_OP         = 19.U(ALU_OP_BUS_WIDTH.W)
  val EXE_S_INST        = 35.U(7.W)
  //REG1_SEL
  val REG1_PC    = 0.U(1.W)
  val REG1_RS     = 1.U(1.W)
  //REG2_SEL
  val REG2_IMM    = 0.U(1.W)
  val REG2_RS     = 1.U(1.W)
  //REG1_EN
  val REG1_N      = false.B
  val REG1_E      = true.B
  //REG2_EN
  val REG2_N      = false.B
  val REG2_E      = true.B
  //WREG_EN
  val WREG_N      = 0.U(1.W)
  val WREG_E      = 1.U(1.W)
  //IMM
  val IMM_Z       = 0.U(3.W)
  val IMM_I       = 1.U(3.W)
  val IMM_S       = 2.U(3.W)
  val IMM_B       = 3.U(3.W)
  val IMM_U       = 4.U(3.W) //lui
  val IMM_J       = 5.U(3.W)
  val IMM_R       = 6.U(3.W)
  val IMM_U_PC    = 7.U(3.W) //auipc
  //BR_EN
  val BR_N        = 0.U(3.W)
  val BR_E        = 1.U(3.W)
  val BR_EQ       = 2.U(3.W)
  val BR_NE       = 3.U(3.W)
  val BR_LT       = 4.U(3.W)
  val BR_LTU      = 5.U(3.W)
  val BR_GE       = 6.U(3.W)
  val BR_GEU      = 7.U(3.W)
  //CSR_TYPE  
  val CSR_N       = 0.U(3.W)
  val CSR_RW      = 1.U(3.W)
  val CSR_RS      = 2.U(3.W)
  val CSR_ECALL   = 3.U(3.W)
  val CSR_MRET    = 4.U(3.W)
  // Vector ops
  val VEC_NONE    = 0.U(VEC_OP_BUS_WIDTH.W)
  val VEC_SETVL   = 1.U(VEC_OP_BUS_WIDTH.W)
  val VEC_LOAD32  = 2.U(VEC_OP_BUS_WIDTH.W)
  val VEC_STORE32 = 3.U(VEC_OP_BUS_WIDTH.W)
  val VEC_ADDVV   = 4.U(VEC_OP_BUS_WIDTH.W)
  val VEC_MULVV   = 5.U(VEC_OP_BUS_WIDTH.W)
  val VEC_REDSUM  = 6.U(VEC_OP_BUS_WIDTH.W)
  val VEC_MV_X_S  = 7.U(VEC_OP_BUS_WIDTH.W)
  val VEC_MACCVX  = 8.U(VEC_OP_BUS_WIDTH.W)
  //AXI


  val MEPC        = "h341".U
  val MCAUSE      = "h342".U
  val MTVEC       = "h305".U
  val MSTATUS     = "h300".U


  //command map
  val default =
    List(EXE_RES_XXX,EXE_XXX,REG1_PC,REG2_IMM,REG1_N,REG2_N,WREG_N,IMM_I,BR_N,CSR_N)
  val map = Array(
    // Load instructions
    LB    -> List(EXE_RES_LOAD, EXE_LB_OP, REG1_RS, REG2_IMM, REG1_E, REG2_N, WREG_E, IMM_I, BR_N, CSR_N),
    LH    -> List(EXE_RES_LOAD, EXE_LH_OP, REG1_RS, REG2_IMM, REG1_E, REG2_N, WREG_E, IMM_I, BR_N, CSR_N),
    LW    -> List(EXE_RES_LOAD, EXE_LW_OP, REG1_RS, REG2_IMM, REG1_E, REG2_N, WREG_E, IMM_I, BR_N, CSR_N),
    LBU   -> List(EXE_RES_LOAD, EXE_LBU_OP, REG1_RS, REG2_IMM, REG1_E, REG2_N, WREG_E, IMM_I, BR_N, CSR_N),
    LHU   -> List(EXE_RES_LOAD, EXE_LHU_OP, REG1_RS, REG2_IMM, REG1_E, REG2_N, WREG_E, IMM_I, BR_N, CSR_N),

    // Arithmetic operations
    ADDI  -> List(EXE_RES_ARITHMETIC, EXE_ADD_OP, REG1_RS, REG2_IMM, REG1_E, REG2_N, WREG_E, IMM_I, BR_N, CSR_N),
    SLTI  -> List(EXE_RES_ARITHMETIC, EXE_SLT_OP, REG1_RS, REG2_IMM, REG1_E, REG2_N, WREG_E, IMM_I, BR_N, CSR_N),
    SLTIU -> List(EXE_RES_ARITHMETIC, EXE_SLTU_OP, REG1_RS, REG2_IMM, REG1_E, REG2_N, WREG_E, IMM_I, BR_N, CSR_N),
    XORI  -> List(EXE_RES_LOGIC, EXE_XOR_OP, REG1_RS, REG2_IMM, REG1_E, REG2_N, WREG_E, IMM_I, BR_N, CSR_N),
    ORI   -> List(EXE_RES_LOGIC, EXE_OR_OP, REG1_RS, REG2_IMM, REG1_E, REG2_N, WREG_E, IMM_I, BR_N, CSR_N),
    ANDI  -> List(EXE_RES_LOGIC, EXE_AND_OP, REG1_RS, REG2_IMM, REG1_E, REG2_N, WREG_E, IMM_I, BR_N, CSR_N),
    SLLI  -> List(EXE_RES_SHIFT, EXE_SLL_OP, REG1_RS, REG2_IMM, REG1_E, REG2_N, WREG_E, IMM_I, BR_N, CSR_N),
    SRLI  -> List(EXE_RES_SHIFT, EXE_SRL_OP, REG1_RS, REG2_IMM, REG1_E, REG2_N, WREG_E, IMM_I, BR_N, CSR_N),
    SRAI  -> List(EXE_RES_SHIFT, EXE_SRA_OP, REG1_RS, REG2_IMM, REG1_E, REG2_N, WREG_E, IMM_I, BR_N, CSR_N),

    // R operations
    ADD   -> List(EXE_RES_ARITHMETIC, EXE_ADD_OP, REG1_RS, REG2_RS, REG1_E, REG2_E, WREG_E, IMM_R, BR_N, CSR_N),
    SUB   -> List(EXE_RES_ARITHMETIC, EXE_SUB_OP, REG1_RS, REG2_RS, REG1_E, REG2_E, WREG_E, IMM_R, BR_N, CSR_N),
    AND   -> List(EXE_RES_LOGIC, EXE_AND_OP, REG1_RS, REG2_RS, REG1_E, REG2_E, WREG_E, IMM_R, BR_N, CSR_N),
    OR    -> List(EXE_RES_LOGIC, EXE_OR_OP, REG1_RS, REG2_RS, REG1_E, REG2_E, WREG_E, IMM_R, BR_N, CSR_N),
    XOR   -> List(EXE_RES_LOGIC, EXE_XOR_OP, REG1_RS, REG2_RS, REG1_E, REG2_E, WREG_E, IMM_R, BR_N, CSR_N),
    SLL   -> List(EXE_RES_SHIFT, EXE_SLL_OP, REG1_RS, REG2_RS, REG1_E, REG2_E, WREG_E, IMM_R, BR_N, CSR_N),
    SRL   -> List(EXE_RES_SHIFT, EXE_SRL_OP, REG1_RS, REG2_RS, REG1_E, REG2_E, WREG_E, IMM_R, BR_N, CSR_N),
    SRA   -> List(EXE_RES_SHIFT, EXE_SRA_OP, REG1_RS, REG2_RS, REG1_E, REG2_E, WREG_E, IMM_R, BR_N, CSR_N),
    SLT   -> List(EXE_RES_ARITHMETIC, EXE_SLT_OP, REG1_RS, REG2_RS, REG1_E, REG2_E, WREG_E, IMM_R, BR_N, CSR_N),
    SLTU  -> List(EXE_RES_ARITHMETIC, EXE_SLTU_OP, REG1_RS, REG2_RS, REG1_E, REG2_E, WREG_E, IMM_R, BR_N, CSR_N),

    // Branch instructions
    BEQ   -> List(EXE_RES_BRANCH, EXE_ADD_OP, REG1_PC, REG2_IMM, REG1_E, REG2_E, WREG_N, IMM_B, BR_EQ, CSR_N),
    BNE   -> List(EXE_RES_BRANCH, EXE_ADD_OP, REG1_PC, REG2_IMM, REG1_E, REG2_E, WREG_N, IMM_B, BR_NE, CSR_N),
    BLT   -> List(EXE_RES_BRANCH, EXE_ADD_OP, REG1_PC, REG2_IMM, REG1_E, REG2_E, WREG_N, IMM_B, BR_LT, CSR_N),
    BLTU  -> List(EXE_RES_BRANCH, EXE_ADD_OP, REG1_PC, REG2_IMM, REG1_E, REG2_E, WREG_N, IMM_B, BR_LTU, CSR_N),
    BGE   -> List(EXE_RES_BRANCH, EXE_ADD_OP, REG1_PC, REG2_IMM, REG1_E, REG2_E, WREG_N, IMM_B, BR_GE, CSR_N),
    BGEU  -> List(EXE_RES_BRANCH, EXE_ADD_OP, REG1_PC, REG2_IMM, REG1_E, REG2_E, WREG_N, IMM_B, BR_GEU, CSR_N),

    // Jump instructions
    JAL   -> List(EXE_RES_JUMP, EXE_ADD_OP, REG1_PC, REG2_IMM, REG1_E, REG2_N, WREG_E, IMM_J, BR_E, CSR_N),
    JALR  -> List(EXE_RES_JUMP, EXE_ADD_OP, REG1_RS, REG2_IMM, REG1_E, REG2_N, WREG_E, IMM_I, BR_E, CSR_N),

    // Store instructions
    SB    -> List(EXE_RES_STORE, EXE_SB_OP, REG1_RS, REG2_RS, REG1_E, REG2_E, WREG_N, IMM_S, BR_N, CSR_N),
    SH    -> List(EXE_RES_STORE, EXE_SH_OP, REG1_RS, REG2_RS, REG1_E, REG2_E, WREG_N, IMM_S, BR_N, CSR_N),
    SW    -> List(EXE_RES_STORE, EXE_SW_OP, REG1_RS, REG2_RS, REG1_E, REG2_E, WREG_N, IMM_S, BR_N, CSR_N),

    // Other instructions
    LUI   -> List(EXE_RES_ARITHMETIC, EXE_SAVE_OP, REG1_PC, REG2_IMM, REG1_N, REG2_N, WREG_E, IMM_U, BR_N, CSR_N),
    AUIPC -> List(EXE_RES_ARITHMETIC, EXE_ADD_OP,  REG1_PC, REG2_IMM, REG1_N, REG2_N, WREG_E, IMM_U, BR_N, CSR_N),
    CSRRW -> List(EXE_RES_ARITHMETIC, EXE_SAVE_OP, REG1_RS, REG2_RS, REG1_E, REG2_N, WREG_E, IMM_Z, BR_N, CSR_RW),
    CSRRS -> List(EXE_RES_ARITHMETIC, EXE_SAVE_OP, REG1_RS, REG2_RS, REG1_E, REG2_N, WREG_E, IMM_Z, BR_N, CSR_RS),
    ECALL -> List(EXE_RES_XXX, EXE_SAVE_OP, REG1_PC, REG2_RS, REG1_N, REG2_N, WREG_N, IMM_Z, BR_E, CSR_ECALL),
    MRET  -> List(EXE_RES_XXX, EXE_SAVE_OP, REG1_PC, REG2_RS, REG1_N, REG2_N, WREG_N, IMM_Z, BR_E, CSR_MRET)
  )

}
