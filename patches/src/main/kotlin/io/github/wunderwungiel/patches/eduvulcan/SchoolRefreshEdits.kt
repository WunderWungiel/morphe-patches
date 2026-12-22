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
    )
}
