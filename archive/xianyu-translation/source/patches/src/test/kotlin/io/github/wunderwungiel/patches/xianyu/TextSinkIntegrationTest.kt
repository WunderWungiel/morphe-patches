package io.github.wunderwungiel.patches.xianyu

import app.morphe.patcher.util.proxy.mutableTypes.MutableClass
import com.android.tools.smali.dexlib2.Opcodes
import com.android.tools.smali.dexlib2.dexbacked.DexBackedDexFile
import com.android.tools.smali.dexlib2.iface.ClassDef
import com.android.tools.smali.dexlib2.iface.reference.MethodReference
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction
import io.github.wunderwungiel.patches.shared.native.NativePatcher
import io.github.wunderwungiel.patches.util.AppArchive
import java.io.ByteArrayInputStream
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.junit.jupiter.api.Assumptions.assumeTrue

class TextSinkIntegrationTest {
    @Test
    fun `integration - redirect text sinks across the authorized original`() {
        val path = System.getProperty("xianyu.test.archive")
        assumeTrue(!path.isNullOrBlank(), "Set XIANYU_TEST_ARCHIVE to an authorized external original")
        AppArchive(path!!).use { archive ->
            val classes = XianyuBuild.dexSha256ByName.keys.flatMap { name ->
                val bytes = archive.read(name)
                assertEquals(XianyuBuild.dexSha256ByName.getValue(name), NativePatcher.sha256(bytes), name)
                DexBackedDexFile.fromInputStream(Opcodes.getDefault(), ByteArrayInputStream(bytes)).classes
            }
            val superclasses = HashMap<String, String?>(classes.size * 2)
            classes.forEach { superclasses[it.type] = it.superclass }
            val hierarchy = ClassHierarchy { superclasses[it] }
            var touchedClasses = 0
            var rewritten = 0
            val byName = sortedMapOf<String, Int>()
            for (definition in classes) {
                if (!hasCandidate(definition)) continue
                val mutable = MutableClass(definition)
                val count = TextSinkEdits.apply(mutable, hierarchy)
                if (count == 0) continue
                touchedClasses++
                rewritten += count
                mutable.methods.forEach { method ->
                    method.implementation?.instructions?.forEach {
                        val reference = (it as? ReferenceInstruction)?.reference as? MethodReference
                        if (reference?.definingClass == TextSinkEdits.helperClass) byName.merge(reference.name, 1, Int::plus)
                    }
                }
            }
            println("TEXT-SINKS classes=${classes.size} touchedClasses=$touchedClasses rewritten=$rewritten byHelper=$byName")
            assertTrue(rewritten > 1000, "Expected many redirected call sites, found $rewritten")
        }
    }

    private fun hasCandidate(definition: ClassDef) = definition.methods.any { method ->
        method.implementation?.instructions?.any(TextSinkEdits::mayContainSink) == true
    }
}
