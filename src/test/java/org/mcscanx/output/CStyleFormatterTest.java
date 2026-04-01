package org.mcscanx.output;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CStyleFormatterTest {

    @Test
    void testDefaultGeneralFormattingMatchesCStyleHeaderOutput() {
        assertEquals("1e-05", CStyleFormatter.formatGeneral(1e-5));
        assertEquals("0", CStyleFormatter.formatGeneral(0.0));
    }

    @Test
    void testTwoDigitPrecisionMatchesAlignmentFormatting() {
        assertEquals("1.5e-136", CStyleFormatter.formatGeneral(1.5e-136, 2));
        assertEquals("2e-22", CStyleFormatter.formatGeneral(2e-22, 2));
    }

    @Test
    void testPaddedSingleDigitPrecisionMatchesAnchorFormatting() {
        assertEquals("      0", CStyleFormatter.formatPaddedGeneral(0.0, 7, 1));
        assertEquals("  5e-41", CStyleFormatter.formatPaddedGeneral(5e-41, 7, 1));
        assertEquals(" 2e-113", CStyleFormatter.formatPaddedGeneral(2e-113, 7, 1));
    }

    @Test
    void testSingleDigitPrecisionMatchesReferencePrintfOnHalfwayInputs() {
        assertEquals("  3e-34", CStyleFormatter.formatPaddedGeneral(Double.parseDouble("3.50e-34"), 7, 1));
        assertEquals("  1e-89", CStyleFormatter.formatPaddedGeneral(Double.parseDouble("1.50e-89"), 7, 1));
        assertEquals("  4e-82", CStyleFormatter.formatPaddedGeneral(Double.parseDouble("4.50e-82"), 7, 1));
    }
}
