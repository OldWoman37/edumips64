; Loop with the test at the top, that runs 10 times.
        .code
        daddi   r1, r0, 10
loop:   beq     r1, r0, done
        daddi   r1, r1, -1
        daddi   r2, r2, 1
        j       loop
done:   syscall 0
