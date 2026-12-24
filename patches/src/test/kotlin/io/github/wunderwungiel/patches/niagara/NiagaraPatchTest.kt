package io.github.wunderwungiel.patches.niagara

import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.SupportedAbi
import app.morphe.patcher.util.proxy.mutableTypes.MutableClass
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.Opcodes
import com.android.tools.smali.dexlib2.dexbacked.DexBackedDexFile
import com.android.tools.smali.dexlib2.iface.Method
import com.android.tools.smali.dexlib2.iface.instruction.FiveRegisterInstruction
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction
import com.android.tools.smali.dexlib2.iface.reference.MethodReference
import com.android.tools.smali.dexlib2.immutable.ImmutableClassDef
import com.android.tools.smali.dexlib2.immutable.ImmutableMethod
import com.android.tools.smali.dexlib2.immutable.ImmutableMethodImplementation
import com.android.tools.smali.dexlib2.immutable.ImmutableMethodParameter
import com.android.tools.smali.dexlib2.immutable.instruction.ImmutableInstruction10x
import com.android.tools.smali.dexlib2.immutable.instruction.ImmutableInstruction11n
import com.android.tools.smali.dexlib2.immutable.instruction.ImmutableInstruction35c
import com.android.tools.smali.dexlib2.immutable.reference.ImmutableMethodReference
import io.github.wunderwungiel.patches.shared.native.NativePatcher
import io.github.wunderwungiel.patches.util.AppArchive
import java.io.ByteArrayInputStream
import javax.xml.parsers.DocumentBuilderFactory
import kotlin.test.*
import org.junit.jupiter.api.Assumptions.assumeTrue
import org.w3c.dom.Document
import org.w3c.dom.Element

class NiagaraPatchTest {
    private val androidNs = "http://schemas.android.com/apk/res/android"
    private val intent = "Landroid/content/Intent;"

    private fun manifest(vararg activities: String): Document {
        val body = activities.joinToString("") { """<activity android:name="$it"/>""" }
        val xml = """<manifest xmlns:android="$androidNs"><application>$body</application></manifest>"""
        return DocumentBuilderFactory.newInstance().apply { isNamespaceAware = true }
            .newDocumentBuilder().parse(ByteArrayInputStream(xml.toByteArray()))
    }

    private fun activities(doc: Document): List<Element> =
        doc.getElementsByTagName("activity").let { nodes -> (0 until nodes.length).map { nodes.item(it) as Element } }

    @Test
    fun `declares one private activity in its own task`() {
        val doc = manifest(TouchLockoutEdits.homeActivityName)
        TouchLockoutEdits.addActivity(doc)
        val (home, release) = activities(doc)
        assertEquals(TouchLockoutEdits.homeActivityName, home.getAttributeNS(androidNs, "name"))
        assertEquals(1, home.attributes.length)
        assertEquals("application", release.parentNode.nodeName)
        val attributes = (0 until release.attributes.length).associate {
            release.attributes.item(it).nodeName to release.attributes.item(it).nodeValue
        }
        assertEquals(
            mapOf(
                "android:name" to "io.github.wunderwungiel.patches.niagara.runtime.TouchReleaseActivity",
                "android:exported" to "false",
                "android:excludeFromRecents" to "true",
                "android:launchMode" to "singleTask",
                "android:screenOrientation" to "behind",
                "android:taskAffinity" to "io.github.wunderwungiel.patches.niagara.touchrelease",
                "android:theme" to "@android:style/Theme.Translucent.NoTitleBar",
            ),
            attributes,
        )
    }

    @Test
    fun `rejects a manifest without the home activity or with the helper already declared`() {
        for (doc in listOf(manifest("other"), manifest(TouchLockoutEdits.homeActivityName, TouchLockoutEdits.releaseActivityName))) {
            val before = activities(doc).size
            assertFailsWith<PatchException> { TouchLockoutEdits.addActivity(doc) }
            assertEquals(before, activities(doc).size)
        }
    }

    @Test
    fun `hook passes the activity and intent first and nothing else changes`() {
        val home = home()
        val before = opcodes(home, "onNewIntent")
        val other = opcodes(home, "onStart")
        TouchLockoutEdits.hookOnNewIntent { requireNotNull(mapOf(TouchLockoutEdits.homeActivityType to home)[it]) }
        assertHook(home, 1, 2)
        assertEquals(before, opcodes(home, "onNewIntent").drop(1))
        assertEquals(other, opcodes(home, "onStart"))
    }

    @Test
    fun `hook rejects unexpected targets without mutating`() {
        val variants = listOf(
            home(listOf(method("onStart"))),
            home(listOf(ImmutableMethod(TouchLockoutEdits.homeActivityType, "onNewIntent", parameters(intent), "V", 1, emptySet(), emptySet(), null))),
            home(listOf(method("onNewIntent", returns = "Z"))),
            home(listOf(method("onNewIntent", parameter = "I"))),
            home(listOf(method("onNewIntent", registers = 17))),
        )
        for (variant in variants) {
            val snapshot = variant.methods.map { it.name to it.implementation?.instructions?.count() }
            assertFailsWith<PatchException> { TouchLockoutEdits.hookOnNewIntent { variant } }
            assertEquals(snapshot, variant.methods.map { it.name to it.implementation?.instructions?.count() })
        }
        assertFailsWith<PatchException> { TouchLockoutEdits.hookOnNewIntent { home(name = "Lother;") } }
    }

    @Test
    fun `hook rejects an already hooked method`() {
        val home = home()
        TouchLockoutEdits.hookOnNewIntent { home }
        val count = opcodes(home, "onNewIntent").size
        assertFailsWith<PatchException> { TouchLockoutEdits.hookOnNewIntent { home } }
        assertEquals(count, opcodes(home, "onNewIntent").size)
    }

    @Test
    fun `validate accepts only 1_16_37 build 1643`() {
        NiagaraBuild.validate("bitpit.launcher", "1.16.37", "1643")
        assertFailsWith<PatchException> { NiagaraBuild.validate("bitpit.launcher.beta", "1.16.37", "1643") }
        assertFailsWith<PatchException> { NiagaraBuild.validate("bitpit.launcher", "1.16.38", "1643") }
        assertFailsWith<PatchException> { NiagaraBuild.validate("bitpit.launcher", "1.16.37", "1644") }
    }

    @Test
    fun `patch is restricted to the analyzed build`() {
        assertEquals("Fix One UI touch delay", fixTouchDelayPatch.name)
        assertTrue(fixTouchDelayPatch.default)
        val compatibility = fixTouchDelayPatch.compatibility!!.single()
        assertEquals("bitpit.launcher", compatibility.packageName)
        val target = compatibility.targets.single()
        assertFalse(target.isExperimental)
        assertEquals("1.16.37", target.version)
        assertEquals(mapOf(SupportedAbi.ARM64_V8A to 1643), target.versionCodes)
        assertEquals(26, target.minSdk)
    }

    @Test
    fun `integration - dex hash and hook against the original`() {
        val path = System.getProperty("niagara.test.archive")
        assumeTrue(!path.isNullOrBlank(), "Set NIAGARA_TEST_ARCHIVE to the original APK")
        val dex = AppArchive(path!!).use { it.read("classes.dex") }
        assertEquals(NiagaraBuild.dexSha256, NativePatcher.sha256(dex))
        val classes = DexBackedDexFile.fromInputStream(Opcodes.getDefault(), ByteArrayInputStream(dex)).classes
        val home = MutableClass(classes.single { it.type == TouchLockoutEdits.homeActivityType })
        val method = home.methods.single { it.name == "onNewIntent" }
        val original = method.implementation!!.instructions.toList()
        TouchLockoutEdits.hookOnNewIntent { home }
        assertHook(home, 1, 2)
        assertEquals(original, method.implementation!!.instructions.toList().drop(1))
    }

    private fun assertHook(home: MutableClass, vararg registers: Int) {
        val call = home.methods.single { it.name == "onNewIntent" }.implementation!!.instructions.first()
        assertEquals(Opcode.INVOKE_STATIC, call.opcode)
        val reference = (call as ReferenceInstruction).reference as MethodReference
        assertEquals("Lio/github/wunderwungiel/patches/niagara/runtime/TouchReleaseActivity;", reference.definingClass)
        assertEquals("onHomeIntent", reference.name)
        assertEquals("V", reference.returnType)
        assertEquals(listOf("Landroid/app/Activity;", intent), reference.parameterTypes.map { it.toString() })
        call as FiveRegisterInstruction
        assertEquals(2, call.registerCount)
        assertEquals(registers.toList(), listOf(call.registerC, call.registerD))
    }

    private fun opcodes(type: MutableClass, name: String) =
        type.methods.single { it.name == name }.implementation!!.instructions.map { it.opcode }

    private fun parameters(type: String) = listOf(ImmutableMethodParameter(type, emptySet(), null))

    private fun method(name: String, returns: String = "V", parameter: String = intent, registers: Int = 3): Method =
        ImmutableMethod(
            TouchLockoutEdits.homeActivityType, name, parameters(parameter), returns, 1, emptySet(), emptySet(),
            ImmutableMethodImplementation(registers, listOf(
                ImmutableInstruction11n(Opcode.CONST_4, 0, 0),
                ImmutableInstruction35c(Opcode.INVOKE_VIRTUAL, 1, 1, 0, 0, 0, 0,
                    ImmutableMethodReference("Landroid/app/Activity;", "isFinishing", emptyList(), "Z")),
                ImmutableInstruction10x(Opcode.RETURN_VOID),
            ), emptyList(), emptyList()),
        )

    private fun home(
        methods: List<Method> = listOf(method("onNewIntent"), method("onStart")),
        name: String = TouchLockoutEdits.homeActivityType,
    ) = MutableClass(ImmutableClassDef(name, 1, "Ljava/lang/Object;", emptyList(), null, emptySet(), emptyList(), methods))
}
