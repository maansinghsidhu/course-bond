package com.northfield.coursebond.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExportFormatterTest {
    @Test
    fun csvSanitizerEscapesLeadingFormulaCharacters() {
        assertEquals("'=SUM(A1:A5)", ExportFormatter.sanitizeCsvCell("=SUM(A1:A5)"))
        assertEquals("'+cmd", ExportFormatter.sanitizeCsvCell("+cmd"))
        assertEquals("'-100", ExportFormatter.sanitizeCsvCell("-100"))
        assertEquals("'@user", ExportFormatter.sanitizeCsvCell("@user"))
        assertEquals("\"\"\"hello, world\"\"\"", ExportFormatter.sanitizeCsvCell("\"hello, world\""))
    }

    @Test
    fun csvYardOrderIncludesAllSectionsAndEscapesProjectName() {
        val spec = WallSpecification(projectName = "=EvilProject", wallName = "North Wall")
        val est = MasonryCalculator.calculate(spec)
        val csv = ExportFormatter.toYardOrderCsv(spec, est)
        assertTrue(csv.contains("'=EvilProject - North Wall"))
        assertTrue(csv.contains("Masonry"))
        assertTrue(csv.contains("Mortar"))
    }

    @Test
    fun jsonRoundTripAndOversizeGuard() {
        val spec = WallSpecification(projectName = "Yard Test", wallLengthFt = 30.0, wallHeightFt = 12.0)
        val encoded = ExportFormatter.encodeWallSpecJson(spec)
        val decoded = ExportFormatter.decodeWallSpecJson(encoded.toByteArray())
        assertTrue(decoded.isSuccess)
        assertEquals("Yard Test", decoded.getOrThrow().projectName)
        assertEquals(30.0, decoded.getOrThrow().wallLengthFt, 0.01)

        val oversized = ByteArray(ExportFormatter.MAX_IMPORT_BYTES + 1) { ' '.code.toByte() }
        val rejected = ExportFormatter.decodeWallSpecJson(oversized)
        assertTrue(rejected.isFailure)
    }
}
