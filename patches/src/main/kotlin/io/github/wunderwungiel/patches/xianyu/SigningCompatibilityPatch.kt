package io.github.wunderwungiel.patches.xianyu

import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.bytecodePatch
import app.morphe.patcher.patch.resourcePatch
import app.morphe.patcher.util.proxy.mutableTypes.MutableClass
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.builder.instruction.BuilderInstruction11x
import com.android.tools.smali.dexlib2.builder.instruction.BuilderInstruction3rc
import com.android.tools.smali.dexlib2.iface.instruction.OneRegisterInstruction
import com.android.tools.smali.dexlib2.immutable.reference.ImmutableMethodReference
import io.github.wunderwungiel.patches.shared.native.NativePatcher

internal val signingCompatibilityPatch = bytecodePatch {
    extendWith("extensions/xianyu/runtime.rve")
    dependsOn(resourcePatch {
        execute {
            XianyuBuild.validate(packageMetadata)
            val dex = get(SigningCompatibilityEdits.dexName)
            if (!dex.isFile || NativePatcher.sha256(dex.readBytes()) != SigningCompatibilityEdits.originalDexSha256) {
                throw PatchException("Xianyu signing compatibility requires the original analyzed ${SigningCompatibilityEdits.dexName}.")
            }
            val identity = SigningIdentity.create { path ->
                val file = get(path)
                if (!file.isFile) throw PatchException("Missing Xianyu SDK security image: $path")
                file.readBytes()
            }
            get(SigningIdentity.assetPath).apply { parentFile.mkdirs() }.writeBytes(identity)
        }
    })
    execute {
        SigningCompatibilityEdits.apply(mutableClassDefBy(SigningCompatibilityEdits.initializerClass))
    }
}

internal object SigningCompatibilityEdits {
    const val dexName = "classes2.dex"
    const val originalDexSha256 = "2458b6c6e78bdf81d6650abc6b90fec5c170fb4618a2ead20165f306b08b2424"
    const val initializerClass = "Lcom/alibaba/wireless/security/open/initialize/b;"
    const val helperClass = "Lio/github/wunderwungiel/patches/xianyu/runtime/SdkContext;"

    fun apply(type: MutableClass) {
        if (type.type != initializerClass) throw PatchException("Unexpected SecurityGuard initializer.")
        val method = type.methods.singleOrNull {
            it.name == "b" && it.returnType == "I" && it.parameterTypes.map(CharSequence::toString) ==
                listOf("Landroid/content/Context;", "Ljava/lang/String;", "Z", "Z")
        } ?: throw PatchException("Missing or ambiguous SecurityGuard initializer.")
        val body = method.implementation ?: throw PatchException("Missing SecurityGuard initializer body.")
        if (body.registerCount != 16 || body.instructions.firstOrNull()?.opcode != Opcode.IF_EQZ ||
            (body.instructions.first() as? OneRegisterInstruction)?.registerA != 12) {
            throw PatchException("Unexpected SecurityGuard initialization control flow.")
        }
        // The incoming context is v12. All original initialization, callbacks and errors remain.
        body.addInstruction(0, BuilderInstruction3rc(Opcode.INVOKE_STATIC_RANGE, 12, 1,
            ImmutableMethodReference(helperClass, "wrap", listOf("Landroid/content/Context;"), "Landroid/content/Context;")))
        body.addInstruction(1, BuilderInstruction11x(Opcode.MOVE_RESULT_OBJECT, 12))
    }
}
