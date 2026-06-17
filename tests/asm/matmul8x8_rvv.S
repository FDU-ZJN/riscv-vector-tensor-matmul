    .option norvc
    .option arch, +v
    .section .text.entry
    .globl _start
_start:
    li      t0, 8
    vsetvli t1, t0, e32, m1, ta, ma

    la      s0, mat_a
    la      s1, mat_bt
    la      s2, mat_c
    li      s5, 8

outer_i:
    mv      t2, s1
    mv      t3, s2
    mv      a0, s0
    li      t4, 8
    vle32.v v3, (t3)

inner_k:
    lw      t5, 0(a0)
    vle32.v v2, (t2)
    vmacc.vx v3, t5, v2
    addi    a0, a0, 4
    addi    t2, t2, 32
    addi    t4, t4, -1
    bnez    t4, inner_k

    vse32.v v3, (t3)
    lw      zero, 0(t3)

    addi    s0, s0, 32
    addi    s2, s2, 32
    addi    s5, s5, -1
    bnez    s5, outer_i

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
mat_bt:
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
