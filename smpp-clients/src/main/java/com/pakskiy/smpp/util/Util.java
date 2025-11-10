package com.pakskiy.smpp.util;

public class Util {

    public static String normalizeHexNumber(String str) {
        StringBuilder sb = new StringBuilder(str);
        while (sb.length() > 1 && sb.charAt(0) == '0') { // Keep one '0' if the string is all zeros
            sb.deleteCharAt(0);
        }
        return sb.toString().toLowerCase();
    }
}
