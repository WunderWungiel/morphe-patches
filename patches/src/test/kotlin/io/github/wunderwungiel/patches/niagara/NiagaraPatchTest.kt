package io.github.wunderwungiel.patches.niagara

import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.SupportedAbi
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.Opcodes
import com.android.tools.smali.dexlib2.dexbacked.DexBackedDexFile
import com.android.tools.smali.dexlib2.iface.Method
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction
import com.android.tools.smali.dexlib2.iface.reference.FieldReference
import com.android.tools.smali.dexlib2.iface.reference.MethodReference
import com.android.tools.smali.dexlib2.iface.reference.TypeReference
import com.android.tools.smali.dexlib2.immutable.ImmutableClassDef
import com.android.tools.smali.dexlib2.immutable.ImmutableField
import com.android.tools.smali.dexlib2.immutable.ImmutableMethod
import com.android.tools.smali.dexlib2.immutable.ImmutableMethodImplementation
import com.android.tools.smali.dexlib2.immutable.ImmutableMethodParameter
import com.android.tools.smali.dexlib2.immutable.instruction.ImmutableInstruction10x
import com.android.tools.smali.dexlib2.immutable.instruction.ImmutableInstruction11n
import java.io.ByteArrayInputStream
import javax.xml.parsers.DocumentBuilderFactory
import kotlin.test.*
import org.w3c.dom.Document
import org.w3c.dom.Element

class NiagaraPatchTest {
    private val androidNs = "http://schemas.android.com/apk/res/android"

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
    fun `declares the settings permission once and keeps the rest of the manifest`() {
        val doc = manifest(TouchLockoutEdits.homeActivityName)
        TouchLockoutEdits.addSettingsPermission(doc)
        val permission = doc.documentElement.firstChild as Element
        assertEquals("uses-permission", permission.nodeName)
        assertEquals("android.permission.WRITE_SECURE_SETTINGS", permission.getAttributeNS(androidNs, "name"))
        assertEquals(1, permission.attributes.length)
        assertEquals(1, activities(doc).size)
        assertFailsWith<PatchException> { TouchLockoutEdits.addSettingsPermission(doc) }
        assertEquals(1, doc.getElementsByTagName("uses-permission").length)
    }

    @Test
    fun `premium patch is restricted to the analyzed build`() {
        assertEquals("Unlock premium", unlockPremiumPatch.name)
        assertEquals("Unlocks Niagara Pro and skips the 7-day trial prompt.", unlockPremiumPatch.description)
        assertTrue(unlockPremiumPatch.default)
        val compatibility = unlockPremiumPatch.compatibility!!.single()
        assertEquals("bitpit.launcher", compatibility.packageName)
        val target = compatibility.targets.single()
        assertEquals("1.16.42", target.version)
        assertEquals(SupportedAbi.entries.associateWith { 1649 }, target.versionCodes)
        assertEquals(26, target.minSdk)
        assertFalse(target.isExperimental)
    }

    @Test
    fun `validate accepts only 1_16_42 build 1649`() {
        NiagaraBuild.validate("bitpit.launcher", "1.16.42", "1649")
        assertFailsWith<PatchException> { NiagaraBuild.validate("bitpit.launcher.beta", "1.16.42", "1649") }
        assertFailsWith<PatchException> { NiagaraBuild.validate("bitpit.launcher", "1.16.43", "1649") }
        assertFailsWith<PatchException> { NiagaraBuild.validate("bitpit.launcher", "1.16.42", "1650") }
    }

    @Test
    fun `one ui touch delay patch is non-experimental and not selected by default`() {
        assertEquals("Fix One UI touch delay", fixTouchDelayPatch.name)
        assertFalse(fixTouchDelayPatch.default)
        val compatibility = fixTouchDelayPatch.compatibility!!.single()
        assertEquals("bitpit.launcher", compatibility.packageName)
        val target = compatibility.targets.single()
        assertFalse(target.isExperimental)
        assertEquals("1.16.42", target.version)
        assertEquals(SupportedAbi.entries.associateWith { 1649 }, target.versionCodes)
        assertEquals(26, target.minSdk)
    }

    @Test
    fun `declares the shizuku client once`() {
        val doc = manifest(TouchLockoutEdits.homeActivityName)
        ShizukuClient.declare(doc)
        val permission = doc.documentElement.firstChild as Element
        assertEquals("uses-permission", permission.nodeName)
        assertEquals(ShizukuClient.permission, permission.getAttributeNS(androidNs, "name"))
        val provider = doc.getElementsByTagName("provider").item(0) as Element
        assertEquals("application", provider.parentNode.nodeName)
        assertEquals("rikka.shizuku.ShizukuProvider", provider.getAttributeNS(androidNs, "name"))
        assertEquals("bitpit.launcher.shizuku", provider.getAttributeNS(androidNs, "authorities"))
        assertEquals("true", provider.getAttributeNS(androidNs, "exported"))
        assertEquals("android.permission.INTERACT_ACROSS_USERS_FULL", provider.getAttributeNS(androidNs, "permission"))
        assertEquals(1, activities(doc).size)
        assertFailsWith<PatchException> { ShizukuClient.declare(doc) }
        assertEquals(1, doc.getElementsByTagName("provider").length)
    }

    @Test
    fun `icon search must have the expected shape`() {
        val key = "Lb/Key;"
        val closing = "Lb/Closing;"
        fun constructor(type: String, vararg parameters: String) = method(type, "<init>", parameters.toList(), "V")
        fun type(name: String, methods: List<Method>, fields: List<String> = emptyList()) = ImmutableClassDef(
            name, 1, "Ljava/lang/Object;", emptyList(), null, emptySet(),
            fields.mapIndexed { index, field -> ImmutableField(name, "f$index", field, 1, null, emptyList(), emptySet()) },
            methods,
        )
        val fields = listOf(HOME_ACTIVITY_TYPE, "Landroid/widget/ImageView;",
            "Landroid/graphics/RectF;", "Landroid/graphics/RectF;", closing, "J")
        val view = CloseToIconEdits.iconViewType
        val methods = listOf(constructor(view, "Landroid/content/Context;"), method(view, "onGlobalLayout", emptyList(), "V"))
        val helpers = listOf(
            type(closing, listOf(constructor(closing, key, "Landroid/os/Message;"))),
            type(key, listOf(constructor(key, "Landroid/content/ComponentName;", "Landroid/os/UserHandle;"))),
        )
        fun check(vararg types: ImmutableClassDef) =
            CloseToIconEdits.checkIconSearch { name -> types.singleOrNull { it.type == name } }

        check(type(view, methods, fields), *helpers.toTypedArray())
        assertFailsWith<PatchException> { check(*helpers.toTypedArray()) }
        assertFailsWith<PatchException> { check(type(view, methods, fields), helpers[0]) }
        for (index in 0..4) {
            val fewer = fields.filterIndexed { i, _ -> i != index }
            assertFailsWith<PatchException> { check(type(view, methods, fewer), *helpers.toTypedArray()) }
        }
        for (method in methods) {
            assertFailsWith<PatchException> { check(type(view, methods - method, fields), *helpers.toTypedArray()) }
        }
    }

    @Test
    fun `close to icon patch is restricted to the analyzed build and not selected by default`() {
        assertEquals("Close apps into their icon", closeToIconPatch.name)
        assertFalse(closeToIconPatch.default)
        val target = closeToIconPatch.compatibility!!.single().targets.single()
        assertEquals("1.16.42", target.version)
        assertFalse(target.isExperimental)
    }

    @Test
    fun `both weather patches are selected by default and restricted to the analyzed build`() {
        for ((patch, name) in listOf(openMeteoPatch to "Open-Meteo weather", openBreezyWeatherPatch to "Open Breezy Weather")) {
            assertEquals(name, patch.name)
            assertTrue(patch.default)
            assertEquals(NiagaraBuild.compatibility, patch.compatibility!!.single())
        }
    }

    @Test
    fun `runtime brings every class it needs`() {
        val dex = javaClass.classLoader.getResourceAsStream("extensions/niagara.mpe")!!.use { it.readBytes() }
        val file = DexBackedDexFile.fromInputStream(Opcodes.getDefault(), ByteArrayInputStream(dex))
        val own = file.classes.map { it.type }.toSet()
        val used = file.classes.flatMap { type ->
            listOfNotNull(type.superclass) + type.interfaces + type.fields.map { it.type } + type.methods.flatMap { method ->
                method.parameterTypes.map { it.toString() } + method.returnType +
                    method.implementation?.instructions?.toList().orEmpty().mapNotNull { instruction ->
                        when (val reference = (instruction as? ReferenceInstruction)?.reference) {
                            is MethodReference -> reference.definingClass
                            is FieldReference -> reference.definingClass
                            is TypeReference -> reference.type
                            else -> null
                        }
                    }
            }
        }.map { it.trimStart('[') }.filter { it.startsWith("L") }.toSet()
        val android = listOf("Landroid/", "Ljava/", "Ljavax/", "Ldalvik/", "Lorg/json/")
        assertEquals(emptySet(), used.filter { type -> type !in own && android.none(type::startsWith) }.toSet())
    }

    private fun method(
        owner: String, name: String, parameters: List<String>, returns: String, registers: Int = parameters.size + 2,
    ): Method = ImmutableMethod(
        owner, name, parameters.map { ImmutableMethodParameter(it, emptySet(), null) }, returns, 1, emptySet(), emptySet(),
        ImmutableMethodImplementation(registers, listOf(
            ImmutableInstruction11n(Opcode.CONST_4, 0, 0),
            ImmutableInstruction10x(Opcode.RETURN_VOID),
        ), emptyList(), emptyList()),
    )
}
