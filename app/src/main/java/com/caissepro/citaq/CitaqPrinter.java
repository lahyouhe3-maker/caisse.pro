package com.caissepro.citaq;

import java.io.File;
import java.io.FileOutputStream;
import java.nio.charset.Charset;

/**
 * Pilote ESC/POS direct pour imprimante thermique serie integree Citaq H10 (/dev/ttyS1 @ 115200 baud).
 */
public class CitaqPrinter {

    private static final String SERIAL_DEVICE = "/dev/ttyS1";

    private static void configureSerialPort() {
        try {
            Process p = Runtime.getRuntime().exec(new String[]{
                "sh", "-c", "stty -F " + SERIAL_DEVICE + " 115200 cs8 -cstopb -parenb raw -echo"
            });
            p.waitFor();
        } catch (Exception ignored) {
        }
    }

    public static synchronized boolean writeBytes(byte[] data) {
        configureSerialPort();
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
            byte[] init = new byte[]{0x1B, 0x40};           // ESC @ (Reset)
            byte[] disableChinese = new byte[]{0x1C, 0x2E}; // FS . (Standard ASCII/Latin)
            byte[] codepage = new byte[]{0x1B, 0x74, 0x02}; // ESC t 2 (PC850 Latin)

            // Normaliser les accents courants si besoin ou encoder en CP850
            Charset cp850;
            try {
                cp850 = Charset.forName("IBM850");
            } catch (Exception e) {
                cp850 = Charset.forName("ISO-8859-1");
            }
            byte[] body = (text + "\n\n\n\n").getBytes(cp850);
            byte[] cut = cutPaper ? new byte[]{0x1D, 0x56, 0x42, 0x00} : new byte[0]; // GS V 66 0

            byte[] packet = new byte[init.length + disableChinese.length + codepage.length + body.length + cut.length];
            int pos = 0;
            System.arraycopy(init, 0, packet, pos, init.length); pos += init.length;
            System.arraycopy(disableChinese, 0, packet, pos, disableChinese.length); pos += disableChinese.length;
            System.arraycopy(codepage, 0, packet, pos, codepage.length); pos += codepage.length;
            System.arraycopy(body, 0, packet, pos, body.length); pos += body.length;
            if (cut.length > 0) {
                System.arraycopy(cut, 0, packet, pos, cut.length);
            }
            return writeBytes(packet);
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    public static boolean openCashDrawer() {
        // ESC p 0 25 250
        return writeBytes(new byte[]{0x1B, 0x70, 0x00, 0x19, (byte) 0xFA});
    }
}
