package com.otokutuk.app.ui.sheets

import com.otokutuk.app.ui.TermsText
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.otokutuk.app.R
import com.otokutuk.app.ui.*

/** Bottom sheet for whatever [AppViewModel.sheet] currently holds. */
@Composable
fun SheetHost(model: AppViewModel) {
    when (val sheet = model.sheet) {
        null -> Unit
        Sheet.NewRecord -> NewRecordSheet(model)
        Sheet.Terms -> BottomSheet("Kullanım Şartları", { model.sheet = null }) { TermsText() }
        Sheet.Filters -> FilterSheet(model)
        Sheet.Licenses -> BottomSheet("Açık Kaynak ve Lisanslar", { model.sheet = null }) { LicensesContent() }
        Sheet.Odometer -> OdometerSheet(model)
        Sheet.Alerts -> AlertsSheet(model)
        Sheet.Vehicles -> VehiclesSheet(model)
        is Sheet.VehicleEdit -> key(sheet.id) { VehicleEditSheet(model, sheet.id) }
        is Sheet.Confirm -> ConfirmDangerSheet(model, sheet.action)
        is Sheet.Detail -> DetailSheet(model, sheet.recordId)
        is Sheet.Form -> RecordFormSheet(model, sheet.draft)
    }
}

@Composable
fun BottomSheet(
    title: String,
    onDismiss: () -> Unit,
    footer: (@Composable () -> Unit)? = null,
    /** Panel colour; the default is the theme's surface. */
    container: Color? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val p = LocalPalette.current
    val slide = remember { Animatable(1f) }
    LaunchedEffect(Unit) { slide.animateTo(0f, tween(220)) }
    BackHandler(onBack = onDismiss)
    Box(
        Modifier.fillMaxSize().background(Color(0x8F020617))
            .pointerInput(Unit) { detectTapGestures { onDismiss() } }
            .statusBarsPadding().imePadding(),
        Alignment.BottomCenter,
    ) {
        Column(
            Modifier.fillMaxWidth().fillMaxHeightAtMost(0.94f)
                .graphicsLayer { translationY = size.height * slide.value }
                .clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)).background(container ?: p.surface)
                // Swallow taps so they do not reach the dismissing backdrop.
                .pointerInput(Unit) { detectTapGestures {} }
                .semantics { paneTitle = title },
        ) {
            Box(Modifier.align(Alignment.CenterHorizontally).padding(top = 10.dp, bottom = 4.dp).size(40.dp, 4.dp).box(p.border, shape = CircleShape))
            Row(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Label(title, 14, FontWeight.ExtraBold, modifier = Modifier.weight(1f))
                SquareButton(R.drawable.ic_x, "Pencereyi kapat", onClick = onDismiss)
            }
            HorizontalDivider(color = p.border)
            Column(
                Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()).padding(16.dp),
                Arrangement.spacedBy(12.dp), content = content,
            )
            if (footer != null) {
                HorizontalDivider(color = p.border)
                Box(Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) { footer() }
            }
            Spacer(Modifier.navigationBarsPadding())
        }
    }
}

private fun Modifier.fillMaxHeightAtMost(fraction: Float) = this.then(
    Modifier.layout { measurable, constraints ->
        val max = (constraints.maxHeight * fraction).toInt()
        val placeable = measurable.measure(constraints.copy(minHeight = 0, maxHeight = max))
        layout(placeable.width, placeable.height) { placeable.place(0, 0) }
    },
)
