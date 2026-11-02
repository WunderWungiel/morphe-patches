package io.github.wunderwungiel.patches.stepsapp

import app.morphe.patcher.patch.PatchException
import java.io.ByteArrayInputStream
import java.io.DataInputStream

/** Reads the analyzed startup VM's constant tables without executing its native runtime. */
internal object PairipStrings {
    data class Binding(val type: String, val names: Int, val values: Int, val count: Int)

    // Table addresses independently recovered from the native string-initialization instruction.
    // Values, including SDK keys, are recovered only from the user's original; none are bundled.
    val bindings = listOf(
        Binding("Landroid/support/v4/graphics/drawable/irxj/mygmKfOGtJs;", 0x28e22, 0x4940, 43),
        Binding("Landroidx/appcompat/app/pB/IOKiMIT;", 0x26216, 0x468ed, 43),
        Binding("Landroidx/compose/material/ripple/uC/wolNFtWW;", 0x4dc73, 0x45bd9, 44),
        Binding("Landroidx/coordinatorlayout/widget/rYpU/QGrjGisPLaP;", 0x3f689, 0x19d3d, 58),
        Binding("Landroidx/core/graphics/drawable/ei/DbJOsmf;", 0x547f4, 0x57333, 38),
        Binding("Landroidx/glance/appwidget/action/ONkh/wijxXnFXz;", 0x49dea, 0x29b0, 61),
        Binding("Landroidx/room/eZ/hgjJHyv;", 0x7e, 0x11d62, 34),
        Binding("Landroidx/window/area/reflectionguard/YNp/SihizXLGkbJn;", 0x27bf9, 0x50c7e, 33),
        Binding("Lapp/rive/semantics/compose/BGa/oipHJHXCiirOno;", 0xcadf, 0x25ff0, 60),
        Binding("Lco/rocketapps/intelligence/tracking/backend/vBF/hrdkAycPOvjrjr;", 0x291e1, 0x61d21, 45),
        Binding("Lcom/appsflyer/sdk_base/referrer/hmz/beHoCdAbvDVUr;", 0x45b17, 0x3731, 46),
        Binding("Lcom/google/android/gms/ads/internal/offline/buffering/dxJ/YKfblZNxiMn;", 0x3cbc3, 0x17c92, 42),
        Binding("Lcom/google/android/gms/common/annotation/oJM/KVeSynRisO;", 0x121d8, 0x55fcf, 52),
        Binding("Lcom/google/android/gms/fitness/data/Khq/RrjXfPdfjTYe;", 0x60c24, 0x2cf74, 55),
        Binding("Lcom/google/android/gms/measurement/gD/sThymGPsrylL;", 0xa048, 0x278f0, 41),
        Binding("Lcom/google/android/gms/tasks/IEcd/pZqfENXxHYy;", 0x15828, 0x2a88d, 49),
        Binding("Lcom/revenuecat/purchases/paywalls/events/Xx/KFBxdU;", 0xe462, 0x546e8, 41),
        Binding("Lcom/stepsappgmbh/api/base/cyKM/VasEvvwmrrxf;", 0x4cae6, 0x166a5, 54),
        Binding("Lcom/stepsappgmbh/database/room/intervals/month/aROl/Ajmsyo;", 0x1623d, 0x3e20e, 50),
        Binding("Lcom/stepsappgmbh/database/room/weight/xD/TwjrX;", 0x3f119, 0x2b956, 48),
        Binding("Lcom/stepsappgmbh/database/room/weight/xD/tLxgQdfG;", 0x2c528, 0x3e9d6, 36),
        Binding("Lcom/stepsappgmbh/stepsapp/awards/SJm/xMGWIScLkiBx;", 0x42ada, 0x49915, 44),
        Binding("Lcom/stepsappgmbh/stepsapp/challenge/ui/create/hmeX/cQxDC;", 0x44652, 0x51178, 39),
        Binding("Lcom/stepsappgmbh/stepsapp/notifications/weekly/progress/bE/fwPLwl;", 0x40346, 0x5b649, 41),
        Binding("Lcom/stepsappgmbh/stepsapp/notifications/weekly/report/fRwb/FdoqhVSgoebOih;", 0x52f6, 0x19590, 45),
        Binding("Lcom/stepsappgmbh/stepsapp/share/composer/Nvps/TVBTcbLPeXJE;", 0x171bf, 0x489bf, 52),
        Binding("Lcom/stepsappgmbh/stepsapp/sync/google/fit/MK/oKsXTabuaaS;", 0x2b0a1, 0xd5fe, 46),
        Binding("Lio/sentry/android/core/internal/profiling/Ojek/MYLycz;", 0x3bfc8, 0x5b556, 42),
        Binding("Lio/sentry/android/core/internal/tombstone/aES/TbViPKiM;", 0x24667, 0x26d60, 44),
        Binding("Lio/sentry/android/replay/gestures/ZFki/BpRHXvpOv;", 0x363ee, 0x11245, 46),
        Binding("Lio/sentry/logger/Ky/ktuUbxfBhMkV;", 0x614d1, 0x352b3, 52),
        Binding("Lkotlin/jvm/functions/RLQp/fLdIgH;", 0x4b301, 0x578d0, 51),
    )

    fun recover(asset: ByteArray): Map<String, Map<String, String>> {
        StepsAppBuild.requireHash(asset, StepsAppBuild.startupSha256, "startup asset")
        val reader = Reader(asset)
        return bindings.associate { binding ->
            val names = reader.array(binding.names, binding.count).map(reader::string)
            val values = reader.array(binding.values, binding.count).map(reader::string)
            if (names.toSet().size != names.size || names.any { !it.matches(Regex("[A-Za-z][A-Za-z0-9]*")) }) {
                throw PatchException("StepsApp has invalid or duplicate protected field names.")
            }
            binding.type to names.zip(values).toMap()
        }
    }

    fun recoverDex(asset: ByteArray): ByteArray {
        StepsAppBuild.requireHash(asset, StepsAppBuild.startupSha256, "startup asset")
        val offset = 198426
        val size = Reader(asset).u32(offset + 32).toInt()
        if (size != 12256 || offset + size > asset.size ||
            !asset.copyOfRange(offset, offset + 4).contentEquals(byteArrayOf(100, 101, 120, 10))) {
            throw PatchException("StepsApp embedded lifecycle DEX has an unexpected header.")
        }
        return asset.copyOfRange(offset, offset + size).also {
            StepsAppBuild.requireHash(it, StepsAppBuild.recoveredDexSha256, "embedded lifecycle DEX")
        }
    }

    internal class Reader(private val bytes: ByteArray) {
        private fun range(at: Int, count: Int) {
            if (at < 0 || count < 0 || at.toLong() + count > bytes.size) {
                throw PatchException("StepsApp protected table points outside its asset.")
            }
        }

        fun u16(at: Int): Int {
            range(at, 2)
            return (bytes[at].toInt() and 255) or ((bytes[at + 1].toInt() and 255) shl 8)
        }

        fun u32(at: Int): Long {
            range(at, 4)
            return (0..3).fold(0L) { value, index ->
                value or ((bytes[at + index].toLong() and 255) shl (index * 8))
            }
        }

        fun address(at: Int): Int {
            if (bytes.isEmpty()) throw PatchException("Empty StepsApp protected asset.")
            return ((u32(at) xor (bytes.size.toLong() xor 0xffffffffL)) % bytes.size).toInt()
        }

        fun array(at: Int, expectedCount: Int): List<Int> {
            val count = (u16(at) xor at xor 0xffff) and 0xffff
            if (count != expectedCount || count !in 1..100) {
                throw PatchException("StepsApp protected array has an unexpected length.")
            }
            range(at + 2, count * 4)
            return List(count) { address(at + 2 + it * 4) }
        }

        fun string(at: Int): String {
            val descriptor = address(at)
            val data = address(descriptor)
            val key = address(descriptor + 4)
            val length = u16(data) xor u16(key)
            range(data, length + 2)
            range(key, minOf(length + 2, 256))
            val encoded = ByteArray(length + 2)
            encoded[0] = (length ushr 8).toByte()
            encoded[1] = length.toByte()
            for (index in 0 until length) {
                encoded[index + 2] = (bytes[data + index + 2].toInt() xor
                    bytes[key + ((index + 2) and 255)].toInt()).toByte()
            }
            try {
                return DataInputStream(ByteArrayInputStream(encoded)).use { it.readUTF() }
            } catch (error: java.io.UTFDataFormatException) {
                throw PatchException("StepsApp protected string has invalid modified UTF-8.", error)
            }
        }
    }
}
