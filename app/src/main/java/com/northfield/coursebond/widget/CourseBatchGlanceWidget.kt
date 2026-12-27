package com.northfield.coursebond.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.northfield.coursebond.MainActivity
import com.northfield.coursebond.R
import com.northfield.coursebond.data.local.AppPreferencesStore

class CourseBatchGlanceWidget : GlanceAppWidget() {
    override suspend fun provideGlance(
        context: Context,
        id: GlanceId,
    ) {
        val prefs = AppPreferencesStore(context).getSnapshot()
        val labelApp = context.getString(R.string.app_name)
        val labelRatio = context.getString(R.string.widget_batch_ratio_label)
        provideContent {
            GlanceTheme {
                CourseBatchWidgetContent(
                    appTitle = labelApp,
                    wallTitle = prefs.activeWidgetTitle,
                    summaryText = prefs.activeWidgetSummary,
                    ratioLabel = labelRatio,
                    ratioValue = prefs.activeWidgetRatio,
                )
            }
        }
    }
}

@Composable
private fun CourseBatchWidgetContent(
    appTitle: String,
    wallTitle: String,
    summaryText: String,
    ratioLabel: String,
    ratioValue: String,
) {
    Column(
        modifier =
            GlanceModifier
                .fillMaxSize()
                .background(GlanceTheme.colors.surface)
                .clickable(actionStartActivity<MainActivity>())
                .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = appTitle,
                style =
                    TextStyle(
                        color = GlanceTheme.colors.primary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                    ),
            )
            Spacer(modifier = GlanceModifier.defaultWeight())
            Text(
                text = wallTitle,
                style =
                    TextStyle(
                        color = GlanceTheme.colors.onSurfaceVariant,
                        fontSize = 11.sp,
                    ),
                maxLines = 1,
            )
        }
        Spacer(modifier = GlanceModifier.height(6.dp))
        Text(
            text = summaryText,
            style =
                TextStyle(
                    color = GlanceTheme.colors.onSurface,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                ),
            maxLines = 2,
        )
        Spacer(modifier = GlanceModifier.height(6.dp))
        Text(
            text = "$ratioLabel: $ratioValue",
            style =
                TextStyle(
                    color = GlanceTheme.colors.secondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                ),
            maxLines = 1,
        )
    }
}

class CourseBatchWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = CourseBatchGlanceWidget()
}
