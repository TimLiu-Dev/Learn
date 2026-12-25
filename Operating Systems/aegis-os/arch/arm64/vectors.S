.section .text
.extern el0_sync_handler
.extern trap_panic

.macro SAVE_PT_REGS
  sub sp, sp, #272
  stp x0,  x1,  [sp, #16 * 0]
  stp x2,  x3,  [sp, #16 * 1]
  stp x4,  x5,  [sp, #16 * 2]
  stp x6,  x7,  [sp, #16 * 3]
  stp x8,  x9,  [sp, #16 * 4]
  stp x10, x11, [sp, #16 * 5]
  stp x12, x13, [sp, #16 * 6]
  stp x14, x15, [sp, #16 * 7]
  stp x16, x17, [sp, #16 * 8]
  stp x18, x19, [sp, #16 * 9]
  stp x20, x21, [sp, #16 * 10]
  stp x22, x23, [sp, #16 * 11]
  stp x24, x25, [sp, #16 * 12]
  stp x26, x27, [sp, #16 * 13]
  stp x28, x29, [sp, #16 * 14]
  mrs x21, elr_el1
  mrs x22, spsr_el1
  stp x30, x21, [sp, #16 * 15]
  str x22,      [sp, #16 * 16]
.endm

.macro RESTORE_PT_REGS
  ldr x22,      [sp, #16 * 16]
  ldp x30, x21, [sp, #16 * 15]
  msr spsr_el1, x22
  msr elr_el1,  x21
  ldp x28, x29, [sp, #16 * 14]
  ldp x26, x27, [sp, #16 * 13]
  ldp x24, x25, [sp, #16 * 12]
  ldp x22, x23, [sp, #16 * 11]
  ldp x20, x21, [sp, #16 * 10]
  ldp x18, x19, [sp, #16 * 9]
  ldp x16, x17, [sp, #16 * 8]
  ldp x14, x15, [sp, #16 * 7]
  ldp x12, x13, [sp, #16 * 6]
  ldp x10, x11, [sp, #16 * 5]
  ldp x8,  x9,  [sp, #16 * 4]
  ldp x6,  x7,  [sp, #16 * 3]
  ldp x4,  x5,  [sp, #16 * 2]
  ldp x2,  x3,  [sp, #16 * 1]
  ldp x0,  x1,  [sp, #16 * 0]
  add sp, sp, #272
.endm

/*
 * Each vector slot is 0x80 bytes: room for 32 instructions. Saving and
 * restoring pt_regs needs more than that, so every slot only branches to
 * code that lives after the table.
 */
.macro VECTOR target
  .balign 0x80
  b \target
.endm

.align 11
.global vectors
vectors:
  /* 0x000: Current EL with SP0 */
  VECTOR exc_unhandled
  VECTOR exc_unhandled
  VECTOR exc_unhandled
  VECTOR exc_unhandled

  /* 0x200: Current EL with SPx (the kernel itself) */
  VECTOR exc_unhandled      /* 0x200 sync: a bug in kernel code */
  VECTOR exc_unhandled      /* 0x280 IRQ: Milestone 1 goes here */
  VECTOR exc_unhandled
  VECTOR exc_unhandled

  /* 0x400: Lower EL using AArch64 (user space) */
  VECTOR el0_sync           /* 0x400 sync: SVC #0 and user faults */
  VECTOR exc_unhandled      /* 0x480 IRQ: Milestone 1 goes here */
  VECTOR exc_unhandled
  VECTOR exc_unhandled

  /* 0x600: Lower EL using AArch32 */
  VECTOR exc_unhandled
  VECTOR exc_unhandled
  VECTOR exc_unhandled
  VECTOR exc_unhandled

el0_sync:
  SAVE_PT_REGS
  mov x0, sp
  bl el0_sync_handler
  RESTORE_PT_REGS
  eret

/* Print the fault registers and stop. Never returns. */
exc_unhandled:
  SAVE_PT_REGS
  mov x0, sp
  bl trap_panic
