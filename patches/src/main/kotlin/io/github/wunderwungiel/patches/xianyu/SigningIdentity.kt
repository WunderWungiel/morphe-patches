package io.github.wunderwungiel.patches.xianyu

import app.morphe.patcher.patch.PatchException
import io.github.wunderwungiel.patches.shared.native.NativePatcher
import java.io.ByteArrayOutputStream
import java.util.Base64
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/** Public PKCS#7 signer metadata only; no private key or original application code. */
internal object SigningIdentity {
    const val assetPath = "assets/morphe/xianyu/sdk-identity.zip"
    val imageHashes = linkedMapOf(
        "res/drawable/yw_1222.jpg" to "deda6274114c3ad35c809df7bd8dc83a5c49c74fe48f3188a13fc13fd9382063",
        "res/drawable/yw_acs.jpg" to "5a2222ef617718e6e450161af0064f9c2e3bca387d54dcc3aed0991e140f612a",
    )
    private const val signer = "MIIDjgYJKoZIhvcNAQcCoIIDfzCCA3sCAQExDzANBglghkgBZQMEAgEFADALBgkqhkiG9w0BBwGgggI/MIICOzCCAaSgAwIBAgIEVufOXzANBgkqhkiG9w0BAQUFADBhMQ4wDAYDVQQGEwVjaGluYTELMAkGA1UECBMCemoxCzAJBgNVBAcTAmh6MRAwDgYDVQQKEwdhbGliYWJhMRAwDgYDVQQLEwdhbGliYWJhMREwDwYDVQQDEwhpZGxlZmlzaDAgFw0xNjAzMTUwODU3MDNaGA8yMTE2MDIyMDA4NTcwM1owYTEOMAwGA1UEBhMFY2hpbmExCzAJBgNVBAgTAnpqMQswCQYDVQQHEwJoejEQMA4GA1UEChMHYWxpYmFiYTEQMA4GA1UECxMHYWxpYmFiYTERMA8GA1UEAxMIaWRsZWZpc2gwgZ8wDQYJKoZIhvcNAQEBBQADgY0AMIGJAoGBAIklP5GB2umIhmm138D++5H5YwxXX5PMcMjCC+SvexcU0/XVhwxZtz14SBrCnkn//EmkorRB/KOH6+7qK8sscVkEKdkBQS1jPV60RVKctXB3p4orDUb7+MErPHmqIpUsarIrgHN8Q0BKWUnYPxhyB2DuTRka25PukAPtLam1uxqTAgMBAAEwDQYJKoZIhvcNAQEFBQADgYEADqGT/LDeYO1tSnbZV6byvwD1EDqzFxQUl0W5WDkkzRuEr6NeNsKigzJ0SFZevONsi0wdqjH997Ru4sCZGV6XFzDusKQvUx6AcUrJnc867DFAa9GP1EUVj4tjjcgnh9wUqIQKkTSHiUetSufq7Bkl29BsmMwRzq9gVX980Ijzc+8xggETMIIBDwIBATBpMGExDjAMBgNVBAYTBWNoaW5hMQswCQYDVQQIEwJ6ajELMAkGA1UEBxMCaHoxEDAOBgNVBAoTB2FsaWJhYmExEDAOBgNVBAsTB2FsaWJhYmExETAPBgNVBAMTCGlkbGVmaXNoAgRW585fMA0GCWCGSAFlAwQCAQUAMA0GCSqGSIb3DQEBAQUABIGAEquobRWM3CUJgnka2OlvIB9fDRcmiu5IqBVsC0kYWc4ILdLvByvEqu0zOCJgEmWmSKAJsLjqSxkEe998U+rWoOueb6tpVAJZEheHflqg8oPnFfJcQfC4PhBC3SF0Kxr7UJHTC5rt2jToI8+ukXXuYdTrc8BQAbcywhDjz9t9TqQ="

    fun create(read: (String) -> ByteArray): ByteArray {
        val images = imageHashes.map { (path, hash) ->
            val bytes = read(path)
            if (NativePatcher.sha256(bytes) != hash) {
                throw PatchException("Unexpected Xianyu SDK security image: $path")
            }
            path to bytes
        }
        return ByteArrayOutputStream().also { output ->
            ZipOutputStream(output).use { zip ->
                (listOf("META-INF/BNDLTOOL.RSA" to Base64.getDecoder().decode(signer)) + images).forEach { (path, bytes) ->
                    zip.putNextEntry(ZipEntry(path).apply { time = 0 })
                    zip.write(bytes)
                    zip.closeEntry()
                }
            }
        }.toByteArray()
    }
}
