; Loop that runs 10 times. It is so short that its first instruction is still in
; the pipeline when it is fetched again.
        .code
        daddi   r1, r0, 10
loop:   daddi   r1, r1, -1
        bne     r1, r0, loop
        daddi   r2, r0, 1
        syscall 0
