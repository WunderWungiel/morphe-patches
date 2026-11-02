package pl.edu.patches.xianyu

import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.SupportedAbi
import app.morphe.patcher.util.proxy.mutableTypes.MutableClass
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.Opcodes
import com.android.tools.smali.dexlib2.dexbacked.DexBackedDexFile
import com.android.tools.smali.dexlib2.iface.Method
import com.android.tools.smali.dexlib2.iface.instruction.OffsetInstruction
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction
import com.android.tools.smali.dexlib2.iface.reference.StringReference
import com.android.tools.smali.dexlib2.immutable.ImmutableClassDef
import com.android.tools.smali.dexlib2.immutable.ImmutableMethod
import com.android.tools.smali.dexlib2.immutable.ImmutableMethodImplementation
import com.android.tools.smali.dexlib2.immutable.ImmutableMethodParameter
import com.android.tools.smali.dexlib2.immutable.instruction.*
import com.android.tools.smali.dexlib2.immutable.reference.ImmutableMethodReference
import com.android.tools.smali.dexlib2.immutable.reference.ImmutableStringReference
import org.junit.jupiter.api.Assumptions.assumeTrue
import pl.edu.patches.eduvulcan.NativePatcher
import java.io.ByteArrayInputStream
import java.io.File
import java.security.cert.CertificateFactory
import java.util.zip.ZipFile
import java.util.zip.ZipInputStream
import kotlin.test.*

class XianyuPatchTest {
    @Test
    fun `both features share one hidden signing compatibility dependency`() {
        assertTrue(signingCompatibilityPatch in guestSearchPatch.dependencies)
        assertTrue(signingCompatibilityPatch in guestSharingPatch.dependencies)
        assertNull(signingCompatibilityPatch.name)
        val runtime = javaClass.getResourceAsStream("/extensions/xianyu/runtime.rve")!!.use { it.readBytes() }
        val classes = DexBackedDexFile.fromInputStream(Opcodes.getDefault(), ByteArrayInputStream(runtime)).classes
        assertTrue(classes.any { it.type == SigningCompatibilityEdits.helperClass })
        assertTrue(classes.any { it.type == GuestSharingEdits.helperClass })
        assertFalse(classes.any { it.type.startsWith("Lcom/taobao/") })
    }

    @Test
    fun `SDK identity creation rejects unknown security image bytes`() {
        assertFailsWith<PatchException> { SigningIdentity.create { byteArrayOf(1, 2, 3) } }
    }

    @Test
    fun `patches are non-experimental selected by default and restricted to the analyzed ARM64 APKM`() {
        listOf(guestSearchPatch, guestSharingPatch).forEach { patch ->
            assertTrue(patch.default)
            val compatibility = patch.compatibility!!.single()
            assertEquals("com.taobao.idlefish", compatibility.packageName)
            assertEquals("APKM", compatibility.apkFileType!!.name)
            val target = compatibility.targets.single()
            assertFalse(target.isExperimental)
            assertEquals("7.28.86.1", target.version)
            assertEquals(mapOf(SupportedAbi.ARM64_V8A to 529), target.versionCodes)
        }
    }

    @Test
    fun `search callback returns null and preserves every byte outside its prologue`() {
        val edit = SearchLoginNativePatch.build.edits.single()
        val original = ByteArray(256) { (it * 13).toByte() }
        edit.pattern.bytes.copyInto(original, 64)
        val expected = original.copyOf().also {
            byteArrayOf(0xe0.toByte(), 0x03, 0x16, 0xaa.toByte(), 0xc0.toByte(), 0x03, 0x5f, 0xd6.toByte())
                .copyInto(it, 64)
        }
        val fixture = SearchLoginNativePatch.build.copy(
            originalSha256 = NativePatcher.sha256(original),
            patchedSha256 = NativePatcher.sha256(expected),
        )
        val result = NativePatcher.applyBuild(original, fixture)
        assertContentEquals(expected, result)
        assertContentEquals(original.copyOfRange(72, original.size), result.copyOfRange(72, result.size))
        assertFailsWith<PatchException> { SearchLoginNativePatch.apply(original) }
        assertFailsWith<PatchException> { NativePatcher.applyBuild(result, fixture) }
    }

    @Test
    fun `sharing intercepts item routes before page navigation and preserves original fallback`() {
        val (route, activity) = fixture()
        val originalRoute = route.methods.single().implementation!!.instructions.toList()
        val startup = activity.methods.single { it.name == "onCreate" }
        val originalSetup = startup.implementation!!.instructions.take(3).toList()
        val other = activity.methods.single { it.name == "explicitLogin" }
        val otherBody = other.implementation!!.instructions.toList()
        GuestSharingEdits.apply(route)
        assertEquals(GuestSharingEdits.originalUrls, urls(route))
        val instructions = startup.implementation!!.instructions
        assertEquals(originalSetup, instructions.take(3))
        assertEquals(Opcode.IF_NEZ, instructions[3].opcode)
        val routeInstructions = route.methods.single().implementation!!.instructions
        val helper = routeInstructions.indexOfFirst {
            ((it as? ReferenceInstruction)?.reference as? com.android.tools.smali.dexlib2.iface.reference.MethodReference)
                ?.definingClass == GuestSharingEdits.helperClass
        }
        assertTrue(helper >= 0)
        assertEquals(Opcode.IF_EQZ, routeInstructions[helper + 2].opcode)
        val fallback = routeInstructions[helper + 2] as com.android.tools.smali.dexlib2.builder.BuilderOffsetInstruction
        assertEquals(Opcode.INVOKE_STATIC, fallback.target.location.instruction!!.opcode)
        assertEquals("parse", ((fallback.target.location.instruction as ReferenceInstruction).reference as
            com.android.tools.smali.dexlib2.iface.reference.MethodReference).name)
        assertEquals(Opcode.RETURN, routeInstructions[helper + 3].opcode)
        assertEquals(originalRoute, routeInstructions.filterIndexed { index, _ ->
            index !in (helper - 2)..(helper + 3)
        })
        assertEquals(otherBody, other.implementation!!.instructions)
    }

    @Test
    fun `sharing rejects missing ambiguous and modified targets before changing either class`() {
        for (variant in listOf("missing URL", "duplicate URL", "wrong registers")) {
            val (route, activity) = fixture(variant)
            val originalUrls = urls(route)
            val originalActivity = activity.methods.single { it.name == "onCreate" }.implementation!!.instructions.toList()
            assertFailsWith<PatchException> { GuestSharingEdits.apply(route) }
            assertEquals(originalUrls, urls(route))
            assertEquals(originalActivity, activity.methods.single { it.name == "onCreate" }.implementation!!.instructions)
        }
        val (route, activity) = fixture()
        GuestSharingEdits.apply(route)
        assertFailsWith<PatchException> { GuestSharingEdits.apply(route) }
    }

    @Test
    fun `integration - verify both edits against the authorized external APKM`() {
        val path = System.getProperty("xianyu.test.apkm")
        assumeTrue(!path.isNullOrBlank(), "Set XIANYU_TEST_APKM to an authorized external original")
        ZipFile(File(path!!)).use { archive ->
            val base = archive.getInputStream(archive.getEntry("base.apk")).use { it.readBytes() }
            val initDex = entry(base, "classes2.dex")
            assertEquals(SigningCompatibilityEdits.originalDexSha256, NativePatcher.sha256(initDex))
            val initClasses = DexBackedDexFile.fromInputStream(Opcodes.getDefault(), ByteArrayInputStream(initDex)).classes
            val initializer = MutableClass(initClasses.single { it.type == SigningCompatibilityEdits.initializerClass })
            val startup = initializer.methods.single { it.name == "b" && it.returnType == "I" }
            val originalBody = startup.implementation!!.instructions.toList()
            SigningCompatibilityEdits.apply(initializer)
            assertEquals(originalBody, startup.implementation!!.instructions.drop(2))
            assertEquals(Opcode.INVOKE_STATIC_RANGE, startup.implementation!!.instructions[0].opcode)
            assertEquals(Opcode.MOVE_RESULT_OBJECT, startup.implementation!!.instructions[1].opcode)
            assertFailsWith<PatchException> { SigningCompatibilityEdits.apply(initializer) }
            val identity = SigningIdentity.create { entry(base, it) }
            assertContentEquals(identity, SigningIdentity.create { entry(base, it) })
            SigningIdentity.imageHashes.keys.forEach { assertContentEquals(entry(base, it), entry(identity, it)) }
            val certificates = CertificateFactory.getInstance("X.509").generateCertificates(
                ByteArrayInputStream(entry(identity, "META-INF/BNDLTOOL.RSA")))
            assertEquals(1, certificates.size)
            assertEquals("e4c15e30502f8da0e878e0fe73877403b8d99f8f761809507a6512ecfed84909",
                NativePatcher.sha256(certificates.single().encoded))
            val dex = entry(base, "classes9.dex")
            assertEquals(XianyuBuild.dexSha256, NativePatcher.sha256(dex))
            val classes = DexBackedDexFile.fromInputStream(Opcodes.getDefault(), ByteArrayInputStream(dex)).classes
            val route = MutableClass(classes.single { it.type == GuestSharingEdits.routeClass })
            val activity = MutableClass(classes.single { it.type == GuestSharingEdits.activityClass })
            GuestSharingEdits.apply(route)
            assertEquals(GuestSharingEdits.originalUrls, urls(route))
            val split = archive.getInputStream(archive.getEntry("split_config.arm64_v8a.apk")).use { it.readBytes() }
            val library = entry(split, "lib/arm64-v8a/libapp.so")
            val patched = SearchLoginNativePatch.apply(library)
            assertEquals(XianyuBuild.searchNativeSha256, NativePatcher.sha256(patched))
            val at = SearchLoginNativePatch.build.edits.single().pattern.find(library, "search callback")
            assertEquals(0xd6a428, at)
            assertContentEquals(library.copyOfRange(0, at), patched.copyOfRange(0, at))
            assertContentEquals(library.copyOfRange(at + 8, library.size), patched.copyOfRange(at + 8, patched.size))
            assertFailsWith<PatchException> { SearchLoginNativePatch.apply(patched) }
        }
    }

    private fun fixture(variant: String = ""): Pair<MutableClass, MutableClass> {
        val routeName = GuestSharingEdits.routeClass
        val activityName = GuestSharingEdits.activityClass
        val urls = GuestSharingEdits.originalUrls.toMutableList()
        if (variant == "missing URL") urls.removeAt(0)
        if (variant == "duplicate URL") urls.add(urls.first())
        val routing = ImmutableMethod(routeName, "checkInterrupt", listOf(
            "Landroid/content/Context;", "Ljava/lang/String;",
            "Lcom/taobao/idlefish/protocol/nav/IRouteRequest;",
        ).map { ImmutableMethodParameter(it, emptySet(), null) }, "Z", 1, emptySet(), emptySet(),
            ImmutableMethodImplementation(if (variant == "wrong registers") 8 else 9, urls.map {
                ImmutableInstruction21c(Opcode.CONST_STRING, 0, ImmutableStringReference(it))
            } + listOf(ImmutableInstruction35c(Opcode.INVOKE_STATIC, 1, 7, 0, 0, 0, 0,
                ImmutableMethodReference("Landroid/net/Uri;", "parse", listOf("Ljava/lang/String;"), "Landroid/net/Uri;")),
                ImmutableInstruction11n(Opcode.CONST_4, 0, 0), ImmutableInstruction11x(Opcode.RETURN, 0)),
                emptyList(), emptyList()))
        val parent = "Lcom/taobao/idlefish/preinstall/glue/weex/activity/WeexWebViewActivity;"
        val startup = ImmutableMethod(activityName, "onCreate", listOf(ImmutableMethodParameter("Landroid/os/Bundle;", emptySet(), null)),
            "V", 4, emptySet(), emptySet(), ImmutableMethodImplementation(3, listOf(
                ImmutableInstruction35c(Opcode.INVOKE_SUPER, 2, 1, 2, 0, 0, 0,
                    ImmutableMethodReference(parent, "onCreate", listOf("Landroid/os/Bundle;"), "V")),
                ImmutableInstruction35c(Opcode.INVOKE_INTERFACE, 1, 0, 0, 0, 0, 0,
                    ImmutableMethodReference("Lcom/taobao/idlefish/protocol/login/LoginInfo;", "isLogin", emptyList(), "Z")),
                ImmutableInstruction11x(Opcode.MOVE_RESULT, 0),
                ImmutableInstruction21t(Opcode.IF_NEZ, 0, 8),
                ImmutableInstruction35c(Opcode.INVOKE_INTERFACE, 2, 0, 1, 0, 0, 0,
                    ImmutableMethodReference("Lcom/taobao/idlefish/protocol/login/LoginOperation;", "login",
                        listOf("Lcom/taobao/idlefish/protocol/login/callback/LoginCallBack;"), "V")),
                ImmutableInstruction35c(Opcode.INVOKE_SUPER, 1, 1, 0, 0, 0, 0,
                    ImmutableMethodReference(parent, "finish", emptyList(), "V")),
                ImmutableInstruction10x(Opcode.RETURN_VOID),
            ), emptyList(), emptyList()))
        val unrelated = ImmutableMethod(activityName, "explicitLogin", emptyList(), "V", 1, emptySet(), emptySet(),
            ImmutableMethodImplementation(1, listOf(ImmutableInstruction10x(Opcode.RETURN_VOID)), emptyList(), emptyList()))
        return mutableClass(routeName, listOf(routing)) to mutableClass(activityName, listOf(startup, unrelated))
    }

    private fun mutableClass(name: String, methods: List<Method>) = MutableClass(ImmutableClassDef(
        name, 1, "Ljava/lang/Object;", emptyList(), null, emptySet(), emptyList(), methods,
    ))

    private fun urls(type: MutableClass): List<String> = type.methods.single {
        it.name == "checkInterrupt" && it.parameterTypes.size == 3
    }
        .implementation!!.instructions.mapNotNull {
            ((it as? ReferenceInstruction)?.reference as? StringReference)?.string
        }.filter { it.contains("/idle-moyu-share/pages/share?") }

    private fun entry(apk: ByteArray, name: String): ByteArray = ZipInputStream(ByteArrayInputStream(apk)).use { zip ->
        generateSequence { zip.nextEntry }.first { it.name == name }
        zip.readBytes()
    }
}
