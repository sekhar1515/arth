package com.expensetracker.networth;

import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StockPriceServiceTest {

    private static byte[] zipOf(String content) throws Exception {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(bytes)) {
            zip.putNextEntry(new ZipEntry("bhav.csv"));
            zip.write(content.getBytes(StandardCharsets.UTF_8));
            zip.closeEntry();
        }
        return bytes.toByteArray();
    }

    @Test
    void unzipReadsTheEntry() throws Exception {
        assertEquals("a,b\n1,2\n", StockPriceService.unzip(zipOf("a,b\n1,2\n"), 1024));
    }

    @Test
    void unzipRefusesEntriesThatDecompressPastTheCap() throws Exception {
        // highly compressible content: tiny zip, big entry (the zip-bomb shape)
        byte[] zip = zipOf("x".repeat(100_000));
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> StockPriceService.unzip(zip, 1024));
        assertTrue(e.getMessage().contains("larger than"), e.getMessage());
    }
}
