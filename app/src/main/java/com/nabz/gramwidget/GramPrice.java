package com.nabz.gramwidget;

import android.content.Context;
import android.content.SharedPreferences;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

final class GramPrice {
    private static final String PREFS = "gram_widget_prefs";
    private static final String KEY_PRICE = "gram_price";
    private static final String KEY_UPDATED = "updated_at";
    private static final String SOURCE = "https://arzdigital.com/convert/gram/ir-toman/";

    private GramPrice() {}

    static long getCachedPrice(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getLong(KEY_PRICE, 0L);
    }

    static String getUpdatedAt(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_UPDATED, "");
    }

    static long fetchAndSave(Context context) throws Exception {
        HttpURLConnection connection = null;
        try {
            connection = (HttpURLConnection) new URL(SOURCE).openConnection();
            connection.setRequestMethod("GET");
            connection.setConnectTimeout(12000);
            connection.setReadTimeout(15000);
            connection.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 16) AppleWebKit/537.36 Chrome/131 Mobile Safari/537.36");
            connection.setRequestProperty("Accept-Language", "fa-IR,fa;q=0.9,en;q=0.8");
            connection.setRequestProperty("Accept", "text/html,application/xhtml+xml");
            int code = connection.getResponseCode();
            if (code < 200 || code >= 300) throw new Exception("HTTP " + code);
            String html;
            try (InputStream input = connection.getInputStream(); ByteArrayOutputStream output = new ByteArrayOutputStream()) {
                byte[] buffer = new byte[8192];
                int count;
                while ((count = input.read(buffer)) != -1) output.write(buffer, 0, count);
                html = output.toString(StandardCharsets.UTF_8.name());
            }
            long price = extractPrice(html);
            if (price <= 0) throw new Exception("Price not found in source page");
            SharedPreferences.Editor editor = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit();
            editor.putLong(KEY_PRICE, price);
            editor.putString(KEY_UPDATED, String.valueOf(System.currentTimeMillis()));
            editor.apply();
            return price;
        } finally {
            if (connection != null) connection.disconnect();
        }
    }

    private static long extractPrice(String html) throws Exception {
        String marker = "قیمت امروز GRAM به تومان:";
        int start = html.indexOf(marker);
        if (start < 0) throw new Exception("Source marker not found");
        String section = html.substring(start, Math.min(html.length(), start + 3500));
        Pattern numberPattern = Pattern.compile("[0-9۰-۹٠-٩][0-9۰-۹٠-٩,٬.\\s]{0,40}");
        Matcher matcher = numberPattern.matcher(section);
        while (matcher.find()) {
            String token = toEnglishDigits(matcher.group()).replaceAll("[^0-9]", "");
            if (token.length() >= 4) {
                try {
                    long candidate = Long.parseLong(token);
                    if (candidate >= 1000L && candidate <= 100000000000L) return candidate;
                } catch (NumberFormatException ignored) { }
            }
        }
        throw new Exception("Could not parse GRAM/IRT price");
    }

    private static String toEnglishDigits(String value) {
        StringBuilder result = new StringBuilder(value.length());
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            if (c >= '۰' && c <= '۹') c = (char) ('0' + (c - '۰'));
            else if (c >= '٠' && c <= '٩') c = (char) ('0' + (c - '٠'));
            result.append(c);
        }
        return result.toString();
    }
}
