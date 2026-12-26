package io.github.wunderwungiel.patches.batteryguru

import app.morphe.patcher.patch.PatchException
import kotlin.test.Test
import kotlin.test.assertFailsWith

class BatteryGuruPatchTest {
    @Test
    fun `accepts only the analyzed build`() {
        BatteryGuruBuild.validate("com.paget96.batteryguru", "2.5.1.5", "750")
        for ((packageName, version, code) in listOf(
            Triple("other", "2.5.1.5", "750"),
            Triple("com.paget96.batteryguru", "2.5.1.6", "750"),
            Triple("com.paget96.batteryguru", "2.5.1.5", "751"),
        )) {
            assertFailsWith<PatchException> { BatteryGuruBuild.validate(packageName, version, code) }
        }
    }
}
