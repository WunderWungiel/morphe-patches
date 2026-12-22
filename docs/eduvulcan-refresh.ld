/* Original arm64-v8a libapp.so, version code 1037. Link only for extraction. */
ENTRY(allocate)
SECTIONS {
    .options    0x87c95c : { *(.options) }
    .completion 0xb3fdb8 : { *(.completion) }
    .reload     0xb87a34 : { *(.reload) }
    .limit      0xb87b60 : { *(.limit) }
    .resume     0xb87c6c : { *(.resume) }
    .sync       0xb87c78 : { *(.sync) }
    .rows       0xb87cc0 : { *(.rows) }
    .week1      0xc0fc48 : { *(.week1) }
    .week2      0xc106a8 : { *(.week2) }
    .week3      0xc113ec : { *(.week3) }
    .empty      0xe41b14 : { *(.empty) }
    .fallback   0xe41ba4 : { *(.fallback) }
    .allocation 0xe41c14 : { *(.allocation) }
    .populated  0xe41c40 : { *(.populated) }
    .callback   0xe46448 : { *(.callback) }
    .invoke     0xe464d0 : { *(.invoke) }
.yearPortOuterRet 0xbc6bc0 : { *(.yearPortOuterRet) }
.yearPortOuterWrap 0xbc6bc8 : { *(.yearPortOuterWrap) }
.schoolAlloc 0xc37c60 : { *(.schoolAlloc) }
.schoolRet   0xc37c64 : { *(.schoolRet) }
.schoolWrap  0xc37c7c : { *(.schoolWrap) }
.monthListPhysics 0xd673b8 : { *(.monthListPhysics) }
.monthERet 0xdc85c0 : { *(.monthERet) }
.monthEWrap 0xdc85d8 : { *(.monthEWrap) }
.monthPRet 0xdc85f8 : { *(.monthPRet) }
.monthPWrap 0xdc8600 : { *(.monthPWrap) }
.weekLs1Alloc 0xdcf658 : { *(.weekLs1Alloc) }
.weekLs1Ret   0xdcf65c : { *(.weekLs1Ret) }
.weekLs1Wrap  0xdcf6b4 : { *(.weekLs1Wrap) }
.weekLs2Alloc 0xdd0634 : { *(.weekLs2Alloc) }
.weekLs2Ret   0xdd0638 : { *(.weekLs2Ret) }
.weekLs2Wrap  0xdd0690 : { *(.weekLs2Wrap) }
.weekLs3Alloc 0xdd1938 : { *(.weekLs3Alloc) }
.weekLs3Ret   0xdd193c : { *(.weekLs3Ret) }
.weekLs3Wrap  0xdd1994 : { *(.weekLs3Wrap) }
.yearLsEAlloc 0xdd6ea4 : { *(.yearLsEAlloc) }
.yearLsERet   0xdd6ea8 : { *(.yearLsERet) }
.yearLsEWrap  0xdd6f08 : { *(.yearLsEWrap) }
.yearLsMAlloc 0xdd7244 : { *(.yearLsMAlloc) }
.yearLsMRet   0xdd7248 : { *(.yearLsMRet) }
.yearLsMWrap  0xdd7280 : { *(.yearLsMWrap) }
.yearPortPopPhysics 0xdd7dc4 : { *(.yearPortPopPhysics) }
.yearPortEAlloc 0xdd7d60 : { *(.yearPortEAlloc) }
.yearPortERet   0xdd7d64 : { *(.yearPortERet) }
.yearPortEWrap  0xdd7d80 : { *(.yearPortEWrap) }
.afterAwait 0xe464e0 : { *(.afterAwait) }
    .monthreturn 0xf5f50c : { *(.monthreturn) }
    .weekforce  0xf5f5b4 : { *(.weekforce) }
    .weekreturn 0xf5f5d0 : { *(.weekreturn) }
    .yearnodomain 0xf5f618 : { *(.yearnodomain) }
    .yearreturn 0xf5f624 : { *(.yearreturn) }
    .payload   0x129e3c4 : { *(.payload) }
    ASSERT(. <= 0x12a0000, "Messages payload exceeds RX padding")
}

newList = 0xbcbd18;
newScroll = 0xb63c04;
newContext = 0x129c280;
newClosure = 0x129c660;
newIndicator = 0xb8abc4;
constructList = 0xe41c20;
expand = 0xe41c48;

timeline = 0xe4644c;
throttle = 0x8ee67c;
readCubit = 0x8f6b80;
reload = 0xb878a8;
awaitCallback = 0xe464d8;
normalReload = 0xb87a38;
loadedCount = 0xb87b0c;
normalLimit = 0xb87b64;
offsetZero = 0xb87bdc;
saveDataset = 0xb87c70;
enqueue = 0x9bd470;
blocking = 0x87c86c;
withOptions = 0x87c964;
normalOffset = 0xb87c80;
awaitAgain = 0xb87c68;
readRows = 0xb87c98;
copyState = 0xb87cc4;
finish = 0xb87a00;
catchError = 0x108e48c;
complete = 0xb3fdc4;
scaffoldStub = 0x8c4c80;
week1Body = 0xc0fc54;
week2Body = 0xc106b4;
week3Body = 0xc113f8;
weekEpilogue = 0xf5f5d4;
monthEpilogue = 0xf5f510;
yearEpilogue = 0xf5f628;
yearNoDomainEpilogue = 0xf5f654;
asyncReturn = 0xe464e4;
schoolEpilogue = 0xc37c7c;
weekLs1Continue = 0xdcf660;
weekLs2Continue = 0xdd063c;
weekLs3Continue = 0xdd1940;
yearLsEContinue = 0xdd6eac;
yearLsMContinue = 0xdd724c;
yearPortOuterContinue = 0xbc6bc4;
yearPortPopContinue = 0xdd7dc8;
yearPortEContinue = 0xdd7d68;
monthEContinue = 0xdc85c4;
monthPContinue = 0xdc85fc;
monthListContinue = 0xd673bc;
weekOnRefresh = 0xf5f584;
allocBlocProvider = 0x8c6054;
allocCustomScroll = 0xb8abd0;
allocPadding = 0xb17130;
allocSyncOptions = 0x87ecac;
syncOptionsCtor = 0x87e8bc;
dataSyncComponent = 0xb8b40c;
initLateStatic = 0x1288d84;
schoolForceRefresh = 0xcf4d30;
monthOnRefresh = 0xf5f4f4;
yearOnRefresh = 0xf5f5e8;
