package io.github.wunderwungiel.patches.eduvulcan

import io.github.wunderwungiel.patches.shared.native.*

/** Linked from docs/eduvulcan-refresh.S and .ld for build 1037, registered by [pullToRefreshPatch]. */
internal object RefreshEdits {
    internal fun checkedPayload(bytes: ByteArray): ByteArray {
        require(bytes.isNotEmpty() && bytes.size % 4 == 0 && bytes.size <= 0x12a0000 - 0x129e3c4)
        return bytes
    }

    private val payload = checkedPayload(hex(
        "a0831ef8090080d20b000014601b6ff9290080d206000014a0035ef861e7409121ac40f901b001b8490080d2a0831ff8" +
        "b6831ef8a9831df8078eee17a9835df8490000b544b6e4173f0500f141000054fc15e3173f0900f161000054410080d2" +
        "97f7ff173f0d00f1c10000546113419121ac47f9020880d2a3835ef888f8ff17e0b1e317a9835df8690000b5a0031ef8" +
        "f38dee173f0500f1a00300543f0900f1a00500543f0d00f120060054a1835ff801b000b8714f409120ee43fd00f000fc" +
        "1f7001f8a1835ef801f001b861ff4091218c43f901f002b80090601e00b003fc6113419122b047f9027004b80010601e" +
        "00b004fc22b447f9023004b8a0031ef861df4091216842f9df8dee1761f76bf901b000b8c1c2009101f000b861e74091" +
        "21ac40f901f001b8a1835ff8013002b8611f71f9017002b86157409121d445f901b002b861df409121a440f901f002b8" +
        "b6ffff17c182009101f000b8a10f40f9013001b8690080d202000014890080d2a0831ef8b0ffff17a9035ff82af140b8" +
        "cb8200915f010b6b60000054403f40f9be9fee17213141b821801c8b70fb4091102641f9e14100a964ff40f9d89fee17" +
        "69534091296d42f99f0009eb410000543e40d91769ff40f99f0009eb410000547b61d917c4a4e317e10300aaa9035ff8" +
        "3f01166b200100542af140b8cb8200915f010b6ba1000054b6031ff8f60100f964a741f9c29fee17c39fee17a90740f9" +
        "4addff904a5113913f010aeb60000054a4835ef814a5e317a58319f8293041b829811c8ba9031ef8c9820091a9031ff8" +
        "42a5e317a9035ff8ca8200913f010a6b60000054a0835ef852a5e317a5031bf86ea5e317a9035ff8ca8200913f010a6b" +
        "60040054cac200913f010a6b00040054e10300aa8aa5e317a9035ff8ca8200913f010a6b40000054857bdc178378d717" +
        "a9035ff8ca8200913f010a6b60000054a2835af882a5e317c9c20091a9031ff8e10300aa78a5e317a90740f94ac7ffb0" +
        "4af131913f010aeb61000054c9820091a97001b8af78d717a9035ff8cac200913f010a6b61030054e90316aa1f00166b" +
        "a0020054aa835df84b3141b8ac035ef87f010c6b010200544bf140b84c4b40f97f010c6b800100547f01166b40010054" +
        "6b811c8b6c3141b8ec001037ca8200913f010a6be0f9ff543f01166b6000005461a5e317baa4e317b6031ff8b6031ef8" +
        "e30300aa67a5e317027040f8bf831ff86913419129ad47f90ab041b85f01096b0101005409f041b829811c8b2af140b8" +
        "c98200915f01096be9179f9aa9831ff89685e217a9835ff8290100b4bf831ff8e10300aa420000109085e21762874091" +
        "42cc46f9640741f940bff717a3035ff88c85e217",
    ))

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
            "Messages refresh options (0x87c95c)",
            "1f00166b01010054da080094e10300aaa0831df864a741f9da070094a5835df8" +
                "02000014e50300aaa2035ef8a3835ef8a5031bf8a4f042b884801c8ba4831bf8",
            "4c872814",
        ),
        hook(
            "Messages refresh completion (0xb3fdb8)",
            "01b040b821801c8b3f00166b8003005420f041b800801c8be00100f964d340f9" +
                "027040f840003fd6a3035ff8618b4191211447f9a0831ff8020880d223721d94",
            "5d7a1d1440003fd66a7a1d14",
        ),
        hook(
            "Messages refresh reload (0xb87a34)",
            "243041b884801c8b857041f805000014647c419343000036647040f8e50304aa" +
                "a4835ef8a58319f8263041b8c6801c8bc77040b8e7801c8ba7031af8c8f040f8",
            "e75a1c14",
        ),
        hook(
            "Messages refresh limit (0xb87b60)",
            "40000036017040f8800280d23f0000eb02b0819ae50302aa02000014850280d2" +
                "a0835ef8a5031bf8a0002037a2835df8a0035ef8a3035ff819000014a0035ef8",
            "aa5a1c14",
        ),
        hook(
            "Messages refresh resume (0xb87c6c)",
            "a20359f8a38359f8a5035bf8a6835af817dcf397e10300aaa1831ef89f011c94" +
                "e10300aaa0831ef864a741f9fed5f897a2835af840787f935f0480eb60000054",
            "6f5a1c14",
        ),
        hook(
            "Messages refresh sync (0xb87c78)",
            "a6835af817dcf397e10300aaa1831ef89f011c94e10300aaa0831ef864a741f9" +
                "fed5f897a2835af840787f935f0480eb60000054aa521c94027000f8e00f0035",
            "755a1c947a5a1c14",
        ),
        hook(
            "Messages refresh rows (0xb87cc0)",
            "433041b863801c8ba1835ef8a3031df850431694e10300aaa1831cf88a011c94" +
                "e30300aaa0035ef8a3831bf81f00166b01010054a4835df8803041b800801c8b",
            "7b5a1c14",
        ),
        hook(
            "Messages refresh empty (0xe41b14)",
            "a0831df86d38f797e10300aaa0835df820b000b8c0c2009120f000b8e00301aa" +
                "ef031daafd79c1a8c0035fd6a0035ff8b1cb84d21f0011eb61000054a2835ef8",
            "30721114",
        ),
        hook(
            "Messages refresh fallback (0xe41ba4)",
            "40f05ff8007c4cd3e10302aab1849fd21e00118bbe7a7ef8c0033fd6a0002037" +
                "601b6ff9ef031daafd79c1a8c0035fd6a1835ff8a0835ef822f040b842801c8b",
            "0b721114",
        ),
        hook(
            "Messages refresh allocation (0xe41c14)",
            "40000036027040f8a3035ef8a2031ff861774191210444f9020880d2946a1194" +
                "a0831ef84028f697a0031ef8b0835ff8f00100f9e10300aaa2835ef8a3035ff8",
            "ec711114fa7111940b721114",
        ),
        hook(
            "Messages refresh populated (0xe41c40)",
            "b0835ff8f00100f9e10300aaa2835ef8a3035ff864774191840844f93a27f697" +
                "61df4091216842f9289af397210080d2013001f861df4091216c42f901b001b8",
            "e7711114",
        ),
        hook(
            "Messages refresh callback (0xe46448)",
            "23f041b863801c8ba3031ff8502740f9ff0110eb69050054602f40f939071194" +
                "403f40f9004055f9504b40f91f00106b61000054629f4ff92f0a119401b040b8",
            "3d601114",
        ),
        hook(
            "Messages refresh invoke (0xe464d0)",
            "b0835ef8f00100f9e10300aa623b7af96313419163c447f964534091846c42f9" +
                "6ba0ea97e10300aaa1831ef882071194e00316aadd061114114b1194d5ffff17",
            "2960119432601114",
        ),
        NativeEdit(
            name = "Messages refresh payload",
            pattern = NativePattern(hex("5f7f03f9b80340f95b9f43f97b0700d1553b40f960025fd6000020d4000020d4")),
            before = ByteArray(payload.size),
            replacement = NativeReplacement.Bytes(payload),
            offset = 68, // 32-byte anchor and 36 bytes reserved for the portal selector.
        ),
    )

    private val builds = EduVulcanBuild.refreshBuilds(edits)

    fun apply(library: ByteArray): ByteArray = NativePatcher.apply(library, builds)
}
