; The inner loop runs 5 times for each of the 3 iterations of the outer one.
        .code
        daddi   r1, r0, 3
outer:  daddi   r2, r0, 5
inner:  daddi   r3, r3, 1
        daddi   r2, r2, -1
        bne     r2, r0, inner
        daddi   r1, r1, -1
        bne     r1, r0, outer
        syscall 0
