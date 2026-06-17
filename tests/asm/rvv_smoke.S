    .option norvc
    .option arch, +v
    .section .text.entry
    .globl _start
_start:
    li    t0, 8
    vsetvli t1, t0, e32, m1, ta, ma

    la    a0, vec_a
    la    a1, vec_b
    la    a2, vec_mul_out
    la    a3, vec_out
    la    a4, vec_ref
    la    a6, vec_mul_ref

    vle32.v v1, (a0)
    vle32.v v2, (a1)
    vadd.vv v3, v1, v2
    vse32.v v3, (a3)

    li    t2, 8
check_loop:
    lw    t3, 0(a3)
    lw    t4, 0(a4)
    bne   t3, t4, fail
    addi  a3, a3, 4
    addi  a4, a4, 4
    addi  t2, t2, -1
    bnez  t2, check_loop

    vmul.vv v4, v1, v2
    vse32.v v4, (a2)
    li    t2, 8
mul_check_loop:
    lw    t3, 0(a2)
    lw    t4, 0(a6)
    bne   t3, t4, fail
    addi  a2, a2, 4
    addi  a6, a6, 4
    addi  t2, t2, -1
    bnez  t2, mul_check_loop

    li    a0, 0
    ebreak

fail:
    li    a0, 1
    ebreak

    .section .data
vec_a:
    .word 1, 2, 3, 4, 5, 6, 7, 8
vec_b:
    .word 8, 7, 6, 5, 4, 3, 2, 1
vec_out:
    .word 0, 0, 0, 0, 0, 0, 0, 0
vec_ref:
    .word 9, 9, 9, 9, 9, 9, 9, 9
vec_mul_out:
    .word 0, 0, 0, 0, 0, 0, 0, 0
vec_mul_ref:
    .word 8, 14, 18, 20, 20, 18, 14, 8
