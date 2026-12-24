package com.example.padpulse

import android.app.Activity
import android.os.*
import android.view.InputDevice
import android.widget.*
import kotlin.math.*

class MainActivity : Activity() {
    private val handler = Handler(Looper.getMainLooper())
    private var manager: VibratorManager? = null
    private var mode: String? = null
    private var start = 0L
    private lateinit var status: TextView
    private lateinit var left: SeekBar
    private lateinit var right: SeekBar
    private lateinit var period: SeekBar

    private val modes = listOf("Постоянно", "Нарастание", "Волна", "Лесенка",
        "Пульс", "Противофаза", "Перекат", "Сердцебиение")

    private fun smooth(x: Double) = (1 - cos(PI * x)) / 2

    private fun levels(t: Double, T: Double): Pair<Double, Double> {
        val p = (t / T) % 1.0
        val tri = smooth(1 - abs(2 * p - 1))
        return when (mode) {
            "Нарастание" -> smooth(min(t / T, 1.0)).let { it to it }
            "Волна" -> tri to tri
            "Лесенка" -> ((floor(p * 5) + 1) / 5).let { it to it }
            "Пульс" -> if (p < .5) 1.0 to 1.0 else 0.0 to 0.0
            "Противофаза" -> if (p < .5) smooth(p * 2) to 0.0 else 0.0 to smooth(2 - p * 2)
            "Перекат" -> 1 - tri to tri
            "Сердцебиение" -> (t % 1.1).let {
                if (it < .15) 1.0 to .4 else if (it > .25 && it < .4) .7 to .3 else 0.0 to 0.0
            }
            else -> 1.0 to 1.0
        }
    }

    private val tick = object : Runnable {
        override fun run() {
            val t = (SystemClock.elapsedRealtime() - start) / 1000.0
            val (l, r) = levels(t, period.progress.toDouble())
            send(l * left.progress / 100, r * right.progress / 100)
            handler.postDelayed(this, 60)
        }
    }

    private fun send(l: Double, r: Double) {
        val vm = manager ?: return
        val ids = vm.vibratorIds
        val values = if (ids.size >= 2) listOf(l, r) else listOf(max(l, r))
        val combo = CombinedVibration.startParallel()
        var any = false
        values.forEachIndexed { i, v ->
            val amp = (v * 255).roundToInt()
            if (amp > 0) {
                combo.addVibrator(ids[i], VibrationEffect.createOneShot(200, min(amp, 255)))
                any = true
            }
        }
        if (any) vm.vibrate(combo.combine()) else vm.cancel()
    }

    private fun findPad() {
        val pad = InputDevice.getDeviceIds().toList()
            .mapNotNull { InputDevice.getDevice(it) }
            .firstOrNull { !it.isVirtual && it.vibratorManager.vibratorIds.isNotEmpty() }
        manager = pad?.vibratorManager
        status.text = if (pad == null) "Геймпад с вибрацией не найден" else {
            val vm = pad.vibratorManager
            val smoothOk = vm.vibratorIds.all { vm.getVibrator(it).hasAmplitudeControl() }
            "${pad.name}\nМоторов: ${vm.vibratorIds.size}. Регулировка силы: ${if (smoothOk) "есть" else "нет"}"
        }
    }

    private fun stop() {
        handler.removeCallbacks(tick)
        manager?.cancel()
        mode = null
    }

    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 96, 48, 48)
        }
        fun text(s: String) = TextView(this).apply { this.text = s; textSize = 16f; box.addView(this) }
        fun button(s: String, action: () -> Unit) =
            box.addView(Button(this).apply { text = s; setOnClickListener { action() } })
        fun slider(s: String, from: Int, to: Int, value: Int): SeekBar {
            text(s)
            return SeekBar(this).apply { min = from; max = to; progress = value; box.addView(this) }
        }
        status = text("")
        button("Найти геймпад") { stop(); findPad() }
        left = slider("Левый мотор", 0, 100, 70)
        right = slider("Правый мотор", 0, 100, 70)
        period = slider("Длина цикла (1–15 с)", 1, 15, 4)
        modes.forEach { name ->
            button(name) {
                stop(); findPad()
                mode = name
                start = SystemClock.elapsedRealtime()
                handler.post(tick)
            }
        }
        button("Стоп") { stop() }
        setContentView(ScrollView(this).apply { addView(box) })
    }

    override fun onResume() { super.onResume(); findPad() }
    override fun onPause() { stop(); super.onPause() }
}
