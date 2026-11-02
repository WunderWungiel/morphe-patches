package io.github.wunderwungiel.patches.xianyu

import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.bytecodePatch
import app.morphe.patcher.patch.rawResourcePatch
import io.github.wunderwungiel.patches.shared.native.NativePatcher

@Suppress("unused")
val allowScreenshotsPatch = bytecodePatch(
    name = "Allow screenshots",
    description = "Allow screenshots on Xianyu login, payment, QR-code and mini-app screens and disable the screenshot feedback popup and upload, with scoped SecurityGuard signing compatibility.",
    default = true,
) {
    compatibleWith(XianyuBuild.compatibility)
    dependsOn(signingCompatibilityPatch)
    dependsOn(rawResourcePatch {
        execute {
            XianyuBuild.validate(packageMetadata)
            ScreenshotEdits.dexSha256.forEach { (name, hash) ->
                val dex = get(name)
                if (!dex.isFile || NativePatcher.sha256(dex.readBytes()) != hash) {
                    throw PatchException("Xianyu screenshots require the original analyzed $name.")
                }
            }
        }
    })

    execute {
        XianyuBuild.validate(packageMetadata)
        ScreenshotEdits.apply { mutableClassDefBy(it) }
    }
}
