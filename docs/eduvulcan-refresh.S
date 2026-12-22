// eduVULCAN 1037, compressed pointers. Only the original mapped BLs may
// change LR. All paths in .payload are frameless and have no safepoints.
.section .empty,"ax"
    b wrapEmpty
.section .fallback,"ax"
    b loadFallback
.section .allocation,"ax"
    b saveBuilder
.global allocate
allocate:
    bl dispatch
    b allocated
.section .populated,"ax"
    b wrapList
.section .week1,"ax"
    b week1Entry
week1Scaffold:
    bl scaffoldStub
week1Return:
    b week1Dispatch
.section .week2,"ax"
    b week2Entry
week2Scaffold:
    bl scaffoldStub
week2Return:
    b week2Dispatch
.section .week3,"ax"
    b week3Entry
week3Scaffold:
    bl scaffoldStub
week3Return:
    b week3Dispatch
.section .weekforce,"ax"
    add x16, x22, #0x20
.section .weekreturn,"ax"
    b weekEpilogue

.section .payload,"ax"
// The allocator return PC e41c1c maps -8 and -0x18. Keep the controller
// and builder there for ListView. -0x10 holds the unboxed count throughout.
saveBuilder:
    stur x0, [x29, #-0x18]
    mov x9, #0
    b stage
loadFallback:
    ldr x0, [x27, #0x5e30]
wrapEmpty:
    mov x9, #1
    b saveChild
wrapList:
    ldur x0, [x29, #-0x20]
    add x1, x27, #0x39000
    ldr x1, [x1, #0x158]
    stur w1, [x0, #0x1b]
wrapScrollable:
    mov x9, #2
saveChild:
    stur x0, [x29, #-8]
    stur x22, [x29, #-0x18]
stage:
    stur x9, [x29, #-0x28]
    b allocate

dispatch:
    ldur x9, [x29, #-0x28]
    cbnz x9, 1f
    b newList
1:  cmp x9, #1
    b.ne 2f
    b newScroll
2:  cmp x9, #2
    b.ne 3f
    mov x1, #2
    b newContext
3:  cmp x9, #3
    b.ne 4f
    add x1, x27, #0x44000
    ldr x1, [x1, #0xf58]
    mov x2, #64
    ldur x3, [x29, #-0x18]
    b newClosure
4:  b newIndicator

allocated:
    ldur x9, [x29, #-0x28]
    cbnz x9, 1f
    stur x0, [x29, #-0x20]
    b constructList
1:  cmp x9, #1
    b.eq initScroll
    cmp x9, #2
    b.eq initContext
    cmp x9, #3
    b.eq saveClosure

    // Timeline RefreshIndicator defaults, with this child and callback.
    ldur x1, [x29, #-8]
    stur w1, [x0, #0xb]
    add x17, x27, #0x13000
    ldr d0, [x17, #0x7d8]
    stur d0, [x0, #0xf]
    stur xzr, [x0, #0x17]
    ldur x1, [x29, #-0x18]
    stur w1, [x0, #0x1f]
    add x1, x27, #0x3f000
    ldr x1, [x1, #0x718]
    stur w1, [x0, #0x2f]
    fmov d0, #2.5
    stur d0, [x0, #0x3b]
    add x1, x27, #0x44000
    ldr x2, [x1, #0xf60]
    stur w2, [x0, #0x47]
    fmov d0, #2.0
    stur d0, [x0, #0x4b]
    ldr x2, [x1, #0xf68]
    stur w2, [x0, #0x43]
    stur x0, [x29, #-0x20]
    add x1, x27, #0x37000
    ldr x1, [x1, #0x4d0]
    b expand

initScroll:
    ldr x1, [x27, #0x57e8]
    stur w1, [x0, #0xb]
    add x1, x22, #0x30
    stur w1, [x0, #0xf]
    add x1, x27, #0x39000
    ldr x1, [x1, #0x158]
    stur w1, [x0, #0x1f]
    ldur x1, [x29, #-8]
    stur w1, [x0, #0x23]
    ldr x1, [x27, #0x6238]
    stur w1, [x0, #0x27]
    add x1, x27, #0x15000
    ldr x1, [x1, #0xba8]
    stur w1, [x0, #0x2b]
    add x1, x27, #0x37000
    ldr x1, [x1, #0x148]
    stur w1, [x0, #0x2f]
    b wrapScrollable

initContext:
    add x1, x22, #0x20
    stur w1, [x0, #0xf]
    ldr x1, [x29, #0x18]
    stur w1, [x0, #0x13]
    mov x9, #3
    b retain
saveClosure:
    mov x9, #4
retain:
    stur x0, [x29, #-0x18]
    b stage

.section .callback,"ax"
    b callback
.section .invoke,"ax"
invoke:
    bl dispatchCallback
invoked:
    b afterCallback
.section .reload,"ax"
    b startReload
.section .limit,"ax"
    b limit
.section .resume,"ax"
    b resume
.section .sync,"ax"
    bl dispatchSync
synced:
    b afterSync
.section .options,"ax"
    b options
.section .rows,"ax"
    b rows

.section .payload,"ax"
// New callbacks carry canonical true (Messages) or false (week attendance)
// in their Context field_f instead of TimelineView.
callback:
    ldur x9, [x29, #-0x10]
    ldur w10, [x9, #0xf]
    add x11, x22, #0x20
    cmp w10, w11
    b.eq lookup
    add x11, x22, #0x30
    cmp w10, w11
    b.eq lookupWeek
    ldr x0, [x26, #0x78]
    b timeline
lookup:
    ldur w1, [x9, #0x13]
    add x1, x1, x28, lsl #32
    add x16, x27, #0x3e000
    ldr x16, [x16, #0x248]
    stp x1, x16, [x15]
    ldr x4, [x27, #0x1f8]
    b invoke
lookupWeek:
    ldur w1, [x9, #0x13]
    add x1, x1, x28, lsl #32
    add x16, x27, #0x40, lsl #12
    ldr x16, [x16, #0x820]
    stp x1, x16, [x15]
    ldr x4, [x27, #0x1f8]
    b invoke

dispatchCallback:
    add x9, x27, #0x14000
    ldr x9, [x9, #0x4d8]
    cmp x4, x9
    b.ne 1f
    b throttle
1:  ldr x9, [x27, #0x1f8]
    cmp x4, x9
    b.ne 2f
    b readCubit
2:  cmp x4, x22
    b.ne 3f
    b weekOnRefresh
3:  b reload

afterCallback:
    mov x1, x0
    ldur x9, [x29, #-0x10]
    cmp w9, w22
    b.eq awaitResult
    ldur w10, [x9, #0xf]
    add x11, x22, #0x20
    cmp w10, w11
    b.eq messagesReturn
    add x11, x22, #0x30
    cmp w10, w11
    b.ne awaitResult
    stur x22, [x29, #-0x10]
    str x22, [x15]
    mov x4, x22
    b invoke
messagesReturn:
    stur x22, [x29, #-0x10]
    str x22, [x15]
    ldr x4, [x27, #0x348]
    b invoke
awaitResult:
    b awaitCallback

// Caller PCs are compared before any suspension. No other caller, even
// one passing force=true, may enter the two-await path.
.macro checkCaller pc
    ldr x9, [x29, #8]
    adrp x10, \pc
    add x10, x10, :lo12:\pc
    cmp x9, x10
.endm

startReload:
    checkCaller invoked
    b.eq manual
    ldur x4, [x29, #-0x18]
    b normalReload
manual:
    stur x5, [x29, #-0x68]
    ldur w9, [x1, #0x13]
    add x9, x9, x28, lsl #32
    stur x9, [x29, #-0x20]
    add x9, x22, #0x20
    stur x9, [x29, #-0x10]
    b loadedCount

.macro checkPhase value
    ldur x9, [x29, #-0x10]
    add x10, x22, #\value
    cmp w9, w10
.endm

limit:
    checkPhase 0x20
    b.eq 1f
    ldur x0, [x29, #-0x18]
    b normalLimit
1:  stur x5, [x29, #-0x50]
    b offsetZero

// A nullable integer is an ordinary reload. True awaits the dataset,
// false awaits the worker. Do not lose the dataset in the second await.
resume:
    checkPhase 0x20
    b.eq validate
    add x10, x22, #0x30
    cmp w9, w10
    b.eq validate
dataset:
    mov x1, x0
    b saveDataset

dispatchSync:
    checkPhase 0x20
    b.eq 1f
    b enqueue
1:  b blocking
afterSync:
    checkPhase 0x20
    b.eq 1f
    ldur x2, [x29, #-0x58]
    b normalOffset
1:  add x9, x22, #0x30
    stur x9, [x29, #-0x10]
    mov x1, x0
    b awaitAgain

options:
    checkCaller synced
    b.ne 1f
    add x9, x22, #0x20
    stur w9, [x5, #0x17]
1:  b withOptions

rows:
    checkPhase 0x30
    b.ne publish
    mov x9, x22
// x9 = true for dataset, false for worker, null for rows. Reload all
// references from mapped slots after each await, including the cubit.
validate:
    cmp w0, w22
    b.eq abandon
    ldur x10, [x29, #-0x28]
    ldur w11, [x10, #0x13]
    ldur x12, [x29, #-0x20]
    cmp w11, w12
    b.ne abandon
    ldur w11, [x10, #0xf]
    ldr x12, [x26, #0x90]
    cmp w11, w12
    b.eq abandon
    cmp w11, w22
    b.eq abandon
    add x11, x11, x28, lsl #32
    ldur w12, [x11, #0x13]
    tbnz w12, #2, abandon
    add x10, x22, #0x20
    cmp w9, w10
    b.eq dataset
    cmp w9, w22
    b.eq accepted
    b readRows
abandon:
    b finish
accepted:
    stur x22, [x29, #-0x10]
    stur x22, [x29, #-0x20]
publish:
    mov x3, x0
    b copyState

// RefreshIndicator receives Future<void?>. Handle errors outside the
// worker too (including provider lookup), before normal whenComplete.
// At b3fdc0 only -8 is untracked. The caller no longer needs its State
// there. Keep the completion context at -0x10 and tagged argument at SP.
.section .completion,"ax"
    b classify
callRefresh:
    blr x2
    b returned
.section .payload,"ax"
classify:
    ldur x2, [x0, #7]
    stur xzr, [x29, #-8]
    add x9, x27, #0x44000
    ldr x9, [x9, #0xf58]
    ldur w10, [x0, #0x1b]
    cmp w10, w9
    b.ne 1f
    ldur w9, [x0, #0x1f]
    add x9, x9, x28, lsl #32
    ldur w10, [x9, #0xf]
    add x9, x22, #0x20
    cmp w10, w9
    b.eq 2f
    add x9, x22, #0x30
    cmp w10, w9
    b.ne 1f
2:  mov x9, #1
    stur x9, [x29, #-8]
1:  b callRefresh
returned:
    ldur x9, [x29, #-8]
    cbz x9, continueCompletion
    stur xzr, [x29, #-8]
    mov x1, x0
    adr x2, attachHandler
    b callRefresh
attachHandler:
    add x2, x27, #0x21000
    ldr x2, [x2, #0xd98] // FutureExtensions._ignore(Object?, [Object?])
    ldr x4, [x27, #0x208]
    b catchError
continueCompletion:
    ldur x3, [x29, #-0x10]
    b complete

// School attendance weekly portrait branches: wrap each SingleChildScrollView
// in a RefreshIndicator whose Context marker is canonical false.
week1Entry:
    stur w2, [x1, #0x2f]
    add x9, x27, #0x39, lsl #12
    ldr w9, [x9, #0x158]
    stur w9, [x1, #0x1f]
    mov x9, #1
    stur x9, [x29, #-0x28]
    adrp x30, week1Return
    add x30, x30, :lo12:week1Return
    b newIndicator
week1Dispatch:
    ldur x9, [x29, #-0x28]
    cmp x9, #1
    b.eq week1Stage1
    cmp x9, #2
    b.eq week1Stage2
    cmp x9, #3
    b.eq week1Stage3
    b week1Done
week1Stage1:
    ldur x1, [x29, #-0x10]
    stur w1, [x0, #0xb]
    add x17, x27, #0x13, lsl #12
    ldr d0, [x17, #0x7d8]
    stur d0, [x0, #0xf]
    stur xzr, [x0, #0x17]
    add x1, x27, #0x3f000
    ldr x1, [x1, #0x718]
    stur w1, [x0, #0x2f]
    fmov d0, #2.5
    stur d0, [x0, #0x3b]
    add x1, x27, #0x44000
    ldr x2, [x1, #0xf60]
    stur w2, [x0, #0x47]
    fmov d0, #2.0
    stur d0, [x0, #0x4b]
    ldr x2, [x1, #0xf68]
    stur w2, [x0, #0x43]
    stur x0, [x29, #-0x10]
    ldr x9, [x29, #0x48]
    ldur w9, [x9, #0x1f]
    add x9, x9, x28, lsl #32
    ldur w9, [x9, #0xf]
    add x9, x9, x28, lsl #32
    stur w9, [x0, #0x1f]
    mov x9, #2
    stur x9, [x29, #-0x28]
    adrp x30, week1Return
    add x30, x30, :lo12:week1Return
    mov x1, #2
    b newContext
week1Stage2:
    add x10, x22, #0x30
    stur w10, [x0, #0xf]
    ldur x9, [x29, #-0x10]
    ldur w1, [x9, #0x1f]
    add x1, x1, x28, lsl #32
    stur w1, [x0, #0x13]
    stur w0, [x9, #0x1f]
    mov x9, #3
    stur x9, [x29, #-0x28]
    adrp x30, week1Return
    add x30, x30, :lo12:week1Return
    add x1, x27, #0x44, lsl #12
    ldr x1, [x1, #0xf58]
    mov x2, #0x40
    ldur x3, [x29, #-0x10]
    ldur w3, [x3, #0x1f]
    add x3, x3, x28, lsl #32
    b newClosure
week1Stage3:
    ldur x9, [x29, #-0x10]
    stur w0, [x9, #0x1f]
    mov x9, #4
    stur x9, [x29, #-0x28]
    b week1Scaffold
week1Done:
    ldur x1, [x29, #-0x10]
    b week1Body

week2Entry:
    stur w2, [x1, #0x2f]
    add x9, x27, #0x39, lsl #12
    ldr w9, [x9, #0x158]
    stur w9, [x1, #0x1f]
    mov x9, #1
    stur x9, [x29, #-0x28]
    adrp x30, week2Return
    add x30, x30, :lo12:week2Return
    b newIndicator
week2Dispatch:
    ldur x9, [x29, #-0x28]
    cmp x9, #1
    b.eq week2Stage1
    cmp x9, #2
    b.eq week2Stage2
    cmp x9, #3
    b.eq week2Stage3
    b week2Done
week2Stage1:
    ldur x1, [x29, #-8]
    stur w1, [x0, #0xb]
    add x17, x27, #0x13, lsl #12
    ldr d0, [x17, #0x7d8]
    stur d0, [x0, #0xf]
    stur xzr, [x0, #0x17]
    add x1, x27, #0x3f000
    ldr x1, [x1, #0x718]
    stur w1, [x0, #0x2f]
    fmov d0, #2.5
    stur d0, [x0, #0x3b]
    add x1, x27, #0x44000
    ldr x2, [x1, #0xf60]
    stur w2, [x0, #0x47]
    fmov d0, #2.0
    stur d0, [x0, #0x4b]
    ldr x2, [x1, #0xf68]
    stur w2, [x0, #0x43]
    stur x0, [x29, #-8]
    ldr x9, [x29, #0x40]
    ldur w9, [x9, #0x1f]
    add x9, x9, x28, lsl #32
    ldur w9, [x9, #0xf]
    add x9, x9, x28, lsl #32
    stur w9, [x0, #0x1f]
    mov x9, #2
    stur x9, [x29, #-0x28]
    adrp x30, week2Return
    add x30, x30, :lo12:week2Return
    mov x1, #2
    b newContext
week2Stage2:
    add x10, x22, #0x30
    stur w10, [x0, #0xf]
    ldur x9, [x29, #-8]
    ldur w1, [x9, #0x1f]
    add x1, x1, x28, lsl #32
    stur w1, [x0, #0x13]
    stur w0, [x9, #0x1f]
    mov x9, #3
    stur x9, [x29, #-0x28]
    adrp x30, week2Return
    add x30, x30, :lo12:week2Return
    add x1, x27, #0x44, lsl #12
    ldr x1, [x1, #0xf58]
    mov x2, #0x40
    ldur x3, [x29, #-8]
    ldur w3, [x3, #0x1f]
    add x3, x3, x28, lsl #32
    b newClosure
week2Stage3:
    ldur x9, [x29, #-8]
    stur w0, [x9, #0x1f]
    mov x9, #4
    stur x9, [x29, #-0x28]
    b week2Scaffold
week2Done:
    ldur x1, [x29, #-8]
    b week2Body

week3Entry:
    stur w2, [x1, #0x2f]
    add x9, x27, #0x39, lsl #12
    ldr w9, [x9, #0x158]
    stur w9, [x1, #0x1f]
    mov x9, #1
    stur x9, [x29, #-0x28]
    adrp x30, week3Return
    add x30, x30, :lo12:week3Return
    b newIndicator
week3Dispatch:
    ldur x9, [x29, #-0x28]
    cmp x9, #1
    b.eq week3Stage1
    cmp x9, #2
    b.eq week3Stage2
    cmp x9, #3
    b.eq week3Stage3
    b week3Done
week3Stage1:
    ldur x1, [x29, #-8]
    stur w1, [x0, #0xb]
    add x17, x27, #0x13, lsl #12
    ldr d0, [x17, #0x7d8]
    stur d0, [x0, #0xf]
    stur xzr, [x0, #0x17]
    add x1, x27, #0x3f000
    ldr x1, [x1, #0x718]
    stur w1, [x0, #0x2f]
    fmov d0, #2.5
    stur d0, [x0, #0x3b]
    add x1, x27, #0x44000
    ldr x2, [x1, #0xf60]
    stur w2, [x0, #0x47]
    fmov d0, #2.0
    stur d0, [x0, #0x4b]
    ldr x2, [x1, #0xf68]
    stur w2, [x0, #0x43]
    stur x0, [x29, #-8]
    ldr x9, [x29, #0x10]
    ldur w9, [x9, #0x1f]
    add x9, x9, x28, lsl #32
    ldur w9, [x9, #0xf]
    add x9, x9, x28, lsl #32
    stur w9, [x0, #0x1f]
    mov x9, #2
    stur x9, [x29, #-0x28]
    adrp x30, week3Return
    add x30, x30, :lo12:week3Return
    mov x1, #2
    b newContext
week3Stage2:
    add x10, x22, #0x30
    stur w10, [x0, #0xf]
    ldur x9, [x29, #-8]
    ldur w1, [x9, #0x1f]
    add x1, x1, x28, lsl #32
    stur w1, [x0, #0x13]
    stur w0, [x9, #0x1f]
    mov x9, #3
    stur x9, [x29, #-0x28]
    adrp x30, week3Return
    add x30, x30, :lo12:week3Return
    add x1, x27, #0x44, lsl #12
    ldr x1, [x1, #0xf58]
    mov x2, #0x40
    ldur x3, [x29, #-8]
    ldur w3, [x3, #0x1f]
    add x3, x3, x28, lsl #32
    b newClosure
week3Stage3:
    ldur x9, [x29, #-8]
    stur w0, [x9, #0x1f]
    mov x9, #4
    stur x9, [x29, #-0x28]
    b week3Scaffold
week3Done:
    ldur x1, [x29, #-8]
    b week3Body
