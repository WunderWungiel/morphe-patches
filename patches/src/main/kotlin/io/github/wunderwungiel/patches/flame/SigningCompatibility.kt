package io.github.wunderwungiel.patches.flame

import app.morphe.patcher.extensions.InstructionExtensions.addInstruction
import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.util.proxy.mutableTypes.MutableClass
import com.android.tools.smali.dexlib2.Opcode
import io.github.wunderwungiel.patches.shared.native.NativePatcher

/**
 * The two startup callers share this static licensing entry point; neither is VM-wrapped.
 *
 * Edited through the class model, not as a raw DEX file: Morphe rebuilds every DEX file that another
 * bytecode patch changes from its own classes, which silently discards raw edits.
 */
internal object SigningCompatibility {
    const val dexPath = "classes2.dex"
    const val originalSha256 = "a05b506b0da901f3ca73828cf425764e66c9f9734b53cb66db389f3604285231"
    const val licenseClient = "Lcom/pairip/licensecheck/LicenseClient;"

    fun validate(original: ByteArray) {
        if (NativePatcher.sha256(original) != originalSha256) {
            throw PatchException("Flame startup DEX differs from the analyzed original.")
        }
    }

    fun apply(classBy: (String) -> MutableClass) {
        val method = classBy(licenseClient).methods.singleOrNull {
            it.name == "checkLicense" && it.returnType == "V" &&
                it.parameterTypes.map(CharSequence::toString) == listOf("Landroid/content/Context;")
        } ?: throw PatchException("Missing or ambiguous Flame licensing entry point.")
        if (method.implementation?.instructions?.firstOrNull()?.opcode != Opcode.CONST_STRING) {
            throw PatchException("Flame licensing entry point differs from the analyzed original.")
        }
        method.addInstruction(0, "return-void")
    }
}
