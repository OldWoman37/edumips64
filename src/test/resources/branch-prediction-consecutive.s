; Branches and calls that are followed by a backward branch that is already in the
; branch target buffer when they are executed again.
        .code
        daddi   r1, r0, 3
loop:   daddi   r1, r1, -1
        daddi   r2, r2, 1
        beq     r1, r0, out
        b       loop
        daddi   r2, r2, 100
out:    daddi   r4, r0, 2
again:  daddi   r4, r4, -1
        jal     func
        bne     r4, r0, again
        syscall 0
func:   daddi   r5, r5, 1
        jr      r31
