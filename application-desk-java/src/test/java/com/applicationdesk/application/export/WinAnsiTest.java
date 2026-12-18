package com.applicationdesk.application.export;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.nio.charset.Charset;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Text for the standard PDF fonts: Nordic letters stay, accents outside Latin-1 drop, stroke letters map (no "?"). */
class WinAnsiTest {

    private static String pdfText(String s) {
        return new String(WinAnsi.encode(s), Charset.forName("windows-1252"));
    }

    @Test
    @DisplayName("Polish, Czech and Nordic names print without question marks")
    void names() {
        assertEquals("Slawinska", pdfText("Sławińska"));
        assertEquals("Lodz Gdansk", pdfText("Łódź Gdańsk").replace("ó", "o"));
        assertEquals("Dvorak", pdfText("Dvořák").replace("á", "a"));
        assertEquals("Åsa Østergård", pdfText("Åsa Østergård"));
        assertEquals("Dorde", pdfText("Đorđe"));
    }
}
