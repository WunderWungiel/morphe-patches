package io.github.wunderwungiel.patches.eduvulcan

import com.reandroid.arsc.chunk.xml.AndroidManifestBlock
import io.github.wunderwungiel.patches.shared.native.NativePatcher
import java.io.ByteArrayInputStream
import java.util.zip.ZipFile
import kotlin.test.*

class EduVulcanArchiveTest {
    @Test
    fun `integration - the build profile matches the original archive`() {
        ZipFile(EduVulcanArchive.path).use { xapk ->
            assertEquals(setOf(
                "base.apk", "split_config.ar.apk", "split_config.arm64_v8a.apk", "split_config.de.apk",
                "split_config.en.apk", "split_config.es.apk", "split_config.et.apk", "split_config.fi.apk",
                "split_config.fr.apk", "split_config.hi.apk", "split_config.hu.apk", "split_config.in.apk",
                "split_config.it.apk", "split_config.ja.apk", "split_config.ko.apk", "split_config.ms.apk",
                "split_config.nl.apk", "split_config.pl.apk", "split_config.pt.apk", "split_config.ru.apk",
                "split_config.sv.apk", "split_config.th.apk", "split_config.tr.apk", "split_config.tvdpi.apk",
                "split_config.uk.apk", "split_config.vi.apk", "split_config.xxhdpi.apk", "split_config.xxxhdpi.apk",
                "split_config.zh.apk",
            ),
                xapk.entries().asSequence().filter { it.name.endsWith(".apk") }.map { it.name }.toSet())
        }
        val manifest = AndroidManifestBlock.load(ByteArrayInputStream(EduVulcanArchive.read("AndroidManifest.xml")))
        assertEquals(EduVulcanBuild.packageName, manifest.packageName)
        assertEquals(EduVulcanBuild.version, manifest.versionName)
        assertEquals(EduVulcanBuild.versionCode, manifest.versionCode)
        assertEquals(EduVulcanBuild.compatibility.targets.single().minSdk, manifest.minSdkVersion)
        assertEquals("base__abi,base__density", manifest.manifestElement.searchAttributeByName("requiredSplitTypes").valueAsString)
        for ((path, hash) in EduVulcanBuild.dexSha256 + (EduVulcanBuild.nativePath to EduVulcanBuild.nativeSha256)) {
            assertEquals(hash, NativePatcher.sha256(EduVulcanArchive.read(path)), path)
        }
    }
}
