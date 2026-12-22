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
.section .monthreturn,"ax"
    b monthEpilogue
.section .yearnodomain,"ax"
    b.ne yearNoDomainEpilogue
.section .yearreturn,"ax"
    b yearEpilogue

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
    b checkMarker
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
3:  b dispatchNew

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
    b.ne checkNewAfter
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
    b.ne classifyNew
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

// ---------------------------------------------------------------------------
// School screen coverage: Week landscape, Month, Year and School announcements.
// ---------------------------------------------------------------------------
.section .schoolAlloc,"ax"
    b schoolAllocEntry
.section .schoolRet,"ax"
    b schoolReturn
.section .schoolWrap,"ax"
    b schoolWrapEntry

.section .weekLs1Alloc,"ax"
    b weekLs1AllocEntry
.section .weekLs1Ret,"ax"
    b weekLs1Return
.section .weekLs1Wrap,"ax"
    b weekLs1WrapEntry
.section .weekLs2Alloc,"ax"
    b weekLs2AllocEntry
.section .weekLs2Ret,"ax"
    b weekLs2Return
.section .weekLs2Wrap,"ax"
    b weekLs2WrapEntry
.section .weekLs3Alloc,"ax"
    b weekLs3AllocEntry
.section .weekLs3Ret,"ax"
    b weekLs3Return
.section .weekLs3Wrap,"ax"
    b weekLs3WrapEntry

.section .yearLsEAlloc,"ax"
    b yearLsEAllocEntry
.section .yearLsERet,"ax"
    b yearLsEReturn
.section .yearLsEWrap,"ax"
    b yearLsEWrapEntry
.section .yearLsMAlloc,"ax"
    b yearLsMAllocEntry
.section .yearLsMRet,"ax"
    b yearLsMReturn
.section .yearLsMWrap,"ax"
    b yearLsMWrapEntry

.section .yearPortOuterRet,"ax"
    b yearPortOuterReturn
.section .yearPortOuterWrap,"ax"
    b yearPortOuterWrapEntry
.section .yearPortPopPhysics,"ax"
    b yearPortPopPhysicsStub
.section .yearPortEAlloc,"ax"
    b yearPortEAllocEntry
.section .yearPortERet,"ax"
    b yearPortEReturn
.section .yearPortEWrap,"ax"
    b yearPortEWrapEntry

.section .monthERet,"ax"
    b monthEReturn
.section .monthEWrap,"ax"
    b monthEWrapEntry
.section .monthPRet,"ax"
    b monthPReturn
.section .monthPWrap,"ax"
    b monthPWrapEntry
.section .monthListPhysics,"ax"
    b monthListPhysicsStub

.section .afterAwait,"ax"
    b resumeHandler

.section .payload,"ax"
// ---------------------------------------------------------------------------
// Shared wrapper state
// fields: 0xf child, 0x13 target, 0x17 action, 0x1b indicator,
//         0x1f callback context, 0x23 options, 0x27 aux1, 0x2b aux2,
//         0x2f stage (Smi), 0x33 modes (Smi bits)
// mode Smi bits: 2 plain, 4 options, 8 closureRoot, 16 patchTarget,
//                32 singleChildPhysics, 64 noPhysics
// ---------------------------------------------------------------------------
.macro setlr addr
    movz x30, #((\addr) & 0xffff)
    movk x30, #(((\addr) >> 16) & 0xffff), lsl #16
.endm

commonDispatch:
    ldur w12, [x10, #0x2f]
    cmp w12, #2
    b.eq stage1
    cmp w12, #4
    b.eq stage2
    cmp w12, #6
    b.eq stage3
    cmp w12, #8
    b.eq stage4
    cmp w12, #10
    b.eq stage5
    cmp w12, #12
    b.eq stage6
    cmp w12, #14
    b.eq stage7
    b stage8

stage1:
    ldur w13, [x10, #0x33]
    tst w13, #2
    b.eq stage1skip
    mov w12, #4
    stur w12, [x10, #0x2f]
    b newScroll
stage1skip:
    mov w12, #6
    stur w12, [x10, #0x2f]
    b stage3

stage2:
    ldr x1, [x27, #0x57e8]
    stur w1, [x0, #0xb]
    add x1, x22, #0x30
    stur w1, [x0, #0xf]
    add x1, x27, #0x39, lsl #12
    ldr w1, [x1, #0x158]
    stur w1, [x0, #0x1f]
    ldur w1, [x10, #0xf]
    stur w1, [x0, #0x23]
    ldr x1, [x27, #0x6238]
    stur w1, [x0, #0x27]
    add x1, x27, #0x15, lsl #12
    ldr x1, [x1, #0xba8]
    stur w1, [x0, #0x2b]
    add x1, x27, #0x37, lsl #12
    ldr x1, [x1, #0x148]
    stur w1, [x0, #0x2f]
    stur w0, [x10, #0xf]
    mov w12, #6
    stur w12, [x10, #0x2f]
    b commonDispatch

stage3:
    ldur w13, [x10, #0x33]
    tst w13, #2
    b.ne stage3opts
    tst w13, #64
    b.ne stage3opts
    ldur w9, [x10, #0xf]
    add x9, x9, x28, lsl #32
    add x1, x27, #0x39, lsl #12
    ldr w1, [x1, #0x158]
    tst w13, #32
    b.ne 1f
    stur w1, [x9, #0x1b]
    b stage3opts
1:  stur w1, [x9, #0x1f]
stage3opts:
    tst w13, #4
    b.eq stage3indicator
    mov w12, #8
    stur w12, [x10, #0x2f]
    b allocSyncOptions
stage3indicator:
    mov w12, #12
    stur w12, [x10, #0x2f]
    b newIndicator

stage4:
    stur w0, [x10, #0x23]
    add x16, x22, #0x20
    str x16, [x15]
    mov x1, x0
    add x4, x27, #0x3d, lsl #12
    ldr x4, [x4, #0xaf0]
    mov w12, #10
    stur w12, [x10, #0x2f]
    b syncOptionsCtor

stage5:
    ldr x9, [x26, #0x78]
    ldr x9, [x9, #0x2b10]
    ldr x16, [x26, #0x90]
    cmp w9, w16
    b.ne 1f
    add x2, x27, #0x16, lsl #12
    ldr x2, [x2, #0xd68]
    b initLateStatic
1:  mov w12, #12
    stur w12, [x10, #0x2f]
    b newIndicator

stage6:
    ldur w1, [x10, #0xf]
    stur w1, [x0, #0xb]
    add x17, x27, #0x13, lsl #12
    ldr d0, [x17, #0x7d8]
    stur d0, [x0, #0xf]
    stur xzr, [x0, #0x17]
    stur w22, [x0, #0x1f]
    add x1, x27, #0x3f, lsl #12
    ldr x1, [x1, #0x718]
    stur w1, [x0, #0x2f]
    fmov d0, #2.5
    stur d0, [x0, #0x3b]
    add x1, x27, #0x44, lsl #12
    ldr x2, [x1, #0xf60]
    stur w2, [x0, #0x47]
    fmov d0, #2.0
    stur d0, [x0, #0x4b]
    ldr x2, [x1, #0xf68]
    stur w2, [x0, #0x43]
    stur w0, [x10, #0x1b]
    mov w12, #14
    stur w12, [x10, #0x2f]
    mov x1, #5
    b newContext

stage7:
    ldur w1, [x10, #0x17]
    stur w1, [x0, #0xf]
    ldur w1, [x10, #0x13]
    stur w1, [x0, #0x13]
    stur w22, [x0, #0x1b]
    ldur w1, [x10, #0x23]
    stur w1, [x0, #0x1f]
    stur w0, [x10, #0x1f]
    mov x3, x0
    add x1, x27, #0x44, lsl #12
    ldr x1, [x1, #0xf58]
    mov x2, #0x40
    mov w12, #16
    stur w12, [x10, #0x2f]
    b newClosure

stage8:
    ldur w2, [x10, #0x1b]
    add x2, x2, x28, lsl #32
    stur w0, [x2, #0x1f]
    ldur w13, [x10, #0x33]
    tst w13, #8
    b.eq 1f
    ldur w9, [x10, #0x27]
    add x9, x9, x28, lsl #32
    stur w22, [x9, #0x1f]
    mov w11, #0
    stur w11, [x9, #0x17]
1:  tst w13, #16
    b.eq 2f
    ldur w9, [x10, #0x2b]
    add x9, x9, x28, lsl #32
    ldur w11, [x10, #0x1b]
    stur w11, [x9, #0xf]
    ldur w0, [x10, #0x27]
    add x0, x0, x28, lsl #32
    b finishReturn
2:  ldur w0, [x10, #0x1b]
    add x0, x0, x28, lsl #32
finishReturn:
    mov sp, x29
    ldp x29, x30, [sp], #0x10
    ret

// ---------------------------------------------------------------------------
// Callback extensions
// ---------------------------------------------------------------------------
checkMarker:
    add x11, x27, #0x3d, lsl #12
    ldr x11, [x11, #0xad8]
    cmp w10, w11
    b.eq directSchool
    add x11, x27, #0x40, lsl #12
    ldr x11, [x11, #0x820]
    cmp w10, w11
    b.eq directWeek
    add x11, x27, #0x5c, lsl #12
    ldr x11, [x11, #0xcb8]
    cmp w10, w11
    b.eq lookupMonth
    add x11, x27, #0x40, lsl #12
    ldr x11, [x11, #0x830]
    cmp w10, w11
    b.eq lookupYear
    b timeline
directSchool:
    add w11, w22, #0x30
    stur w11, [x9, #0x17]
    ldur w1, [x9, #0x13]
    add x1, x1, x28, lsl #32
    add x4, x27, #0x3d, lsl #12
    ldr x4, [x4, #0xad8]
    b invoke
directWeek:
    add w11, w22, #0x30
    stur w11, [x9, #0x17]
    ldur w1, [x9, #0x13]
    add x1, x1, x28, lsl #32
    mov x4, x22
    b invoke
lookupMonth:
    stur w22, [x9, #0x17]
    ldur w1, [x9, #0x13]
    add x1, x1, x28, lsl #32
    add x16, x27, #0x5c, lsl #12
    ldr x16, [x16, #0xcb8]
    stp x1, x16, [x15]
    ldr x4, [x27, #0x1f8]
    b invoke
lookupYear:
    stur w22, [x9, #0x17]
    ldur w1, [x9, #0x13]
    add x1, x1, x28, lsl #32
    add x16, x27, #0x40, lsl #12
    ldr x16, [x16, #0x830]
    stp x1, x16, [x15]
    ldr x4, [x27, #0x1f8]
    b invoke

checkNewAfter:
    add x11, x27, #0x3d, lsl #12
    ldr x11, [x11, #0xad8]
    cmp w10, w11
    b.eq newAfter
    add x11, x27, #0x40, lsl #12
    ldr x11, [x11, #0x820]
    cmp w10, w11
    b.eq newAfter
    add x11, x27, #0x5c, lsl #12
    ldr x11, [x11, #0xcb8]
    cmp w10, w11
    b.eq newAfter
    add x11, x27, #0x40, lsl #12
    ldr x11, [x11, #0x830]
    cmp w10, w11
    b.eq newAfter
    b awaitResult
newAfter:
    ldur w11, [x9, #0x17]
    add x12, x22, #0x20
    cmp w11, w12
    b.eq awaitResult
    add x12, x22, #0x30
    cmp w11, w12
    b.eq awaitResult
    stur w0, [x9, #0x1b]
    add w12, w22, #0x20
    stur w12, [x9, #0x17]
    ldur w2, [x9, #0x1f]
    add x2, x2, x28, lsl #32
    ldr x1, [x26, #0x78]
    ldr x1, [x1, #0x2b10]
    ldr x4, [x27, #0x208]
    b invoke

dispatchNew:
    ldr x9, [x27, #0x208]
    cmp x4, x9
    b.eq dataSyncTarget
    add x9, x27, #0x3d, lsl #12
    ldr x9, [x9, #0xad8]
    cmp x4, x9
    b.eq schoolTarget
    add x9, x27, #0x5c, lsl #12
    ldr x9, [x9, #0xcb8]
    cmp x4, x9
    b.eq monthTarget
    add x9, x27, #0x40, lsl #12
    ldr x9, [x9, #0x830]
    cmp x4, x9
    b.eq yearTarget
    b reload
dataSyncTarget:
    b dataSyncComponent
schoolTarget:
    b schoolForceRefresh
monthTarget:
    b monthOnRefresh
yearTarget:
    b yearOnRefresh

classifyNew:
    add x9, x27, #0x3d, lsl #12
    ldr x9, [x9, #0xad8]
    cmp w10, w9
    b.eq classifyMark
    add x9, x27, #0x40, lsl #12
    ldr x9, [x9, #0x820]
    cmp w10, w9
    b.eq classifyMark
    add x9, x27, #0x5c, lsl #12
    ldr x9, [x9, #0xcb8]
    cmp w10, w9
    b.eq classifyMark
    add x9, x27, #0x40, lsl #12
    ldr x9, [x9, #0x830]
    cmp w10, w9
    b.eq classifyMark
    b callRefresh
classifyMark:
    mov x9, #1
    stur x9, [x29, #-8]
    b callRefresh

resumeHandler:
    ldur x9, [x29, #-0x10]
    cmp w9, w22
    b.eq resumeFinish
    ldur w10, [x9, #0xf]
    add x11, x27, #0x5c, lsl #12
    ldr x11, [x11, #0xcb8]
    cmp w10, w11
    b.eq maybeMonthYear
    add x11, x27, #0x40, lsl #12
    ldr x11, [x11, #0x830]
    cmp w10, w11
    b.eq maybeMonthYear
resumeFinish:
    mov x0, x22
    b asyncReturn
maybeMonthYear:
    ldur w11, [x9, #0x17]
    add x12, x22, #0x20
    cmp w11, w12
    b.ne resumeFinish
    add x12, x22, #0x30
    stur w12, [x9, #0x17]
    ldur w1, [x9, #0x1b]
    add x1, x1, x28, lsl #32
    ldur w4, [x9, #0xf]
    add x4, x4, x28, lsl #32
    b invoke

// ---------------------------------------------------------------------------
// School announcements: wrap the Screen body widget at BaseScreen build end.
// T=fp-0x28 raw, S=fp-8 tracked, screen/widget state rooted through BlocProvider.
// ---------------------------------------------------------------------------
schoolAllocEntry:
    stur xzr, [x29, #-0x28]
    setlr 0xc37c64
    b allocBlocProvider

schoolReturn:
    ldur w9, [x29, #-0x28]
    cbnz w9, 1f
    ldur x1, [x29, #-8]
    stur w1, [x0, #0x1b]
    add x1, x22, #0x20
    stur w1, [x0, #0x13]
    ldur x1, [x29, #-0x18]
    stur w1, [x0, #0xb]
    b schoolEpilogue
1:  cmp w9, #1
    b.ne 2f
    ldur x9, [x29, #-8]
    mov x11, x9
    ldur w11, [x9, #0xb]
    add x11, x11, x28, lsl #32
    stur w11, [x0, #0x2b]
    ldur w11, [x11, #0xf]
    stur w11, [x0, #0xf]
    ldur w11, [x9, #0x1b]
    stur w11, [x0, #0x13]
    stur w22, [x0, #0x1b]
    stur w22, [x0, #0x1f]
    stur w22, [x0, #0x23]
    add x9, x27, #0x3d, lsl #12
    ldr x9, [x9, #0xad8]
    stur w9, [x0, #0x17]
    ldur x9, [x29, #-8]
    stur w9, [x0, #0x27]
    mov w9, #2
    stur w9, [x0, #0x2f]
    mov w9, #80
    stur w9, [x0, #0x33]
    stur x0, [x29, #-8]
    mov w9, #2
    stur w9, [x29, #-0x28]
    mov x10, x0
    setlr 0xc37c64
    b commonDispatch
2:  ldur x10, [x29, #-8]
    setlr 0xc37c64
    b commonDispatch

schoolWrapEntry:
    stur x0, [x29, #-8]
    mov w9, #1
    stur w9, [x29, #-0x28]
    mov x1, #10
    setlr 0xc37c64
    b newContext

// ---------------------------------------------------------------------------
// Attendance week landscape branches: direct cubit from enclosing context.
// ---------------------------------------------------------------------------
weekLs1AllocEntry:
    stur xzr, [x29, #-0x10]
    setlr 0xdcf65c
    b allocCustomScroll
weekLs1Return:
    ldur w9, [x29, #-0x10]
    cbnz w9, 1f
    ldur x1, [x29, #-8]
    b weekLs1Continue
1:  cmp w9, #1
    b.ne 2f
    ldur x9, [x29, #-8]
    stur w9, [x0, #0xf]
    ldr x9, [x29, #0x48]
    ldur w9, [x9, #0x1f]
    add x9, x9, x28, lsl #32
    ldur w9, [x9, #0xf]
    stur w9, [x0, #0x13]
    add x9, x27, #0x40, lsl #12
    ldr x9, [x9, #0x820]
    stur w9, [x0, #0x17]
    stur w22, [x0, #0x1b]
    stur w22, [x0, #0x1f]
    stur w22, [x0, #0x23]
    stur w22, [x0, #0x27]
    stur w22, [x0, #0x2b]
    mov w9, #2
    stur w9, [x0, #0x2f]
    mov w9, #0
    stur w9, [x0, #0x33]
    stur x0, [x29, #-8]
    mov w9, #2
    stur w9, [x29, #-0x10]
    mov x10, x0
    setlr 0xdcf65c
    b commonDispatch
2:  ldur x10, [x29, #-8]
    setlr 0xdcf65c
    b commonDispatch
weekLs1WrapEntry:
    stur x0, [x29, #-8]
    mov w9, #1
    stur w9, [x29, #-0x10]
    mov x1, #10
    setlr 0xdcf65c
    b newContext

weekLs2AllocEntry:
    stur xzr, [x29, #-0x10]
    setlr 0xdd0638
    b allocCustomScroll
weekLs2Return:
    ldur w9, [x29, #-0x10]
    cbnz w9, 1f
    ldur x1, [x29, #-8]
    b weekLs2Continue
1:  cmp w9, #1
    b.ne 2f
    ldur x9, [x29, #-8]
    stur w9, [x0, #0xf]
    ldr x9, [x29, #0x40]
    ldur w9, [x9, #0x1f]
    add x9, x9, x28, lsl #32
    ldur w9, [x9, #0xf]
    stur w9, [x0, #0x13]
    add x9, x27, #0x40, lsl #12
    ldr x9, [x9, #0x820]
    stur w9, [x0, #0x17]
    stur w22, [x0, #0x1b]
    stur w22, [x0, #0x1f]
    stur w22, [x0, #0x23]
    stur w22, [x0, #0x27]
    stur w22, [x0, #0x2b]
    mov w9, #2
    stur w9, [x0, #0x2f]
    mov w9, #0
    stur w9, [x0, #0x33]
    stur x0, [x29, #-8]
    mov w9, #2
    stur w9, [x29, #-0x10]
    mov x10, x0
    setlr 0xdd0638
    b commonDispatch
2:  ldur x10, [x29, #-8]
    setlr 0xdd0638
    b commonDispatch
weekLs2WrapEntry:
    stur x0, [x29, #-8]
    mov w9, #1
    stur w9, [x29, #-0x10]
    mov x1, #10
    setlr 0xdd0638
    b newContext

weekLs3AllocEntry:
    stur xzr, [x29, #-0x10]
    setlr 0xdd193c
    b allocCustomScroll
weekLs3Return:
    ldur w9, [x29, #-0x10]
    cbnz w9, 1f
    ldur x1, [x29, #-8]
    b weekLs3Continue
1:  cmp w9, #1
    b.ne 2f
    ldur x9, [x29, #-8]
    stur w9, [x0, #0xf]
    ldr x9, [x29, #0x10]
    ldur w9, [x9, #0x1f]
    add x9, x9, x28, lsl #32
    ldur w9, [x9, #0xf]
    stur w9, [x0, #0x13]
    add x9, x27, #0x40, lsl #12
    ldr x9, [x9, #0x820]
    stur w9, [x0, #0x17]
    stur w22, [x0, #0x1b]
    stur w22, [x0, #0x1f]
    stur w22, [x0, #0x23]
    stur w22, [x0, #0x27]
    stur w22, [x0, #0x2b]
    mov w9, #2
    stur w9, [x0, #0x2f]
    mov w9, #0
    stur w9, [x0, #0x33]
    stur x0, [x29, #-8]
    mov w9, #2
    stur w9, [x29, #-0x10]
    mov x10, x0
    setlr 0xdd193c
    b commonDispatch
2:  ldur x10, [x29, #-8]
    setlr 0xdd193c
    b commonDispatch
weekLs3WrapEntry:
    stur x0, [x29, #-8]
    mov w9, #1
    stur w9, [x29, #-0x10]
    mov x1, #10
    setlr 0xdd193c
    b newContext

// ---------------------------------------------------------------------------
// Attendance year landscape branches.
// ---------------------------------------------------------------------------
yearLsEAllocEntry:
    stur xzr, [x29, #-0x10]
    setlr 0xdd6ea8
    b allocCustomScroll
yearLsEReturn:
    ldur w9, [x29, #-0x10]
    cbnz w9, 1f
    mov x1, x0
    b yearLsEContinue
1:  cmp w9, #1
    b.ne 2f
    ldur x9, [x29, #-0x18]
    stur w9, [x0, #0xf]
    ldr x9, [x29, #0x18]
    stur w9, [x0, #0x13]
    add x9, x27, #0x40, lsl #12
    ldr x9, [x9, #0x830]
    stur w9, [x0, #0x17]
    stur w22, [x0, #0x1b]
    stur w22, [x0, #0x1f]
    stur w22, [x0, #0x23]
    stur w22, [x0, #0x27]
    stur w22, [x0, #0x2b]
    mov w9, #2
    stur w9, [x0, #0x2f]
    mov w9, #4
    stur w9, [x0, #0x33]
    stur x0, [x29, #-0x18]
    mov w9, #2
    stur w9, [x29, #-0x10]
    mov x10, x0
    setlr 0xdd6ea8
    b commonDispatch
2:  ldur x10, [x29, #-0x18]
    setlr 0xdd6ea8
    b commonDispatch
yearLsEWrapEntry:
    stur x0, [x29, #-0x18]
    mov w9, #1
    stur w9, [x29, #-0x10]
    mov x1, #10
    setlr 0xdd6ea8
    b newContext

yearLsMAllocEntry:
    stur xzr, [x29, #-0x10]
    setlr 0xdd7248
    b newScroll
yearLsMReturn:
    ldur w9, [x29, #-0x10]
    cbnz w9, 1f
    ldr x1, [x27, #0x57e8]
    b yearLsMContinue
1:  cmp w9, #1
    b.ne 2f
    ldur x9, [x29, #-8]
    stur w9, [x0, #0xf]
    ldr x9, [x29, #0x18]
    stur w9, [x0, #0x13]
    add x9, x27, #0x40, lsl #12
    ldr x9, [x9, #0x830]
    stur w9, [x0, #0x17]
    stur w22, [x0, #0x1b]
    stur w22, [x0, #0x1f]
    stur w22, [x0, #0x23]
    stur w22, [x0, #0x27]
    stur w22, [x0, #0x2b]
    mov w9, #2
    stur w9, [x0, #0x2f]
    mov w9, #36
    stur w9, [x0, #0x33]
    stur x0, [x29, #-8]
    mov w9, #2
    stur w9, [x29, #-0x10]
    mov x10, x0
    setlr 0xdd7248
    b commonDispatch
2:  ldur x10, [x29, #-8]
    setlr 0xdd7248
    b commonDispatch
yearLsMWrapEntry:
    stur x0, [x29, #-8]
    mov w9, #1
    stur w9, [x29, #-0x10]
    mov x1, #10
    setlr 0xdd7248
    b newContext

// ---------------------------------------------------------------------------
// Attendance year portrait: outer BlocBuilder closure wraps list widget,
// empty branch list output gets a SingleChildScrollView, populated ListView
// physics is set in place.
// ---------------------------------------------------------------------------
yearPortOuterReturn:
    ldr x11, [x29, #0x20]
    ldur w12, [x11, #0x17]
    cmp w12, #2
    b.eq 1f
    cmp w12, #4
    b.eq 2f
    ldur x1, [x29, #-8]
    b yearPortOuterContinue
1:  ldur w9, [x11, #0x1f]
    stur w9, [x0, #0xf]
    ldr x9, [x29, #0x18]
    stur w9, [x0, #0x13]
    add x9, x27, #0x40, lsl #12
    ldr x9, [x9, #0x830]
    stur w9, [x0, #0x17]
    stur w22, [x0, #0x1b]
    stur w22, [x0, #0x1f]
    stur w22, [x0, #0x23]
    stur w11, [x0, #0x27]
    stur w22, [x0, #0x2b]
    mov w9, #2
    stur w9, [x0, #0x2f]
    mov w9, #76
    stur w9, [x0, #0x33]
    stur w0, [x11, #0x1f]
    mov w12, #4
    stur w12, [x11, #0x17]
    mov x10, x0
    setlr 0xbc6bc0
    b commonDispatch
2:  ldur w10, [x11, #0x1f]
    add x10, x10, x28, lsl #32
    setlr 0xbc6bc0
    b commonDispatch
yearPortOuterWrapEntry:
    ldr x11, [x29, #0x20]
    stur w0, [x11, #0x1f]
    mov w12, #2
    stur w12, [x11, #0x17]
    mov x1, #10
    setlr 0xbc6bc0
    b newContext

yearPortPopPhysicsStub:
    ldur x0, [x29, #-8]
    add x9, x27, #0x39, lsl #12
    ldr w9, [x9, #0x158]
    stur w9, [x0, #0x1b]
    b yearPortPopContinue

yearPortEAllocEntry:
    stur xzr, [x29, #-0x10]
    setlr 0xdd7d64
    b allocPadding
yearPortEReturn:
    ldur w9, [x29, #-0x10]
    cbnz w9, 1f
    mov x1, x0
    b yearPortEContinue
1:  ldr x1, [x27, #0x57e8]
    stur w1, [x0, #0xb]
    add x1, x22, #0x30
    stur w1, [x0, #0xf]
    add x1, x27, #0x39, lsl #12
    ldr w1, [x1, #0x158]
    stur w1, [x0, #0x1f]
    ldur w1, [x29, #-8]
    stur w1, [x0, #0x23]
    ldr x1, [x27, #0x6238]
    stur w1, [x0, #0x27]
    add x1, x27, #0x15, lsl #12
    ldr x1, [x1, #0xba8]
    stur w1, [x0, #0x2b]
    add x1, x27, #0x37, lsl #12
    ldr x1, [x1, #0x148]
    stur w1, [x0, #0x2f]
    b finishReturn
yearPortEWrapEntry:
    stur x0, [x29, #-8]
    mov w9, #1
    stur w9, [x29, #-0x10]
    setlr 0xdd7d64
    b newScroll

// ---------------------------------------------------------------------------
// Attendance month: outer BlocBuilder closure wraps both branches; empty uses
// a plain SingleChildScrollView wrapper, populated wraps the list widget.
// ---------------------------------------------------------------------------
monthEReturn:
    ldr x11, [x29, #0x20]
    ldur w12, [x11, #0x17]
    cmp w12, #2
    b.eq 1f
    cmp w12, #4
    b.eq 2f
    mov x1, x0
    b monthEContinue
1:  ldur w9, [x11, #0x1f]
    stur w9, [x0, #0xf]
    ldr x9, [x29, #0x18]
    stur w9, [x0, #0x13]
    add x9, x27, #0x5c, lsl #12
    ldr x9, [x9, #0xcb8]
    stur w9, [x0, #0x17]
    stur w22, [x0, #0x1b]
    stur w22, [x0, #0x1f]
    stur w22, [x0, #0x23]
    stur w11, [x0, #0x27]
    stur w22, [x0, #0x2b]
    mov w9, #2
    stur w9, [x0, #0x2f]
    mov w9, #14
    stur w9, [x0, #0x33]
    stur w0, [x11, #0x1f]
    mov w12, #4
    stur w12, [x11, #0x17]
    mov x10, x0
    setlr 0xdc85c0
    b commonDispatch
2:  ldur w10, [x11, #0x1f]
    add x10, x10, x28, lsl #32
    setlr 0xdc85c0
    b commonDispatch
monthEWrapEntry:
    ldr x11, [x29, #0x20]
    stur w0, [x11, #0x1f]
    mov w12, #2
    stur w12, [x11, #0x17]
    mov x1, #10
    setlr 0xdc85c0
    b newContext

monthPReturn:
    ldr x11, [x29, #0x20]
    ldur w12, [x11, #0x17]
    cmp w12, #2
    b.eq 1f
    cmp w12, #4
    b.eq 2f
    ldur x1, [x29, #-8]
    b monthPContinue
1:  ldur w9, [x11, #0x1f]
    stur w9, [x0, #0xf]
    ldr x9, [x29, #0x18]
    stur w9, [x0, #0x13]
    add x9, x27, #0x5c, lsl #12
    ldr x9, [x9, #0xcb8]
    stur w9, [x0, #0x17]
    stur w22, [x0, #0x1b]
    stur w22, [x0, #0x1f]
    stur w22, [x0, #0x23]
    stur w11, [x0, #0x27]
    stur w22, [x0, #0x2b]
    mov w9, #2
    stur w9, [x0, #0x2f]
    mov w9, #76
    stur w9, [x0, #0x33]
    stur w0, [x11, #0x1f]
    mov w12, #4
    stur w12, [x11, #0x17]
    mov x10, x0
    setlr 0xdc85f8
    b commonDispatch
2:  ldur w10, [x11, #0x1f]
    add x10, x10, x28, lsl #32
    setlr 0xdc85f8
    b commonDispatch
monthPWrapEntry:
    ldr x11, [x29, #0x20]
    stur w0, [x11, #0x1f]
    mov w12, #2
    stur w12, [x11, #0x17]
    mov x1, #10
    setlr 0xdc85f8
    b newContext

monthListPhysicsStub:
    ldur x0, [x29, #-0x10]
    add x9, x27, #0x39, lsl #12
    ldr w9, [x9, #0x158]
    stur w9, [x0, #0x1b]
    b monthListContinue
