package id.gamebooster.app

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.view.View

data class CrosshairConfig(
    val style: Int = 0,            // 0 = titik, 1 = plus, 2 = cincin
    val sizeDp: Float = 10f,
    val color: Int = 0xFFFF1744.toInt(),
    val opacity: Float = 1f,
    val offsetYdp: Float = 0f
) {
    fun save(ctx: Context) {
        ctx.getSharedPreferences("crosshair", Context.MODE_PRIVATE).edit()
            .putInt("style", style)
            .putFloat("size", sizeDp)
            .putInt("color", color)
            .putFloat("opacity", opacity)
            .putFloat("offy", offsetYdp)
            .apply()
    }

    companion object {
        fun load(ctx: Context): CrosshairConfig {
            val p = ctx.getSharedPreferences("crosshair", Context.MODE_PRIVATE)
            return CrosshairConfig(
                style = p.getInt("style", 0),
                sizeDp = p.getFloat("size", 10f),
                color = p.getInt("color", 0xFFFF1744.toInt()),
                opacity = p.getFloat("opacity", 1f),
                offsetYdp = p.getFloat("offy", 0f)
            )
        }
    }
}

val CROSSHAIR_COLORS: List<Int> =
    listOf(0xFFFF1744, 0xFF00E676, 0xFFFFFFFF, 0xFFFFEA00, 0xFF00E5FF).map { it.toInt() }

/** Menggambar crosshair di tengah View. Dipakai di overlay dan di pratinjau. */
class CrosshairView(ctx: Context) : View(ctx) {
    private var style = 0
    private var sizeDp = 10f
    private var color = Color.RED
    private var opacity = 1f

    private val d = resources.displayMetrics.density
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.style = Paint.Style.FILL }
    private val line = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }

    fun setConfig(c: CrosshairConfig) {
        style = c.style
        sizeDp = c.sizeDp
        color = c.color
        opacity = c.opacity
        invalidate()
    }

    private fun stroke(c: Canvas, x1: Float, y1: Float, x2: Float, y2: Float, a: Int) {
        line.color = Color.BLACK; line.alpha = a; line.strokeWidth = 4.5f * d
        c.drawLine(x1, y1, x2, y2, line)
        line.color = color; line.alpha = a; line.strokeWidth = 2.5f * d
        c.drawLine(x1, y1, x2, y2, line)
    }

    private fun dot(c: Canvas, cx: Float, cy: Float, r: Float, a: Int) {
        fill.color = Color.BLACK; fill.alpha = a
        c.drawCircle(cx, cy, r + 1.5f * d, fill)
        fill.color = color; fill.alpha = a
        c.drawCircle(cx, cy, r, fill)
    }

    override fun onDraw(canvas: Canvas) {
        val cx = width / 2f
        val cy = height / 2f
        val r = sizeDp * d / 2f
        val a = (opacity * 255).toInt().coerceIn(40, 255)
        when (style) {
            1 -> {
                val gap = r * 0.35f
                stroke(canvas, cx + gap, cy, cx + r, cy, a)
                stroke(canvas, cx - gap, cy, cx - r, cy, a)
                stroke(canvas, cx, cy + gap, cx, cy + r, a)
                stroke(canvas, cx, cy - gap, cx, cy - r, a)
                dot(canvas, cx, cy, 1.2f * d, a)
            }
            2 -> {
                line.color = Color.BLACK; line.alpha = a; line.strokeWidth = 4.5f * d
                canvas.drawCircle(cx, cy, r, line)
                line.color = color; line.alpha = a; line.strokeWidth = 2.5f * d
                canvas.drawCircle(cx, cy, r, line)
                dot(canvas, cx, cy, 1.2f * d, a)
            }
            else -> dot(canvas, cx, cy, r, a)
        }
    }
}
