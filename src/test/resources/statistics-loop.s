; 10 iterations: the branch is taken 9 times.
.data
a: .word 6
r: .space 8
.code
      daddi r10,r0,10
loop: ld r1,a(r0)
      dadd r3,r1,r1
      sd r3,r(r0)
      daddi r10,r10,-1
      bnez r10,loop
      nop
      halt
