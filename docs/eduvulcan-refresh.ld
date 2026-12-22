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
    .weekforce  0xf5f5b4 : { *(.weekforce) }
    .weekreturn 0xf5f5d0 : { *(.weekreturn) }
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
weekOnRefresh = 0xf5f584;
