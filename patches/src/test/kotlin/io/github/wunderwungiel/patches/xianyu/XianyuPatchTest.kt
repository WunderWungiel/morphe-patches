package io.github.wunderwungiel.patches.xianyu

import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.SupportedAbi
import app.morphe.patcher.util.proxy.mutableTypes.MutableClass
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.Opcodes
import com.android.tools.smali.dexlib2.dexbacked.DexBackedDexFile
import com.android.tools.smali.dexlib2.iface.Method
import com.android.tools.smali.dexlib2.iface.instruction.FiveRegisterInstruction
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
import com.android.tools.smali.dexlib2.immutable.reference.ImmutableTypeReference
import io.github.wunderwungiel.patches.shared.native.NativePatcher
import io.github.wunderwungiel.patches.util.AppArchive
import java.io.ByteArrayInputStream
import java.security.cert.CertificateFactory
import java.util.zip.ZipInputStream
import kotlin.test.*
import org.junit.jupiter.api.Assumptions.assumeTrue

class XianyuPatchTest {
    @Test
    fun `both features share one hidden signing compatibility dependency`() {
        assertTrue(signingCompatibilityPatch in guestSearchPatch.dependencies)
        assertTrue(signingCompatibilityPatch in guestSharingPatch.dependencies)
        assertTrue(signingCompatibilityPatch in allowScreenshotsPatch.dependencies)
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
    fun `patches are non-experimental selected by default and restricted to the analyzed ARM64 build`() {
        listOf(guestSearchPatch, guestSharingPatch, allowScreenshotsPatch).forEach { patch ->
            assertTrue(patch.default)
            val compatibility = patch.compatibility!!.single()
            assertEquals("com.taobao.idlefish", compatibility.packageName)
            assertNull(compatibility.apkFileType)
            val target = compatibility.targets.single()
            assertFalse(target.isExperimental)
            assertEquals("7.29.42.2", target.version)
            assertEquals(mapOf(SupportedAbi.ARM64_V8A to 532), target.versionCodes)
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
        assertEquals(8, (routeInstructions[helper - 2] as FiveRegisterInstruction).registerC)
        val open = routeInstructions[helper] as FiveRegisterInstruction
        assertEquals(listOf(6, 7, 4), listOf(open.registerC, open.registerD, open.registerE))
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
    fun `screenshots nop only the secure flag call and silence the detector`() {
        val classes = screenshotFixture()
        val before = classes.mapValues { (_, c) -> c.methods.associate { it.name to it.implementation!!.instructions.toList() } }
        ScreenshotEdits.apply { classes.getValue(it) }
        ScreenshotEdits.secureSites.values.flatten().forEach { site ->
            val old = before.getValue(site.type).getValue(site.name)
            val now = classes.getValue(site.type).methods.single { it.name == site.name }.implementation!!.instructions
            assertEquals(old.size, now.size)
            assertEquals(Opcode.NOP, now[1].opcode)
            assertEquals(old[0], now[0])
            assertEquals(old.drop(2), now.drop(2))
        }
        val callback = classes.getValue(ScreenshotEdits.callbackClass).methods.single().implementation!!.instructions
        val original = before.getValue(ScreenshotEdits.callbackClass).getValue("onScreenshotCreated")
        assertEquals(Opcode.RETURN_VOID, callback[0].opcode)
        assertEquals(original, callback.drop(1))
        assertEquals(11, ScreenshotEdits.secureSites.values.sumOf { it.size })
    }

    @Test
    fun `screenshots reject modified targets before changing any class`() {
        for (variant in listOf("literal", "register", "missing", "callback", "patched")) {
            val classes = screenshotFixture(variant)
            val before = classes.mapValues { (_, c) -> c.methods.map { it.implementation?.instructions?.toList() } }
            assertFailsWith<PatchException> { ScreenshotEdits.apply { classes.getValue(it) } }
            assertEquals(before, classes.mapValues { (_, c) -> c.methods.map { it.implementation?.instructions?.toList() } })
        }
        val classes = screenshotFixture()
        ScreenshotEdits.apply { classes.getValue(it) }
        assertFailsWith<PatchException> { ScreenshotEdits.apply { classes.getValue(it) } }
    }

    private fun screenshotFixture(variant: String = ""): Map<String, MutableClass> {
        val window = ImmutableMethodReference("Landroid/view/Window;", "addFlags", listOf("I"), "V")
        val result = LinkedHashMap<String, MutableClass>()
        var first = true
        ScreenshotEdits.secureSites.values.flatten().forEach { site ->
            val bad = first
            first = false
            val flag = if (variant == "literal" && bad) 0x1000 else 0x2000
            val flagRegister = if (variant == "register" && bad) 1 else 0
            val body = mutableListOf<com.android.tools.smali.dexlib2.iface.instruction.Instruction>(
                ImmutableInstruction21s(Opcode.CONST_16, flagRegister, flag),
                ImmutableInstruction35c(Opcode.INVOKE_VIRTUAL, 2, 1, 0, 0, 0, 0, window),
                ImmutableInstruction10x(Opcode.RETURN_VOID),
            )
            if (variant == "patched" && bad) body[1] = ImmutableInstruction10x(Opcode.NOP)
            val name = if (variant == "missing" && bad) "renamed" else site.name
            val method = ImmutableMethod(site.type, name, site.parameters.map { ImmutableMethodParameter(it, emptySet(), null) },
                "V", 1, emptySet(), emptySet(), ImmutableMethodImplementation(site.registers, body, emptyList(), emptyList()))
            result[site.type] = mutableClass(site.type, listOf(method))
        }
        val runnable = if (variant == "callback") "Lother;" else "Lcom/taobao/idlefish/init/fishlog/ScreenshotCaptureInit\$1\$1;"
        val callback = ImmutableMethod(ScreenshotEdits.callbackClass, "onScreenshotCreated",
            listOf(ImmutableMethodParameter("Ljava/lang/String;", emptySet(), null)), "V", 1, emptySet(), emptySet(),
            ImmutableMethodImplementation(5, listOf(
                ImmutableInstruction21c(Opcode.NEW_INSTANCE, 0, ImmutableTypeReference(runnable)),
                ImmutableInstruction10x(Opcode.RETURN_VOID),
            ), emptyList(), emptyList()))
        result[ScreenshotEdits.callbackClass] = mutableClass(ScreenshotEdits.callbackClass, listOf(callback))
        return result
    }

    @Test
    fun `integration - verify Xianyu edits against the authorized external original`() {
        val path = System.getProperty("xianyu.test.archive")
        assumeTrue(!path.isNullOrBlank(), "Set XIANYU_TEST_ARCHIVE to an authorized external original")
        AppArchive(path!!).use { archive ->
            val initDex = archive.read(SigningCompatibilityEdits.dexName)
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
            val identity = SigningIdentity.create { archive.read(it) }
            assertContentEquals(identity, SigningIdentity.create { archive.read(it) })
            SigningIdentity.imageHashes.keys.forEach { assertContentEquals(archive.read(it), entry(identity, it)) }
            val certificates = CertificateFactory.getInstance("X.509").generateCertificates(
                ByteArrayInputStream(entry(identity, "META-INF/BNDLTOOL.RSA")))
            assertEquals(1, certificates.size)
            assertEquals("e4c15e30502f8da0e878e0fe73877403b8d99f8f761809507a6512ecfed84909",
                NativePatcher.sha256(certificates.single().encoded))
            val dex = archive.read(XianyuBuild.sharingDex)
            assertEquals(XianyuBuild.dexSha256, NativePatcher.sha256(dex))
            val classes = DexBackedDexFile.fromInputStream(Opcodes.getDefault(), ByteArrayInputStream(dex)).classes
            val route = MutableClass(classes.single { it.type == GuestSharingEdits.routeClass })
            GuestSharingEdits.apply(route)
            assertEquals(GuestSharingEdits.originalUrls, urls(route))
            ScreenshotEdits.dexSha256.forEach { (name, hash) -> assertEquals(hash, NativePatcher.sha256(archive.read(name))) }
            val screenshotClasses = ScreenshotEdits.dexSha256.keys.flatMap { name ->
                DexBackedDexFile.fromInputStream(Opcodes.getDefault(), ByteArrayInputStream(archive.read(name))).classes
            }.associate { it.type to MutableClass(it) }
            ScreenshotEdits.apply { screenshotClasses.getValue(it) }
            assertFailsWith<PatchException> { ScreenshotEdits.apply { screenshotClasses.getValue(it) } }
            val library = archive.read("lib/arm64-v8a/libapp.so")
            val patched = SearchLoginNativePatch.apply(library)
            assertEquals(XianyuBuild.searchNativeSha256, NativePatcher.sha256(patched))
            val at = SearchLoginNativePatch.build.edits.single().pattern.find(library, "search callback")
            assertEquals(0xd60694, at)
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
            ImmutableMethodImplementation(if (variant == "wrong registers") 10 else 9, urls.map {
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
