package io.github.wunderwungiel.patches.eduvulcan

import app.morphe.patcher.patch.SupportedAbi
import io.github.wunderwungiel.patches.shared.native.NativeBuild
import io.github.wunderwungiel.patches.shared.native.NativeEdit
import io.github.wunderwungiel.patches.shared.native.NativePatcher
import io.github.wunderwungiel.patches.shared.native.NativePattern
import io.github.wunderwungiel.patches.shared.native.NativeReplacement
import io.github.wunderwungiel.patches.shared.native.hex

internal object AmoledNativePatch {
    // Replace only dark-branch color loads. PP+0x9b10 is the existing opaque
    // black Color object. Home cards use PP+0x14688 (#2a2835) for contrast.
    // Light colors, text, accents and high contrast stay intact.
    val builds = listOf(
        NativeBuild(
            version = "26.08.00 (G)",
            versionCode = 1017,
            abi = SupportedAbi.ARM64_V8A,
            minSdk = 32,
            originalSha256 = "462b29716ace7bb6c6dde03ab01ec2bed5447df999d7d1f491164288f9140cce",
            patchedSha256 = "5a7e414e6424e8ab48e85102529be500cc347848b97715cea8e50f9cd52d113d",
            compatibleInputs = mapOf(
                // Premium alone -> premium + AMOLED.
                "8f4fe8cdbb494a644fb3207e3e363436810befdb3b4232e7a2819611e94aafaa" to
                    "1b48facda087d14cb6db0b0b9c566453f9ae8da2077266c3d2731a96a24be80d",
            ),
            edits = listOf(
                // Home uses ColorGuide fields rather than ThemeData: its dark
                // background becomes black, and its cards retain a gray surface.
                NativeEdit(
                    "Home background",
                    NativePattern(hex(
                        "0300001463274091638845f9a38313f88000203762534091428c43f914000014" +
                        "f290df97e10300aa60274091008c45f9207002b8715f4091200647fd207000fc" +
                        "715f4091200a47fd20f000fc715f4091200e47fd207001fc715f4091201247fd",
                    )),
                    hex("f290df97e10300aa60274091"), NativeReplacement.Bytes(hex("62274091428845f911000014")), offset = 32,
                ),
                // Normal dashboard tiles consume ColorGuide.field_d3. The
                // separate field_db is used only by the rearrangement decoration.
                NativeEdit(
                    "Home card surface",
                    NativePattern(hex(
                        "61274091218845f9a0035ff8a18312f880002037624f409142b841f903000014" +
                        "62274091428845f9a20313f88000203763534091638c43f90300001463274091" +
                        "638845f9a38313f88000203762534091428c43f914000014f290df97e10300aa",
                    )),
                    hex("62274091428845f9"), NativeReplacement.Bytes(hex("62534091424443f9")), offset = 32,
                ),
                NativeEdit(
                    "Home rearrangement card surface",
                    NativePattern(hex(
                        "20f001fce20301aaa0035ff8a28311f88000203763534091638c43f903000014" +
                        "63274091638845f9a30312f8a0012037a1835ff8243042b884801c8b413f40f9" +
                        "21f04ef93f00166b6100005481f040b821801c8bd0c6f297e10300aa03000014",
                    )),
                    hex("63274091638845f9"), NativeReplacement.Bytes(hex("63534091634443f9")), offset = 32,
                ),
                NativeEdit(
                    "Modern canvas",
                    NativePattern(hex(
                        "03000014654f4091a59c41f9a5031ef880002037664f4091c6a041f903000014" +
                        "664f4091c6a441f9a6831ff820012037614f4091219c43f9023280d275230994",
                    )),
                    hex("664f4091c6a441f9"), NativeReplacement.Bytes(hex("66274091c68845f9")), offset = 32,
                ),
                NativeEdit(
                    "Modern snackbar surface",
                    NativePattern(hex(
                        "03000014655f4091a59046f9a5031cf881002037664f4091c6bc41f903000014" +
                        "664f4091c6a441f9a6831cf881002037675f4091e79446f903000014674f4091",
                    )),
                    hex("664f4091c6a441f9"), NativeReplacement.Bytes(hex("66274091c68845f9")), offset = 32,
                ),
                NativeEdit(
                    "Modern background and surface",
                    NativePattern(hex(
                        "a3835ef8a18319f862f040b842801c8b82002037644f409184b841f903000014" +
                        "64534091844443f9e00304aaa4031af8603002b870f05f3811f05f38300a508a",
                    )),
                    hex("64534091844443f9"), NativeReplacement.Bytes(hex("64274091848845f9")), offset = 32,
                ),
                NativeEdit(
                    "Modern navigation surface",
                    NativePattern(hex(
                        "f7730994a3835ef8a08318f861f040b821801c8b61002037a1035af803000014" +
                        "61534091214443f9a10319f87871e397403f40f900e84ef9a00318f89b6fe397",
                    )),
                    hex("61534091214443f9"), NativeReplacement.Bytes(hex("61274091218845f9")), offset = 32,
                ),
                NativeEdit(
                    "Legacy canvas",
                    NativePattern(hex(
                        "614f4091219c41f9e50301aaa5031ef884002037664f4091c6a041f903000014" +
                        "664f4091c6a441f9a6831ff824012037614f4091219c43f9023280d2fb290994",
                    )),
                    hex("664f4091c6a441f9"), NativeReplacement.Bytes(hex("66274091c68845f9")), offset = 32,
                ),
                NativeEdit(
                    "Legacy background and surface",
                    NativePattern(hex(
                        "03000014644f409184ac41f9a4031bf881002037654f4091a5b841f903000014" +
                        "654f4091a5a441f9a5831bf881002037664f4091c6bc41f903000014664f4091" +
                        "c6a441f9a6031cf88100203768274091088945f903000014684f409108b941f9" +
                        "a7835df8e00308aaa8831cf8e03001b8f0f05f3811f05f38300a508a1f825cea" +
                        "400000540ace0994810020376a4f40914ab941f9030000146a4f40914aad41f9" +
                        "a0835ef8a9035ef8aa031df8403f40f900b04ef9504b40f91f00106b81000054",
                    )),
                    hex("654f4091a5a441f9"), NativeReplacement.Bytes(hex("65274091a58845f9")), offset = 32,
                ),
                NativeEdit(
                    "Legacy snackbar surface",
                    NativePattern(hex(
                        "03000014654f4091a5a441f9a5831bf881002037664f4091c6bc41f903000014" +
                        "664f4091c6a441f9a6031cf88100203768274091088945f903000014684f4091" +
                        "08b941f9a7835df8e00308aaa8831cf8e03001b8f0f05f3811f05f38300a508a" +
                        "1f825cea400000540ace0994810020376a4f40914ab941f9030000146a4f4091",
                    )),
                    hex("664f4091c6a441f9"), NativeReplacement.Bytes(hex("66274091c68845f9")), offset = 32,
                ),
                NativeEdit(
                    "Legacy color guide background",
                    NativePattern(hex(
                        "614f4091219c43f9024b80d2a41008941f00166ba02b0054e30300aa03000014" +
                        "634f409163a441f9a0035ef8a30317f880002037644f409184a841f903000014",
                    )),
                    hex("634f409163a441f9"), NativeReplacement.Bytes(hex("63274091638845f9")), offset = 32,
                ),
            ),
        ),
    )

    fun apply(original: ByteArray): ByteArray = NativePatcher.apply(original, builds)
}
