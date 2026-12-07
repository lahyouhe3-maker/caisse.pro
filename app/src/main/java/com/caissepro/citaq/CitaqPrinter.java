package com.caissepro.citaq;

import java.io.File;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;

public class CitaqPrinter {

    private static final String SERIAL_DEVICE = "/dev/ttyS1";

    public static synchronized boolean writeBytes(byte[] data) {
        File device = new File(SERIAL_DEVICE);
        if (!device.exists()) {
            return false;
        }
        try (FileOutputStream fos = new FileOutputStream(device)) {
            fos.write(data);
            fos.flush();
            return true;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    public static boolean printText(String text, boolean cutPaper) {
        if (text == null || text.trim().isEmpty()) {
            return false;
        }
        try {
            // 1. Initialiser l'imprimante
            writeBytes(new byte[]{0x1B, 0x40});
            Thread.sleep(80);

            // 2. Nettoyer les accents pour compatibilite 100% ASCII ESC/POS
            String clean = Normalizer.normalize(text, Normalizer.Form.NFD)
                    .replaceAll("\\p{InCombiningDiacriticalMarks}+", "")
                    .replaceAll("[^\\x0A\\x0D\\x20-\\x7E]", " ");

            String[] lines = clean.split("\\r?\\n");
            for (int i = 0; i < lines.length; i++) {
                String line = lines[i];
                String upper = line.toUpperCase();

                if (i == 0 || upper.contains("TOTAL")) {
                    // Titre et TOTAL : tres grand (2x2) + Gras
                    writeBytes(new byte[]{0x1D, 0x21, 0x11, 0x1B, 0x45, 0x01});
                } else {
                    // Articles et reste du ticket : double hauteur (1x2) bien lisible
                    writeBytes(new byte[]{0x1D, 0x21, 0x01, 0x1B, 0x45, 0x00});
                }

                writeBytes((line + "\n").getBytes(StandardCharsets.US_ASCII));
            }

            // Remettre la taille normale et avancer le papier
            writeBytes(new byte[]{0x1D, 0x21, 0x00, 0x1B, 0x45, 0x00});
            writeBytes("\n\n\n\n".getBytes(StandardCharsets.US_ASCII));

            if (cutPaper) {
                Thread.sleep(50);
                writeBytes(new byte[]{0x1D, 0x56, 0x42, 0x00});
            }
            return true;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    public static boolean openCashDrawer() {
        return writeBytes(new byte[]{0x1B, 0x70, 0x00, 0x19, (byte) 0xFA});
    }
}
