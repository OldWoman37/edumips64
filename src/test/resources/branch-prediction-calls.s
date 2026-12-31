; Calls a function from two places, 3 times each. The function returns immediately,
; so the return address is used right after it is written.
        .code
        daddi   r1, r0, 3
loop:   jal     func
        daddi   r2, r2, 1
        jal     func
        daddi   r2, r2, 10
        daddi   r1, r1, -1
        bne     r1, r0, loop
        syscall 0
func:   jr      r31
