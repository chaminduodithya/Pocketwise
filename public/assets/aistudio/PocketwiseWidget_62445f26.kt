package com.chamindu.pocketwise.widget

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.LinearProgressIndicator
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.chamindu.pocketwise.MainActivity
import com.chamindu.pocketwise.R

/**
 * Pocketwise home screen widget (Jetpack Glance).
 *
 * Sizes:
 *  - 2x2: left-to-spend + quick add
 *  - 4x2: left-to-spend, progress bar, balance, quick add
 *
 * Colours follow DESIGN.md tokens and switch with the system theme.
 * Tapping the widget opens the app; tapping + opens the add-expense sheet
 * (MainActivity reads the "open_add_expense" extra).
 *
 * Setup:
 * 1. Dependencies:
 *      implementation("androidx.glance:glance-appwidget:1.1.1")
 *      implementation("androidx.glance:glance-material3:1.1.1")
 * 2. res/xml/pocketwise_widget_info.xml:
 *      <appwidget-provider xmlns:android="http://schemas.android.com/apk/res/android"
 *          android:minWidth="110dp" android:minHeight="110dp"
 *          android:targetCellWidth="2" android:targetCellHeight="2"
 *          android:maxResizeWidth="320dp" android:maxResizeHeight="180dp"
 *          android:resizeMode="horizontal|vertical"
 *          android:widgetCategory="home_screen"
 *          android:description="@string/widget_description" />
 * 3. AndroidManifest.xml:
 *      <receiver android:name=".widget.PocketwiseWidgetReceiver"
 *          android:exported="true" android:label="Pocketwise">
 *          <intent-filter>
 *              <action android:name="android.appwidget.action.APPWIDGET_UPDATE" />
 *          </intent-filter>
 *          <meta-data android:name="android.appwidget.provider"
 *              android:resource="@xml/pocketwise_widget_info" />
 *      </receiver>
 * 4. After adding/editing a transaction, refresh:
 *      PocketwiseWidget().updateAll(context)
 */

// Design tokens (day, night) — see DESIGN.md
private object WidgetColors {
    val surface = ColorProvider(day = Color(0xFFFFFFFF), night = Color(0xFF1C1D1F))
    val ink = ColorProvider(day = Color(0xFF17181A), night = Color(0xFFF4F4F5))
    val muted = ColorProvider(day = Color(0xFF5F6368), night = Color(0xFFA1A5AB))
    val primary = ColorProvider(day = Color(0xFF0057D9), night = Color(0xFF4C9AFF))
    val track = ColorProvider(day = Color(0xFFEEEEEC), night = Color(0xFF2A2B2D))
    val negative = ColorProvider(day = Color(0xFFC0392B), night = Color(0xFFFF8A7A))
}

/** What the widget shows. Fill this from your repository / DataStore. */
data class WidgetData(
    val leftToSpend: String,   // "LKR 11,257"
    val perDay: String,        // "about LKR 1,023 a day"
    val balance: String,       // "Balance LKR 322,141"
    val budgetFraction: Float, // spent / monthly spending budget
)

private fun loadWidgetData(context: Context): WidgetData {
    // TODO: read real values from your database/DataStore here.
    // Keep it fast and synchronous-friendly: cache the latest summary
    // whenever a transaction changes, and read the cache in the widget.
    return WidgetData(
        leftToSpend = "LKR 11,257",
        perDay = "about LKR 1,023 a day",
        balance = "Balance LKR 322,141",
        budgetFraction = 0.65f,
    )
}

class PocketwiseWidget : GlanceAppWidget() {

    override val sizeMode: SizeMode = SizeMode.Responsive(
        setOf(
            DpSize(160.dp, 160.dp), // 2x2
            DpSize(320.dp, 160.dp), // 4x2
        )
    )

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val data = loadWidgetData(context)
        provideContent {
            GlanceTheme {
                WidgetContent(data)
            }
        }
    }
}

class PocketwiseWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = PocketwiseWidget()
}

@Composable
private fun WidgetContent(data: WidgetData) {
    val overBudget = data.budgetFraction > 1f
    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(WidgetColors.surface)
            .cornerRadius(26.dp)
            .clickable(actionStartActivity<MainActivity>())
            .padding(18.dp),
    ) {
        Column(modifier = GlanceModifier.fillMaxSize()) {
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "LEFT TO SPEND",
                    style = TextStyle(
                        color = WidgetColors.muted,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    modifier = GlanceModifier.defaultWeight(),
                )
                QuickAddButton()
            }
            Spacer(GlanceModifier.height(6.dp))
            Text(
                data.leftToSpend,
                style = TextStyle(
                    color = if (overBudget) WidgetColors.negative else WidgetColors.ink,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                ),
            )
            Text(
                data.perDay,
                style = TextStyle(color = WidgetColors.muted, fontSize = 13.sp),
            )
            Spacer(GlanceModifier.height(12.dp))
            LinearProgressIndicator(
                progress = data.budgetFraction.coerceIn(0f, 1f),
                modifier = GlanceModifier.fillMaxWidth().height(8.dp),
                color = if (overBudget) WidgetColors.negative else WidgetColors.primary,
                backgroundColor = WidgetColors.track,
            )
            Spacer(GlanceModifier.defaultWeight())
            Text(
                data.balance,
                style = TextStyle(color = WidgetColors.muted, fontSize = 13.sp),
            )
        }
    }
}

@Composable
private fun QuickAddButton() {
    val intent = Intent(Intent.ACTION_VIEW).apply {
        setClassName("com.chamindu.pocketwise", "com.chamindu.pocketwise.MainActivity")
        putExtra("open_add_expense", true)
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
    }
    Box(
        modifier = GlanceModifier
            .size(40.dp)
            .background(WidgetColors.primary)
            .cornerRadius(20.dp)
            .clickable(actionStartActivity(intent)),
        contentAlignment = Alignment.Center,
    ) {
        // Material Symbols Rounded "add" — export as vector drawable ic_add_rounded
        Image(
            provider = ImageProvider(R.drawable.ic_add_rounded),
            contentDescription = "Add an expense",
            modifier = GlanceModifier.size(22.dp),
            colorFilter = ColorFilter.tint(ColorProvider(Color.White)),
        )
    }
}
