package io.github.wunderwungiel.patches.eduvulcan

import io.github.wunderwungiel.patches.shared.native.NativeEdit
import io.github.wunderwungiel.patches.shared.native.NativePattern
import io.github.wunderwungiel.patches.shared.native.NativeReplacement
import io.github.wunderwungiel.patches.shared.native.hex

/** Linked from docs/eduvulcan-refresh.S and .ld for build 1037. */
internal object SchoolRefreshEdits {
    private fun hook(name: String, anchor: String, after: String): NativeEdit {
        val window = hex(anchor)
        val bytes = hex(after)
        return NativeEdit(
            name = name,
            pattern = NativePattern(window),
            before = window.copyOfRange(32, 32 + bytes.size),
            replacement = NativeReplacement.Bytes(bytes),
            offset = 32,
        )
    }

    val edits = listOf(
        hook(
            "Attendance week vacation wrapper (0xc0fc48)",
            "223002b8621f71f9227002b86257409142d445f922b002b862df409142a440f9" +
                "22f002b80dd4f297a1035ff801b001b861bf4191212042f901f001b861e74091",
            "ec3a1a140dd4f297f33a1a14",
        ),
        hook(
            "Attendance week loaded wrapper (0xc106a8)",
            "223002b8621f71f9227002b86257409142d445f922b002b862df409142a440f9" +
                "22f002b875d1f297a1835ff801b001b8a1035ef801f001b861e74091216840f9",
            "9d381a1475d1f297a4381a14",
        ),
        hook(
            "Attendance week loading wrapper (0xc113ec)",
            "223002b8621f71f9227002b86257409142d445f922b002b862df409142a440f9" +
                "22f002b824cef297a1835ff801b001b861bf4191212042f901f001b861e74091",
            "95351a1424cef2979c351a14",
        ),
        hook(
            "Attendance week refresh force (0xf5f5b4)",
            "a1831ff8502740f9ff0110eb09020054e10300aaaac7f2971f00166b00010054" +
                "d0c20091f00100f9a1835ff8e20300aa64034191844444f92de6f097e00316aa",
            "d0820091",
        ),
        hook(
            "Attendance week refresh return (0xf5f5d0)",
            "00010054d0c20091f00100f9a1835ff8e20300aa64034191844444f92de6f097" +
                "e00316aaef031daafd79c1a8c0035fd6d3e60c94f0ffff17fd79bfa9fd030faa",
            "01000014",
        ),
        hook(
            "School announcements alloc (0xc37c60)",
            "426445f963f74091636845f964ef4091846045f9da77f39761f74091216c45f9" +
                "fd38f297a1835ff801b001b8c1820091013001b8a1835ef801b000b8ef031daa",
            "e99c1914",
        ),
        hook(
            "School announcements return (0xc37c64)",
            "63f74091636845f964ef4091846045f9da77f39761f74091216c45f9fd38f297" +
                "a1835ff801b001b8c1820091013001b8a1835ef801b000b8ef031daafd79c1a8",
            "ec9c1914",
        ),
        hook(
            "School announcements wrap (0xc37c7c)",
            "216c45f9fd38f297a1835ff801b001b8c1820091013001b8a1835ef801b000b8" +
                "ef031daafd79c1a8c0035fd629851994caffff1769d3409129f141f9ef861994",
            "119d1914",
        ),
        hook(
            "Attendance week landscape vacation alloc (0xdcf658)",
            "61af72f901331394e10300aaa0035ff8a1831ff820f000b8400080d220b000b8" +
                "5eedf697a1835ff8017005b861f76bf901b000b8c1c2009101f000b8013002b8",
            "a13e1314",
        ),
        hook(
            "Attendance week landscape vacation return (0xdcf65c)",
            "01331394e10300aaa0035ff8a1831ff820f000b8400080d220b000b85eedf697" +
                "a1835ff8017005b861f76bf901b000b8c1c2009101f000b8013002b81fb002f8",
            "a43e1314",
        ),
        hook(
            "Attendance week landscape vacation wrap (0xdcf6b4)",
            "21d445f901f004b861df409121a440f9013005b861e7409121ac40f901b001b8" +
                "ef031daafd79c1a8c0035fd69b26139475ffff17fd79bfa9fd030faa06000094",
            "b23e1314",
        ),
        hook(
            "Attendance week landscape loaded alloc (0xdd0634)",
            "61af72f90a2f1394e10300aaa0035ff8a1831ff820f000b8400080d220b000b8" +
                "67e9f697a1835ff8017005b861f76bf901b000b8c1c2009101f000b8013002b8",
            "d93a1314",
        ),
        hook(
            "Attendance week landscape loaded return (0xdd0638)",
            "0a2f1394e10300aaa0035ff8a1831ff820f000b8400080d220b000b867e9f697" +
                "a1835ff8017005b861f76bf901b000b8c1c2009101f000b8013002b81fb002f8",
            "dc3a1314",
        ),
        hook(
            "Attendance week landscape loaded wrap (0xdd0690)",
            "21d445f901f004b861df409121a440f9013005b861e7409121ac40f901b001b8" +
                "ef031daafd79c1a8c0035fd6a42213946dffff17fd79bfa9fd030faaefa100d1",
            "ea3a1314",
        ),
        hook(
            "Attendance week landscape loading alloc (0xdd1938)",
            "61af72f9492a1394e10300aaa0035ff8a1831ff820f000b8400080d220b000b8" +
                "a6e4f697a1835ff8017005b861f76bf901b000b8c1c2009101f000b8013002b8",
            "47361314",
        ),
        hook(
            "Attendance week landscape loading return (0xdd193c)",
            "492a1394e10300aaa0035ff8a1831ff820f000b8400080d220b000b8a6e4f697" +
                "a1835ff8017005b861f76bf901b000b8c1c2009101f000b8013002b81fb002f8",
            "4a361314",
        ),
        hook(
            "Attendance week landscape loading wrap (0xdd1994)",
            "21d445f901f004b861df409121a440f9013005b861e7409121ac40f901b001b8" +
                "ef031daafd79c1a8c0035fd6e31d139475ffff17fd79bfa9fd030faaef4100d1",
            "58361314",
        ),
        hook(
            "Attendance year landscape empty alloc (0xdd6ea4)",
            "61af72f9ee141394e10300aaa0035ff8a1831ef820f000b8400080d220b000b8" +
                "4bcff697e10300aaa0835ef8207005b863f76bf923b000b8c4c2009124f000b8",
            "1b211314",
        ),
        hook(
            "Attendance year landscape empty return (0xdd6ea8)",
            "ee141394e10300aaa0035ff8a1831ef820f000b8400080d220b000b84bcff697" +
                "e10300aaa0835ef8207005b863f76bf923b000b8c4c2009124f000b8243002b8",
            "1e211314",
        ),
        hook(
            "Attendance year landscape empty wrap (0xdd6f08)",
            "26f004b867df4091e7a440f9273005b860e7409100ac40f920b001b8e00301aa" +
                "ef031daafd79c1a8c0035fd6a8835ff863f76bf9c4c20091651f71f966574091",
            "27211314",
        ),
        hook(
            "Attendance year landscape full alloc (0xdd7244)",
            "421040f9223002b86257409142e845f922b002b83ff002f8a2035ff822b000b8" +
                "7032f69761f76bf901b000b8c1c2009101f000b8a1835ff8013002b8611f71f9",
            "5f201314",
        ),
        hook(
            "Attendance year landscape full return (0xdd7248)",
            "223002b86257409142e845f922b002b83ff002f8a2035ff822b000b87032f697" +
                "61f76bf901b000b8c1c2009101f000b8a1835ff8013002b8611f71f9017002b8",
            "62201314",
        ),
        hook(
            "Attendance year landscape full wrap (0xdd7280)",
            "611f71f9017002b86157409121d445f901b002b861df409121a440f901f002b8" +
                "ef031daafd79c1a8c0035fd6a8071394bbfeff17822390d20240a0f2d5131314",
            "75201314",
        ),
        hook(
            "Attendance year portrait wrap return (0xbc6bc0)",
            "2afdee97e10300aaa0835ff820b000b864a741f90d81f797a0831ff81f000094" +
                "a1835ff801b000b8ef031daafd79c1a8c0035fd656491b94c9ffff17fd79bfa9",
            "2c621b14",
        ),
        hook(
            "Attendance year portrait wrap epilogue (0xbc6bc8)",
            "a0835ff820b000b864a741f90d81f797a0831ff81f000094a1835ff801b000b8" +
                "ef031daafd79c1a8c0035fd656491b94c9ffff17fd79bfa9fd030faaef2100d1",
            "4e621b14",
        ),
        hook(
            "Attendance year portrait list physics (0xdd7dc4)",
            "a0831ff8dccff797e10300aaa2835ff8a3035bf8a0831ff8641b41f9d9cef797" +
                "a0835ff8ef031daafd79c1a8c0035fd6d6041394dcfeff1769234091299547f9",
            "d71d1314",
        ),
        hook(
            "Attendance year portrait empty alloc (0xdd7d60)",
            "001040f9203002b86057409100e845f920b002b83ff002f8a0035ff820b000b8" +
                "f4fcf497e10300aa60bf419100ac42f920f000b8a0835ff820b000b8e00301aa",
            "f51d1314",
        ),
        hook(
            "Attendance year portrait empty return (0xdd7d64)",
            "203002b86057409100e845f920b002b83ff002f8a0035ff820b000b8f4fcf497" +
                "e10300aa60bf419100ac42f920f000b8a0835ff820b000b8e00301aaef031daa",
            "f81d1314",
        ),
        hook(
            "Attendance year portrait empty wrap (0xdd7d80)",
            "f4fcf497e10300aa60bf419100ac42f920f000b8a0835ff820b000b8e00301aa" +
                "ef031daafd79c1a8c0035fd6203001b8e30301aa61bf419121b042f9020880d2",
            "071e1314",
        ),
        hook(
            "Attendance month empty return (0xdc85c0)",
            "81000054600b419100a046f903000014600b419100a446f9a0831ff8bc1df997" +
                "e10300aaa0835ff820b000b8c0c2009120f000b8e00301aaef031daafd79c1a8",
            "fd5b1314",
        ),
        hook(
            "Attendance month empty wrap (0xdc85d8)",
            "a0831ff8bc1df997e10300aaa0835ff820b000b8c0c2009120f000b8e00301aa" +
                "ef031daafd79c1a8c0035fd610000094a0831ff81f00166b2001005409000094",
            "1b5c1314",
        ),
        hook(
            "Attendance month populated return (0xdc85f8)",
            "ef031daafd79c1a8c0035fd610000094a0831ff81f00166b2001005409000094" +
                "a1835ff801b000b8ef031daafd79c1a8c0035fd6c8421394d1ffff17ee431394",
            "1b5c1314",
        ),
        hook(
            "Attendance month populated wrap (0xdc8600)",
            "c0035fd610000094a0831ff81f00166b2001005409000094a1835ff801b000b8" +
                "ef031daafd79c1a8c0035fd6c8421394d1ffff17ee431394822394d24241a0f2",
            "3d5c1314",
        ),
        hook(
            "Attendance month list physics (0xd673b8)",
            "b0835ef8f00100f9e10300aaa2835ff8a3035cf864774191840844f95c91f997" +
                "a0035ff8ef031daafd79c1a8c0035fd659c714942fffff17824386d24240a0f2",
            "d7e01414",
        ),
        hook(
            "Async await resume (0xe464e0)",
            "6313419163c447f964534091846c42f96ba0ea97e10300aaa1831ef882071194" +
                "e00316aadd061114114b1194d5ffff17fd79bfa9fd030faaef8100d1b6831ff8",
            "b0621114",
        ),
        hook(
            "Attendance month refresh return (0xf5f50c)",
            "10e70c94faffff17fd79bfa9fd030faa502740f9ff0110ebc9000054ec9ff997" +
                "e00316aaef031daafd79c1a8c0035fd604e70c94faffff17fd79bfa9fd030faa",
            "01000014",
        ),
        hook(
            "Attendance year refresh domain branch (0xf5f618)",
            "a1831ff8502740f9ff0110eb8901005461c77df90cbde197703b7df91f00106b" +
                "61000054a1835ff8c497f197e00316aaef031daafd79c1a8c0035fd6bee60c94",
            "e1010054",
        ),
        hook(
            "Attendance year refresh return (0xf5f624)",
            "8901005461c77df90cbde197703b7df91f00106b61000054a1835ff8c497f197" +
                "e00316aaef031daafd79c1a8c0035fd6bee60c94f4ffff17fd79bfa9fd030faa",
            "01000014",
        ),
    )
}
