package com.nabz.gramwidget;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.widget.RemoteViews;

import java.text.NumberFormat;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class GramWidgetProvider extends AppWidgetProvider {
    static final String ACTION_REFRESH = "com.nabz.gramwidget.ACTION_REFRESH";
    private static final ExecutorService EXECUTOR = Executors.newSingleThreadExecutor();

    @Override
    public void onUpdate(Context context, AppWidgetManager manager, int[] ids) {
        for (int id : ids) updateOne(context, manager, id);
        refreshPrice(context);
    }

    @Override
    public void onReceive(Context context, Intent intent) {
        super.onReceive(context, intent);
        if (ACTION_REFRESH.equals(intent.getAction())) refreshPrice(context);
    }

    static void refreshPrice(Context context) {
        EXECUTOR.execute(() -> {
            try {
                GramPrice.fetchAndSave(context.getApplicationContext());
            } catch (Exception ignored) { }
            AppWidgetManager manager = AppWidgetManager.getInstance(context);
            int[] ids = manager.getAppWidgetIds(new ComponentName(context, GramWidgetProvider.class));
            for (int id : ids) updateOne(context, manager, id);
        });
    }

    private static void updateOne(Context context, AppWidgetManager manager, int widgetId) {
        RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.gram_widget);
        long price = GramPrice.getCachedPrice(context);
        if (price > 0) {
            views.setTextViewText(R.id.widget_price, NumberFormat.getNumberInstance(Locale.US).format(price));
            views.setTextViewText(R.id.widget_subtitle, "1 GRAM  ≈  " + NumberFormat.getNumberInstance(Locale.US).format(price) + " IRT");
        } else {
            views.setTextViewText(R.id.widget_price, "برای دریافت لمس کن");
            views.setTextViewText(R.id.widget_subtitle, "قیمت GRAM / IRT");
        }

        Intent openIntent = new Intent(context, MainActivity.class);
        PendingIntent openPending = PendingIntent.getActivity(context, 1000 + widgetId, openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        views.setOnClickPendingIntent(R.id.open_calculator, openPending);

        Intent refreshIntent = new Intent(context, GramWidgetProvider.class);
        refreshIntent.setAction(ACTION_REFRESH);
        PendingIntent refreshPending = PendingIntent.getBroadcast(context, 2000 + widgetId, refreshIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        views.setOnClickPendingIntent(R.id.widget_refresh, refreshPending);
        manager.updateAppWidget(widgetId, views);
    }
}
