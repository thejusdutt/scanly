package com.scanly.pdf

import com.google.common.truth.Truth.assertThat
import com.tom_roush.pdfbox.cos.COSName
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.encryption.InvalidPasswordException
import org.junit.Assert.assertThrows
import org.junit.Test
import java.io.ByteArrayOutputStream

class PdfEncryptionTest {

    private val pdf: ByteArray = PDDocument().use { doc ->
        doc.addPage(PDPage())
        doc.protect(aesPolicy("secret"))
        ByteArrayOutputStream().also { doc.save(it) }.toByteArray()
    }

    @Test
    fun `password export is AES, not RC4`() {
        PDDocument.load(pdf, "secret").use { doc ->
            assertThat(doc.encryption.length).isEqualTo(128)
            assertThat(doc.encryption.stdCryptFilterDictionary?.cryptFilterMethod)
                .isEqualTo(COSName.AESV2)
        }
    }

    @Test
    fun `password export does not open without the password`() {
        assertThrows(InvalidPasswordException::class.java) { PDDocument.load(pdf) }
    }
}
