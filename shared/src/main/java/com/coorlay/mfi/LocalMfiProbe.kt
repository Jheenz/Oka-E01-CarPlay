package com.coorlay.mfi

import java.io.File
import java.math.BigInteger
import java.security.SecureRandom
import java.security.Signature
import java.security.cert.CertificateFactory
import org.bouncycastle.asn1.ASN1Integer
import org.bouncycastle.asn1.DERSequence

/** ADB/app_process probe: exercises Android's local crypto without starting a CarPlay session. */
object LocalMfiProbe {
    @JvmStatic fun main(arguments: Array<String>) {
        require(arguments.size == 1) { "Expected private identity directory" }
        var signatureCount = 0
        repeat(2) { startup ->
            val client = LocalMfiAuthenticationClient.load(File(arguments.single())) { signatureCount++ }
            val certificate = CertificateFactory.getInstance("X.509")
                .generateCertificates(client.readCertificate().inputStream()).single()
            repeat(3) { trial ->
                val digest = ByteArray(32).also(SecureRandom()::nextBytes)
                val raw = client.signChallenge(digest)
                check(raw.size == 64)
                val der = DERSequence(arrayOf(
                    ASN1Integer(BigInteger(1, raw.copyOfRange(0, 32))),
                    ASN1Integer(BigInteger(1, raw.copyOfRange(32, 64))),
                )).encoded
                val verifier = Signature.getInstance("NONEwithECDSA")
                verifier.initVerify(certificate.publicKey)
                verifier.update(digest)
                check(verifier.verify(der)) { "Signature verification failed" }
                digest[0] = (digest[0].toInt() xor 1).toByte()
                verifier.initVerify(certificate.publicKey)
                verifier.update(digest)
                check(!verifier.verify(der)) { "Changed challenge was incorrectly accepted" }
                println("offline-probe startup=${startup + 1} trial=${trial + 1} signatureBytes=64 verifies=true changedChallengeRejected=true")
            }
        }
        println("offline-probe PASS localSignatures=$signatureCount remoteRequests=0 (provider has no network operations)")
    }
}

/** Generates disposable P-256 data and runs the production local-MFi loader. */
object SyntheticMfiProbe {
    data class Result(
        val pkcs8Bytes: Int,
        val certificateBytes: Int,
        val certificateCount: Int,
        val rawSignatureBytes: Int,
        val changedChallengeRejected: Boolean,
        val providerNames: String,
    )

    private fun createProbeDirectory(): File {
        val base = File(System.getProperty("java.io.tmpdir") ?: ".")
        return File(base, "coorlay-synthetic-mfi-" + java.util.UUID.randomUUID())
    }

    @JvmStatic
    fun run(): Result = run(createProbeDirectory())

    @JvmStatic
    fun run(directory: File): Result {
        directory.deleteRecursively()
        check(directory.mkdirs()) { "Could not create synthetic MFi probe directory" }
        try {
            val generator = java.security.KeyPairGenerator.getInstance("EC")
            generator.initialize(java.security.spec.ECGenParameterSpec("secp256r1"))
            val pair = generator.generateKeyPair()
            val algorithm = org.bouncycastle.asn1.x509.AlgorithmIdentifier(
                org.bouncycastle.asn1.x9.X9ObjectIdentifiers.ecdsa_with_SHA256,
            )
            val name = org.bouncycastle.asn1.x500.X500Name("CN=coorlay synthetic P-256 probe")
            val tbs = org.bouncycastle.asn1.x509.V3TBSCertificateGenerator().apply {
                setSerialNumber(org.bouncycastle.asn1.ASN1Integer(java.math.BigInteger.ONE))
                setSignature(algorithm)
                setIssuer(name)
                setSubject(name)
                setStartDate(org.bouncycastle.asn1.x509.Time(java.util.Date(0)))
                setEndDate(org.bouncycastle.asn1.x509.Time(java.util.Date(4102444800000L)))
                setSubjectPublicKeyInfo(
                    org.bouncycastle.asn1.x509.SubjectPublicKeyInfo.getInstance(pair.public.encoded),
                )
            }.generateTBSCertificate()
            val signer = java.security.Signature.getInstance("SHA256withECDSA")
            signer.initSign(pair.private)
            signer.update(tbs.encoded)
            val certificate = org.bouncycastle.asn1.DERSequence(arrayOf(
                tbs,
                algorithm,
                org.bouncycastle.asn1.DERBitString(signer.sign()),
            )).encoded

            java.io.File(directory, "identity.pk8").writeBytes(pair.private.encoded)
            java.io.File(directory, "certificate.p7b").writeBytes(certificate)
            var signatureCount = 0
            val client = LocalMfiAuthenticationClient.load(directory) { signatureCount++ }
            val certificates = java.security.cert.CertificateFactory.getInstance("X.509")
                .generateCertificates(java.io.File(directory, "certificate.p7b").inputStream())
            check(certificates.size == 1) { "Synthetic certificate test returned ${certificates.size} certificates" }
            val challenge = ByteArray(32).also(java.security.SecureRandom()::nextBytes)
            val raw = client.signChallenge(challenge)
            check(raw.size == 64) { "Synthetic NONEwithECDSA signature was ${raw.size} bytes" }
            val der = org.bouncycastle.asn1.DERSequence(arrayOf(
                org.bouncycastle.asn1.ASN1Integer(java.math.BigInteger(1, raw.copyOfRange(0, 32))),
                org.bouncycastle.asn1.ASN1Integer(java.math.BigInteger(1, raw.copyOfRange(32, 64))),
            )).encoded
            val verifier = java.security.Signature.getInstance("NONEwithECDSA")
            verifier.initVerify(certificates.single().publicKey)
            verifier.update(challenge)
            check(verifier.verify(der)) { "Synthetic NONEwithECDSA signature did not verify" }
            challenge[0] = (challenge[0].toInt() xor 1).toByte()
            verifier.initVerify(certificates.single().publicKey)
            verifier.update(challenge)
            val changedRejected = !verifier.verify(der)
            val providerNames = listOfNotNull(
                java.security.KeyFactory.getInstance("EC").provider?.name,
                java.security.Signature.getInstance("NONEwithECDSA").provider?.name,
                java.security.cert.CertificateFactory.getInstance("X.509").provider?.name,
            ).distinct().joinToString("+")
            return Result(
                pkcs8Bytes = pair.private.encoded.size,
                certificateBytes = certificate.size,
                certificateCount = certificates.size,
                rawSignatureBytes = raw.size,
                changedChallengeRejected = changedRejected,
                providerNames = providerNames,
            )
        } finally {
            directory.deleteRecursively()
        }
    }
}
