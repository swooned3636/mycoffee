package com.mycoffee.app

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews

/** Home-screen button that opens the new shot form. */
class NewShotWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val open = Intent(context, MainActivity::class.java).setAction(MainActivity.ACTION_NEW_SHOT)
        val views = RemoteViews(context.packageName, R.layout.widget_new_shot)
        views.setOnClickPendingIntent(R.id.new_shot, PendingIntent.getActivity(context, 0, open, PendingIntent.FLAG_IMMUTABLE))
        manager.updateAppWidget(ids, views)
    }
}
