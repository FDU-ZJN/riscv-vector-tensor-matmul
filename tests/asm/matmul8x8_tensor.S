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
    la      s0, mat_a
    la      s1, mat_b
    la      s2, mat_c

    tload   x0, s0
    tload   x1, s1
    tload   x2, s2
    tmma
    tstore  s2

    li      a0, 0
    ebreak

    .section .data
mat_a:
    .word 1, 2, 3, 4, 5, 6, 7, 8
    .word 2, 3, 4, 5, 6, 7, 8, 9
    .word 3, 4, 5, 6, 7, 8, 9, 10
    .word 4, 5, 6, 7, 8, 9, 10, 11
    .word 5, 6, 7, 8, 9, 10, 11, 12
    .word 6, 7, 8, 9, 10, 11, 12, 13
    .word 7, 8, 9, 10, 11, 12, 13, 14
    .word 8, 9, 10, 11, 12, 13, 14, 15

mat_b:
    .word 1, 0, 2, 1, 0, 1, 2, 0
    .word 0, 1, 1, 0, 2, 1, 0, 2
    .word 2, 1, 0, 1, 1, 0, 1, 2
    .word 1, 0, 1, 2, 0, 2, 1, 0
    .word 0, 2, 1, 0, 1, 1, 2, 1
    .word 1, 1, 0, 2, 1, 0, 1, 1
    .word 2, 0, 1, 1, 2, 1, 0, 1
    .word 0, 2, 2, 0, 1, 1, 1, 0

mat_c:
    .space 256
