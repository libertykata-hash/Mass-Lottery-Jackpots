package com.example.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.data.BillboardRenderModel
import com.example.data.BillboardStatus
import com.example.data.FormattedJackpot
import com.example.data.JackpotDisplayFormatter
import com.example.data.JackpotRepository
import com.example.ui.billboard.BillboardRenderer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * 4x2 home screen widget rendering the exact same glossy blue dual LED billboard
 * (with bundled logo PNG images) as the main app. Refreshes automatically every 5 minutes
 * using an inexact, battery-friendly ELAPSED_REALTIME alarm, and preserves spoofed
 * Demo Mode values until the user clicks "Revert Back" in the app.
 */
class LotteryWidgetProvider : AppWidgetProvider() {

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        scheduleFiveMinuteRefresh(context)
    }

    override fun onDisabled(context: Context) {
        super.onDisabled(context)
        cancelRefresh(context)
    }

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        val repository = JackpotRepository(context)
        val demo = repository.readDemo()
        if (demo != null) {
            val demoModel = BillboardRenderModel(
                powerball = JackpotDisplayFormatter.format(demo.powerball),
                megaMillions = JackpotDisplayFormatter.format(demo.megaMillions),
                status = BillboardStatus.Demo,
                lastUpdatedMillis = demo.lastUpdatedMillis,
            )
            updateWidgetsWithModel(context, appWidgetManager, appWidgetIds, demoModel)
            scheduleFiveMinuteRefresh(context)
            return
        }

        val cached = repository.readCachedLive()
        val initialModel = if (cached != null) {
            BillboardRenderModel(
                powerball = JackpotDisplayFormatter.format(cached.powerball),
                megaMillions = JackpotDisplayFormatter.format(cached.megaMillions),
                status = BillboardStatus.Refreshing,
                lastUpdatedMillis = cached.lastUpdatedMillis,
            )
        } else {
            BillboardRenderModel(
                powerball = FormattedJackpot.Loading,
                megaMillions = FormattedJackpot.Loading,
                status = BillboardStatus.Loading,
            )
        }
        updateWidgetsWithModel(context, appWidgetManager, appWidgetIds, initialModel)

        scheduleFiveMinuteRefresh(context)
        fetchAndUpdateAsync(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_REFRESH_WIDGET) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, LotteryWidgetProvider::class.java))
            if (ids.isEmpty()) {
                cancelRefresh(context)
                return
            }
            val repository = JackpotRepository(context)
            val demo = repository.readDemo()
            if (demo != null) {
                val demoModel = BillboardRenderModel(
                    powerball = JackpotDisplayFormatter.format(demo.powerball),
                    megaMillions = JackpotDisplayFormatter.format(demo.megaMillions),
                    status = BillboardStatus.Demo,
                    lastUpdatedMillis = demo.lastUpdatedMillis,
                )
                updateWidgetsWithModel(context, manager, ids, demoModel)
                return
            }
            fetchAndUpdateAsync(context)
        }
    }

    private fun fetchAndUpdateAsync(context: Context) {
        val pendingResult = goAsync()
        val appContext = context.applicationContext
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

        scope.launch {
            try {
                val repository = JackpotRepository(appContext)
                if (repository.isDemoActive()) {
                    val demo = repository.readDemo()
                    if (demo != null) {
                        pushModelToWidgets(
                            appContext,
                            BillboardRenderModel(
                                powerball = JackpotDisplayFormatter.format(demo.powerball),
                                megaMillions = JackpotDisplayFormatter.format(demo.megaMillions),
                                status = BillboardStatus.Demo,
                                lastUpdatedMillis = demo.lastUpdatedMillis,
                            ),
                        )
                    }
                    return@launch
                }

                val result = repository.fetchLatest()
                val model = result.fold(
                    onSuccess = { snapshot ->
                        BillboardRenderModel(
                            powerball = JackpotDisplayFormatter.format(snapshot.powerball),
                            megaMillions = JackpotDisplayFormatter.format(snapshot.megaMillions),
                            status = BillboardStatus.Live,
                            lastUpdatedMillis = snapshot.lastUpdatedMillis,
                        )
                    },
                    onFailure = {
                        val cached = repository.readCachedLive()
                        if (cached != null) {
                            BillboardRenderModel(
                                powerball = JackpotDisplayFormatter.format(cached.powerball),
                                megaMillions = JackpotDisplayFormatter.format(cached.megaMillions),
                                status = BillboardStatus.Stale,
                                lastUpdatedMillis = cached.lastUpdatedMillis,
                            )
                        } else {
                            BillboardRenderModel(
                                powerball = FormattedJackpot.Offline,
                                megaMillions = FormattedJackpot.Offline,
                                status = BillboardStatus.Offline,
                            )
                        }
                    },
                )
                pushModelToWidgets(appContext, model)
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_REFRESH_WIDGET = "com.example.action.REFRESH_LOTTERY_WIDGET"
        private const val REFRESH_INTERVAL_MS = 5L * 60L * 1000L // 5 minutes
        private const val ALARM_REQUEST_CODE = 5005
        private const val OPEN_APP_REQUEST_CODE = 5006

        fun pushModelToWidgets(context: Context, model: BillboardRenderModel) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, LotteryWidgetProvider::class.java))
            if (ids.isEmpty()) return
            updateWidgetsWithModel(context, manager, ids, model)
        }

        private fun updateWidgetsWithModel(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetIds: IntArray,
            model: BillboardRenderModel,
        ) {
            val bitmap = BillboardRenderer.renderWidgetBitmap(
                context = context,
                model = model,
                targetWidthPx = 1024,
            )

            val launchIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pendingLaunch = PendingIntent.getActivity(
                context,
                OPEN_APP_REQUEST_CODE,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )

            val views = RemoteViews(context.packageName, R.layout.widget_lottery_billboard).apply {
                setImageViewBitmap(R.id.widget_billboard_image, bitmap)
                setContentDescription(
                    R.id.widget_billboard_image,
                    context.getString(R.string.billboard_content_description),
                )
                setOnClickPendingIntent(R.id.widget_billboard_root, pendingLaunch)
            }

            appWidgetIds.forEach { widgetId ->
                appWidgetManager.updateAppWidget(widgetId, views)
            }
        }

        fun scheduleFiveMinuteRefresh(context: Context) {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
            val pendingIntent = buildAlarmPendingIntent(context)
            val triggerAt = SystemClock.elapsedRealtime() + REFRESH_INTERVAL_MS
            alarmManager.setInexactRepeating(
                AlarmManager.ELAPSED_REALTIME,
                triggerAt,
                REFRESH_INTERVAL_MS,
                pendingIntent,
            )
        }

        fun cancelRefresh(context: Context) {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
            alarmManager.cancel(buildAlarmPendingIntent(context))
        }

        private fun buildAlarmPendingIntent(context: Context): PendingIntent {
            val intent = Intent(context, LotteryWidgetProvider::class.java).apply {
                action = ACTION_REFRESH_WIDGET
            }
            return PendingIntent.getBroadcast(
                context,
                ALARM_REQUEST_CODE,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        }
    }
}
