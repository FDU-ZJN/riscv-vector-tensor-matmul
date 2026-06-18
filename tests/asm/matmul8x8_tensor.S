    .option norvc
    .section .text.entry
    .globl _start

    .macro tload slot, base
    .insn i 0x0b, 0, \slot, \base, 0
    .endm

    .macro tstore base
    .insn i 0x0b, 1, x0, \base, 0
    .endm

    .macro tmma
    .insn i 0x0b, 2, x0, x0, 0
    .endm

_start:
    la      s0, mat_a_tiles
    la      s1, mat_b_tiles
    la      s2, mat_c_tiles
    li      s3, 0

tile_i:
    li      s4, 0

tile_j:
    slli    t0, s3, 1
    add     t0, t0, s4
    slli    t0, t0, 6
    add     t1, s2, t0
    tload   x2, t1
    li      s5, 0

tile_k:
    slli    t2, s3, 1
    add     t2, t2, s5
    slli    t2, t2, 6
    add     t3, s0, t2

    slli    t2, s5, 1
    add     t2, t2, s4
    slli    t2, t2, 6
    add     t4, s1, t2

    tload   x0, t3
    tload   x1, t4
    tmma

    addi    s5, s5, 1
    li      t5, 2
    bne     s5, t5, tile_k

    tstore  t1
    addi    s4, s4, 1
    li      t5, 2
    bne     s4, t5, tile_j

    addi    s3, s3, 1
    li      t5, 2
    bne     s3, t5, tile_i

    li      a0, 0
    ebreak

    .section .data
    .balign 32
mat_a_tiles:
    .word 1, 2, 3, 4, 2, 3, 4, 5, 3, 4, 5, 6, 4, 5, 6, 7
    .word 5, 6, 7, 8, 6, 7, 8, 9, 7, 8, 9, 10, 8, 9, 10, 11
    .word 5, 6, 7, 8, 6, 7, 8, 9, 7, 8, 9, 10, 8, 9, 10, 11
    .word 9, 10, 11, 12, 10, 11, 12, 13, 11, 12, 13, 14, 12, 13, 14, 15

    .balign 32
mat_b_tiles:
    .word 1, 0, 2, 1, 0, 1, 1, 0, 2, 1, 0, 1, 1, 0, 1, 2
    .word 0, 1, 2, 0, 2, 1, 0, 2, 1, 0, 1, 2, 0, 2, 1, 0
    .word 0, 2, 1, 0, 1, 1, 0, 2, 2, 0, 1, 1, 0, 2, 2, 0
    .word 1, 1, 2, 1, 1, 0, 1, 1, 2, 1, 0, 1, 1, 1, 1, 0

    .balign 32
mat_c_tiles:
    .space 256
