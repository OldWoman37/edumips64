; A taken and a not taken forward branch, a not taken backward one, a jump and a call.
        .code
        daddi   r1, r0, 1
back:   daddi   r2, r2, 1
        beq     r1, r0, skip
        bne     r1, r0, skip
        daddi   r2, r2, 100
skip:   beq     r1, r0, back
        j       next
        daddi   r2, r2, 100
next:   jal     end
        daddi   r2, r2, 100
end:    syscall 0
