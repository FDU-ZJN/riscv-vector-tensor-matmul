    .section .text.entry
    .globl _start
_start:
    lui   t0, 0x80001
    addi  t1, zero, 5
    sw    t1, 0(t0)
    lw    t2, 0(t0)
    bne   t1, t2, fail

    addi  t3, zero, 9
    addi  t4, t3, 7
    addi  a0, zero, 0
    beq   t4, zero, fail
    ebreak

fail:
    addi  a0, zero, 1
    ebreak
