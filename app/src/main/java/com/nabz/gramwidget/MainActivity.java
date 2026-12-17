package com.nabz.gramwidget;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends Activity {
    private static final int BG = Color.rgb(11, 17, 27);
    private static final int CARD = Color.rgb(20, 28, 42);
    private static final int FIELD = Color.rgb(24, 35, 52);
    private static final int WHITE = Color.rgb(243, 246, 252);
    private static final int MUTED = Color.rgb(151, 166, 188);
    private static final int TEAL = Color.rgb(45, 212, 191);

    private EditText gramInput;
    private EditText tomanInput;
    private TextView priceInfo;
    private TextView statusInfo;
    private long price = 0L;
    private boolean changing = false;
    private boolean gramToToman = true;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(BG);
        getWindow().getDecorView().setSystemUiVisibility(0);
        price = GramPrice.getCachedPrice(this);
        buildUi();
        recalculateFromGram();
        fetchPrice();
    }

    private void buildUi() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(20), dp(28), dp(20), dp(20));
        root.setBackgroundColor(BG);

        TextView title = text("GRAM CONVERTER", 22, WHITE, true);
        title.setLetterSpacing(0.06f);
        root.addView(title, matchWrap());
        TextView subtitle = text("TON  •  IRANIAN TOMAN", 12, MUTED, false);
        subtitle.setPadding(0, dp(5), 0, dp(22));
        root.addView(subtitle, matchWrap());

        gramInput = addCurrencyCard(root, "💎", "GRAM", "1", true);

        TextView swap = text("↕", 27, Color.rgb(4, 48, 47), true);
        swap.setGravity(Gravity.CENTER);
        GradientDrawable swapBg = rounded(TEAL, 100);
        swap.setBackground(swapBg);
        LinearLayout.LayoutParams swapParams = new LinearLayout.LayoutParams(dp(58), dp(58));
        swapParams.gravity = Gravity.CENTER_HORIZONTAL;
        swapParams.topMargin = dp(-8);
        swapParams.bottomMargin = dp(-8);
        root.addView(swap, swapParams);
        swap.setOnClickListener(v -> {
            gramToToman = !gramToToman;
            if (gramToToman) recalculateFromGram(); else recalculateFromToman();
            swap.setRotation(gramToToman ? 0f : 180f);
        });

        tomanInput = addCurrencyCard(root, "🇮🇷", "IRT  ·  TOMAN", "0", false);

        Button refresh = new Button(this);
        refresh.setText("↻   بروزرسانی قیمت");
        refresh.setTextColor(Color.rgb(4, 48, 47));
        refresh.setTextSize(15);
        refresh.setAllCaps(false);
        refresh.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        refresh.setBackground(rounded(TEAL, 16));
        LinearLayout.LayoutParams buttonParams = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(52));
        buttonParams.topMargin = dp(22);
        root.addView(refresh, buttonParams);
        refresh.setOnClickListener(v -> fetchPrice());

        priceInfo = text(price > 0 ? "1 GRAM = " + format(price) + " IRT" : "در حال دریافت نرخ از ارزدیجیتال…", 13, WHITE, true);
        priceInfo.setPadding(0, dp(18), 0, dp(4));
        root.addView(priceInfo, matchWrap());
        statusInfo = text("SOURCE  ·  ARZDIGITAL", 11, MUTED, false);
        root.addView(statusInfo, matchWrap());

        View spacer = new View(this);
        root.addView(spacer, new LinearLayout.LayoutParams(1, 0, 1));
        TextView note = text("نرخ نمایشی برای محاسبه است؛ قیمت معامله ممکن است متفاوت باشد.", 11, MUTED, false);
        root.addView(note, matchWrap());

        gramInput.addTextChangedListener(watcher(true));
        tomanInput.addTextChangedListener(watcher(false));
        setContentView(root);
        updateStatus();
    }

    private EditText addCurrencyCard(LinearLayout root, String icon, String label, String value, boolean isGram) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(dp(14), dp(12), dp(14), dp(12));
        card.setBackground(rounded(CARD, 20));
        LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(108));
        cardParams.bottomMargin = dp(5);
        root.addView(card, cardParams);

        TextView iconView = text(icon, 25, WHITE, true);
        card.addView(iconView, new LinearLayout.LayoutParams(dp(42), ViewGroup.LayoutParams.WRAP_CONTENT));
        LinearLayout labels = new LinearLayout(this);
        labels.setOrientation(LinearLayout.VERTICAL);
        TextView name = text(label, 14, WHITE, true);
        labels.addView(name, matchWrap());
        TextView helper = text(isGram ? "GRAM" : "IRAN TOMAN", 10, MUTED, false);
        labels.addView(helper, matchWrap());
        card.addView(labels, new LinearLayout.LayoutParams(dp(112), ViewGroup.LayoutParams.WRAP_CONTENT));

        EditText input = new EditText(this);
        input.setSingleLine(true);
        input.setText(value);
        input.setTextColor(WHITE);
        input.setHintTextColor(MUTED);
        input.setTextSize(20);
        input.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
        input.setPadding(dp(5), 0, 0, 0);
        input.setBackgroundColor(Color.TRANSPARENT);
        input.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        input.setSelectAllOnFocus(true);
        card.addView(input, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1));
        return input;
    }

    private TextWatcher watcher(boolean fromGram) {
        return new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (changing) return;
                if (fromGram) { gramToToman = true; recalculateFromGram(); }
                else { gramToToman = false; recalculateFromToman(); }
            }
            @Override public void afterTextChanged(Editable s) { }
        };
    }

    private void recalculateFromGram() {
        if (changing || gramInput == null || tomanInput == null) return;
        changing = true;
        try {
            double grams = parse(gramInput.getText().toString());
            String result = price > 0 ? formatDecimal(grams * price) : "—";
            tomanInput.setText(result);
        } finally { changing = false; }
    }

    private void recalculateFromToman() {
        if (changing || gramInput == null || tomanInput == null) return;
        changing = true;
        try {
            double toman = parse(tomanInput.getText().toString());
            String result = price > 0 ? formatDecimal(toman / price) : "—";
            gramInput.setText(result);
        } finally { changing = false; }
    }

    private void fetchPrice() {
        if (statusInfo != null) statusInfo.setText("در حال دریافت نرخ…");
        executor.execute(() -> {
            try {
                long newPrice = GramPrice.fetchAndSave(getApplicationContext());
                runOnUiThread(() -> {
                    price = newPrice;
                    if (priceInfo != null) priceInfo.setText("1 GRAM = " + format(price) + " IRT");
                    if (gramToToman) recalculateFromGram(); else recalculateFromToman();
                    updateStatus();
                    GramWidgetProvider.refreshPrice(getApplicationContext());
                });
            } catch (Exception error) {
                runOnUiThread(() -> {
                    if (statusInfo != null) statusInfo.setText(price > 0 ? "اتصال ناموفق؛ آخرین نرخ ذخیره‌شده نمایش داده می‌شود." : "دریافت نرخ ناموفق بود. اتصال اینترنت را بررسی کن.");
                });
            }
        });
    }

    private void updateStatus() {
        if (statusInfo == null) return;
        String updated = GramPrice.getUpdatedAt(this);
        if (updated.isEmpty()) statusInfo.setText("SOURCE  ·  ARZDIGITAL");
        else {
            try {
                long millis = Long.parseLong(updated);
                String time = new SimpleDateFormat("HH:mm", Locale.US).format(new Date(millis));
                statusInfo.setText("ARZDIGITAL  ·  UPDATED " + time);
            } catch (Exception ignored) { statusInfo.setText("SOURCE  ·  ARZDIGITAL"); }
        }
    }

    private TextView text(String value, int size, int color, boolean bold) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);
        if (bold) view.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return view;
    }

    private LinearLayout.LayoutParams matchWrap() {
        return new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    }

    private GradientDrawable rounded(int color, int radius) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(dp(radius));
        drawable.setStroke(dp(1), Color.rgb(48, 62, 82));
        return drawable;
    }

    private int dp(int value) { return Math.round(value * getResources().getDisplayMetrics().density); }

    private String format(long number) { return NumberFormat.getNumberInstance(Locale.US).format(number); }

    private String formatDecimal(double value) {
        if (Double.isNaN(value) || Double.isInfinite(value)) return "0";
        if (Math.abs(value - Math.rint(value)) < 0.000001) return NumberFormat.getNumberInstance(Locale.US).format((long) value);
        return String.format(Locale.US, "%,.4f", value).replaceAll("0+$", "").replaceAll("\\.$", "");
    }

    private double parse(String text) {
        try { return Double.parseDouble(text.replace(",", "").trim()); }
        catch (Exception ignored) { return 0d; }
    }

    @Override protected void onDestroy() {
        super.onDestroy();
        executor.shutdown();
    }
}
