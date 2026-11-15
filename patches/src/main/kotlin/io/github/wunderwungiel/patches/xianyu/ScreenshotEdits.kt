package io.github.wunderwungiel.patches.xianyu

import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.util.proxy.mutableTypes.MutableClass
import app.morphe.patcher.util.proxy.mutableTypes.MutableMethod
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.builder.MutableMethodImplementation
import com.android.tools.smali.dexlib2.builder.instruction.BuilderInstruction10x
import com.android.tools.smali.dexlib2.iface.instruction.FiveRegisterInstruction
import com.android.tools.smali.dexlib2.iface.instruction.NarrowLiteralInstruction
import com.android.tools.smali.dexlib2.iface.instruction.OneRegisterInstruction
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction
import com.android.tools.smali.dexlib2.iface.reference.MethodReference
import com.android.tools.smali.dexlib2.iface.reference.TypeReference

internal object ScreenshotEdits {
    private const val FLAG_SECURE = 0x2000
    private const val WINDOW = "Landroid/view/Window;"
    private const val BUNDLE = "Landroid/os/Bundle;"
    private const val PLUGIN = "Lcom/alipay/mobile/verifyidentity/module/dynamic/ui/plugin/"
    private const val MODULE_BIND = "Lcom/alipay/mobile/verifyidentity/module/MicroModule;"

    const val callbackClass = "Lcom/taobao/idlefish/init/fishlog/ScreenshotCaptureInit\$1;"
    private const val callbackRunnable = "Lcom/taobao/idlefish/init/fishlog/ScreenshotCaptureInit\$1\$1;"

    class Site(val type: String, val name: String, val parameters: List<String>, val registers: Int)

    /** Every Window.addFlags(FLAG_SECURE) call in the analyzed build. DEX file -> sites. */
    val secureSites: Map<String, List<Site>> = mapOf(
        "classes.dex" to listOf(
            Site("Lcom/ali/user/mobile/base/ui/BaseFragment;", "onCreate", listOf(BUNDLE), 3),
            Site("Lcom/ali/user/open/tbauth/ui/TbAuthWebViewActivity;", "onCreate", listOf(BUNDLE), 4),
        ),
        "classes5.dex" to listOf(
            Site("Lcom/alibaba/ariver/app/activity/ActivityHelper;", "handleStartParams", emptyList(), 6),
        ),
        "classes6.dex" to listOf(
            Site("${PLUGIN}PasswordPluginWithoutUI;", "bindModule", listOf(MODULE_BIND, "Ljava/lang/String;"), 11),
            Site("${PLUGIN}PasswordUnifiedPluginNew;", "bindModule", listOf(MODULE_BIND, "Ljava/lang/String;"), 11),
            Site("Lcom/alipay/mobile/verifyidentity/module/internal/password/pay/ui/AbsPayPwdActivity;",
                "forbidCapture", emptyList(), 3),
            Site("Lcom/alipay/mobile/verifyidentity/module/password/pay/ui/AbsPayPwdActivity;",
                "forbidCapture", emptyList(), 3),
            Site("Lcom/alipay/sdk/auth/H5PayActivity;", "a", emptyList(), 3),
        ),
        "classes7.dex" to listOf(
            Site("Lcom/aliyun/aliinteraction/uikit/uibase/util/AppUtil;", "setFlagSecure",
                listOf("Landroid/app/Activity;"), 2),
        ),
        "classes11.dex" to listOf(
            Site("Lcom/taobao/fleamarket/business/meet/activity/MeetBusinessActivity;", "onCreate", listOf(BUNDLE), 3),
            Site("Lcom/taobao/fleamarket/business/rent/activity/LocalQrCodeActivity;", "onCreate", listOf(BUNDLE), 3),
        ),
    )

    /** SHA-256 of each original DEX the edits touch. classes12 holds the screenshot detector. */
    val dexSha256: Map<String, String> = mapOf(
        "classes.dex" to "e658d9c2db58050626cff8db8bc699f9a994fc60a5eebb74334fe779f7d09a2d",
        SigningCompatibilityEdits.dexName to SigningCompatibilityEdits.originalDexSha256,
        "classes6.dex" to "267be16ab2faf4d8a1daa87a77d186722b717f9926e16ee0a96f28fa00ba6600",
        "classes7.dex" to "49c44772b435daeb850b47851c14d482806a8e35d5f3af48ba9e2d6d4571f78a",
        "classes11.dex" to "f9f44fef8119b66f1cf0a814feada151e1f2557e1ae77832f3c342e9e55a76fd",
        "classes12.dex" to "3dac1697ace9feeb70373a3323453d13df7d473f9421f8a005402948a35bbf62",
    )

    /**
     * Validates every target before the first mutation, so a mismatch leaves all classes unchanged.
     * [lookup] returns the mutable class for a type descriptor.
     */
    fun apply(lookup: (String) -> MutableClass) {
        val blockers = secureSites.values.flatten().map { site ->
            val body = body(lookup(site.type), site.type, site.name, site.parameters, "V", site.registers)
            site.type to secureInvoke(body)
        }
        val callback = body(lookup(callbackClass), callbackClass, "onScreenshotCreated",
            listOf("Ljava/lang/String;"), "V", 5)
        val first = callback.instructions.firstOrNull()
        if (first?.opcode != Opcode.NEW_INSTANCE ||
            ((first as ReferenceInstruction).reference as? TypeReference)?.type != callbackRunnable) {
            throw failure()
        }

        // Keep each const; only the addFlags call becomes a nop, so registers and branch targets are untouched.
        blockers.forEach { (type, index) ->
            val site = secureSites.values.flatten().first { it.type == type }
            body(lookup(type), type, site.name, site.parameters, "V", site.registers)
                .replaceInstruction(index, BuilderInstruction10x(Opcode.NOP))
        }
        callback.addInstruction(0, BuilderInstruction10x(Opcode.RETURN_VOID))
    }

    private fun body(
        type: MutableClass, expected: String, name: String, parameters: List<String>, returns: String, registers: Int,
    ): MutableMethodImplementation {
        if (type.type != expected) throw failure()
        val method: MutableMethod = type.methods.singleOrNull {
            it.name == name && it.returnType == returns && it.parameterTypes.map(CharSequence::toString) == parameters
        } ?: throw PatchException("Missing or ambiguous Xianyu screenshot method: $expected->$name")
        val implementation = method.implementation ?: throw failure()
        if (implementation.registerCount != registers) throw failure()
        return method.implementation as MutableMethodImplementation
    }

    /** Index of the one `addFlags(FLAG_SECURE)` call, which must directly follow its flag constant. */
    private fun secureInvoke(body: MutableMethodImplementation): Int {
        val instructions = body.instructions
        val calls = instructions.indices.filter { i ->
            val ref = (instructions[i] as? ReferenceInstruction)?.reference as? MethodReference
            ref?.definingClass == WINDOW && ref.name == "addFlags" && ref.parameterTypes.map(CharSequence::toString) == listOf("I")
        }
        val index = calls.singleOrNull() ?: throw failure()
        val call = instructions[index] as? FiveRegisterInstruction
        val constant = instructions.getOrNull(index - 1)
        if (instructions[index].opcode != Opcode.INVOKE_VIRTUAL || call?.registerCount != 2 ||
            constant?.opcode != Opcode.CONST_16 ||
            (constant as? NarrowLiteralInstruction)?.narrowLiteral != FLAG_SECURE ||
            (constant as? OneRegisterInstruction)?.registerA != call.registerD) {
            throw failure()
        }
        return index
    }

    private fun failure() = PatchException("Unexpected Xianyu screenshot control flow; no edits were applied.")
}
