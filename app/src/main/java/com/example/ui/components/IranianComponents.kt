package com.example.ui.components

import android.annotation.SuppressLint
import android.view.MotionEvent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.CameraMode
import com.example.data.CarSpec
import com.example.data.IranEnvironment
import com.example.data.formatNumberFa
import com.example.engine.GLTextureView
import com.example.engine.GameRenderer
import com.example.engine.GameSimulation
import com.example.engine.RenderSceneMode
import com.example.ui.theme.AsphaltDeep
import com.example.ui.theme.AsphaltElevated
import com.example.ui.theme.AsphaltStroke
import com.example.ui.theme.Firoozeh
import com.example.ui.theme.GlassCard
import com.example.ui.theme.SaffronGold
import com.example.ui.theme.TextPrimary

@SuppressLint("ClickableViewAccessibility")
@Composable
fun GameGLView(
    simulation: GameSimulation,
    sceneMode: RenderSceneMode,
    showroomCarKey: String,
    showroomEnv: IranEnvironment,
    cameraMode: CameraMode,
    interactiveRotate: Boolean,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val renderer = remember(simulation, context) {
        GameRenderer(simulation, sceneMode, context)
    }

    renderer.sceneMode = sceneMode
    renderer.showroomCarKey = showroomCarKey
    renderer.showroomEnv = showroomEnv
    renderer.cameraMode = cameraMode

    val glView = remember(context, renderer) {
        GLTextureView(context, renderer)
    }

    DisposableEffect(lifecycleOwner, glView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> glView.onResume()
                Lifecycle.Event.ON_PAUSE -> glView.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            glView.onResume()
        }
        onDispose {
            glView.onPause()
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val touchListener = remember(renderer) {
        var lastX = 0f
        android.view.View.OnTouchListener { _, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    lastX = event.x
                    renderer.showroomAutoRotate = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = event.x - lastX
                    lastX = event.x
                    renderer.showroomYawDeg = (renderer.showroomYawDeg + dx * 0.55f) % 360f
                    true
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    renderer.showroomAutoRotate = true
                    true
                }
                else -> false
            }
        }
    }

    AndroidView(
        factory = { glView },
        modifier = modifier,
        update = { view ->
            if (interactiveRotate) {
                view.setOnTouchListener(touchListener)
            } else {
                view.setOnTouchListener(null)
                renderer.showroomAutoRotate = true
            }
        },
    )
}

@Composable
fun CoinBadge(
    coins: Int,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    val content: @Composable () -> Unit = {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.MonetizationOn,
                contentDescription = "سکه",
                tint = SaffronGold,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = formatNumberFa(coins),
                style = MaterialTheme.typography.labelLarge,
                color = TextPrimary,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
            )
            if (onClick != null) {
                Box(
                    modifier = Modifier
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(SaffronGold),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "خرید سکه",
                        tint = AsphaltDeep,
                        modifier = Modifier.size(14.dp),
                    )
                }
            }
        }
    }

    if (onClick != null) {
        Surface(
            onClick = onClick,
            modifier = modifier
                .minimumInteractiveComponentSize()
                .heightIn(min = 40.dp)
                .testTag("coin_store_badge_button"),
            shape = CircleShape,
            color = GlassCard,
            border = BorderStroke(1.dp, SaffronGold.copy(alpha = 0.65f)),
            content = content,
        )
    } else {
        Surface(
            modifier = modifier,
            shape = CircleShape,
            color = GlassCard,
            border = BorderStroke(1.dp, SaffronGold.copy(alpha = 0.55f)),
            content = content,
        )
    }
}

/**
 * Iconic Iranian license plate UI badge (پلاک ملی ایران).
 */
@Composable
fun IranianLicensePlate(car: CarSpec, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .height(34.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(Color(0xFFF6F7F9))
            .border(1.5.dp, Color(0xFF1F2937), RoundedCornerShape(6.dp)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Right side in RTL = blue I.R. Iran strip
        Box(
            modifier = Modifier
                .width(20.dp)
                .fillMaxHeight()
                .background(Color(0xFF0A3D91)),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(modifier = Modifier.size(width = 10.dp, height = 2.dp).background(Color(0xFF239F40)))
                Box(modifier = Modifier.size(width = 10.dp, height = 2.dp).background(Color.White))
                Box(modifier = Modifier.size(width = 10.dp, height = 2.dp).background(Color(0xFFDA0000)))
                Spacer(Modifier.height(2.dp))
                Text("IR", color = Color.White, fontSize = 6.sp, fontWeight = FontWeight.Bold)
            }
        }
        Row(
            modifier = Modifier.padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(car.plateCode, color = Color(0xFF111827), fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
            Text(car.plateLetter, color = Color(0xFFDC2626), fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
            Text(car.plateDigits, color = Color(0xFF111827), fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
        }
        Box(
            modifier = Modifier
                .width(1.dp)
                .fillMaxHeight()
                .background(Color(0xFF1F2937)),
        )
        Column(
            modifier = Modifier.padding(horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text("ایران", color = Color(0xFF111827), fontSize = 6.sp, fontWeight = FontWeight.Bold, lineHeight = 7.sp)
            Text(car.plateCityCode, color = Color(0xFF111827), fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, lineHeight = 12.sp)
        }
    }
}

@Composable
fun StatMeterRow(
    label: String,
    value: Float,
    color: Color = Firoozeh,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(56.dp),
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .height(8.dp)
                .clip(CircleShape)
                .background(AsphaltElevated)
                .border(0.5.dp, AsphaltStroke, CircleShape),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(value.coerceIn(0.05f, 1f))
                    .clip(CircleShape)
                    .background(
                        Brush.horizontalGradient(listOf(color, color.copy(alpha = 0.72f)))
                    ),
            )
        }
        Text(
            text = "${(value * 100).toInt()}".let { formatIntFa(it) },
            style = MaterialTheme.typography.labelMedium,
            color = TextPrimary,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.width(28.dp),
        )
    }
}

private fun formatIntFa(s: String): String {
    val map = charArrayOf('۰', '۱', '۲', '۳', '۴', '۵', '۶', '۷', '۸', '۹')
    return buildString(s.length) {
        for (ch in s) append(if (ch in '0'..'9') map[ch - '0'] else ch)
    }
}
