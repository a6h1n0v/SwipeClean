package com.swipeclean.app

import android.app.Activity
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.media.MediaMetadataRetriever
import android.os.Bundle
import android.text.format.Formatter
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

class SwipeActivity : Activity() {
    private lateinit var items: List<Item>
    private var idx = 0
    private var freed = 0L
    private lateinit var card: FrameLayout
    private lateinit var preview: ImageView
    private lateinit var emoji: TextView
    private lateinit var nameTv: TextView
    private lateinit var infoTv: TextView
    private lateinit var tagKeep: TextView
    private lateinit var tagDel: TextView
    private lateinit var counter: TextView
    private lateinit var buttons: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val cat = intent.getStringExtra("cat") ?: "Photos"
        items = Media.scan(this).filter { it.cat == cat }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#F4F7F6"))
            setPadding(dp(16), dp(36), dp(16), dp(16))
        }
        counter = TextView(this).apply {
            textSize = 16f; gravity = Gravity.CENTER; setTextColor(Color.parseColor("#455A64"))
            setPadding(0, 0, 0, dp(12))
        }
        root.addView(counter)

        card = FrameLayout(this).apply {
            background = round(Color.WHITE, dp(24)); elevation = dp(8).toFloat()
            clipToOutline = true
        }
        preview = ImageView(this).apply { scaleType = ImageView.ScaleType.FIT_CENTER }
        card.addView(preview, FrameLayout.LayoutParams(-1, -1))
        emoji = TextView(this).apply { textSize = 90f; gravity = Gravity.CENTER }
        card.addView(emoji, FrameLayout.LayoutParams(-1, -1))

        val bar = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#B3000000"))
            setPadding(dp(16), dp(10), dp(16), dp(10))
        }
        nameTv = TextView(this).apply { textSize = 16f; setTextColor(Color.WHITE); maxLines = 2 }
        infoTv = TextView(this).apply { textSize = 13f; setTextColor(Color.parseColor("#CFD8DC")) }
        bar.addView(nameTv); bar.addView(infoTv)
        card.addView(bar, FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM))

        tagKeep = TextView(this).apply {
            text = "KEEP"; textSize = 26f; setTextColor(Color.parseColor("#2E7D32")); alpha = 0f
            setTypeface(typeface, android.graphics.Typeface.BOLD)
            setPadding(dp(12), dp(4), dp(12), dp(4)); background = round(Color.parseColor("#C8E6C9"), dp(10))
        }
        card.addView(tagKeep, FrameLayout.LayoutParams(-2, -2, Gravity.TOP or Gravity.START).apply { setMargins(dp(16), dp(16), 0, 0) })
        tagDel = TextView(this).apply {
            text = "DELETE"; textSize = 26f; setTextColor(Color.parseColor("#C62828")); alpha = 0f
            setTypeface(typeface, android.graphics.Typeface.BOLD)
            setPadding(dp(12), dp(4), dp(12), dp(4)); background = round(Color.parseColor("#FFCDD2"), dp(10))
        }
        card.addView(tagDel, FrameLayout.LayoutParams(-2, -2, Gravity.TOP or Gravity.END).apply { setMargins(0, dp(16), dp(16), 0) })

        root.addView(card, LinearLayout.LayoutParams(-1, 0, 1f))

        buttons = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; setPadding(0, dp(14), 0, 0) }
        val del = Button(this).apply { text = "✕ Delete"; setOnClickListener { fling(false) } }
        val keep = Button(this).apply { text = "✓ Keep"; setOnClickListener { fling(true) } }
        buttons.addView(del, LinearLayout.LayoutParams(0, -2, 1f).apply { rightMargin = dp(8) })
        buttons.addView(keep, LinearLayout.LayoutParams(0, -2, 1f).apply { leftMargin = dp(8) })
        root.addView(buttons)
        setContentView(root)

        card.setOnTouchListener(object : View.OnTouchListener {
            var downX = 0f
            override fun onTouch(v: View, e: MotionEvent): Boolean {
                when (e.action) {
                    MotionEvent.ACTION_DOWN -> downX = e.rawX
                    MotionEvent.ACTION_MOVE -> {
                        val dx = e.rawX - downX
                        v.translationX = dx; v.rotation = dx / 40f
                        tagKeep.alpha = (dx / 300f).coerceIn(0f, 1f)
                        tagDel.alpha = (-dx / 300f).coerceIn(0f, 1f)
                    }
                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                        val dx = e.rawX - downX
                        val th = v.width * 0.3f
                        if (dx > th) fling(true)
                        else if (dx < -th) fling(false)
                        else {
                            v.animate().translationX(0f).rotation(0f).setDuration(150).start()
                            tagKeep.alpha = 0f; tagDel.alpha = 0f
                        }
                    }
                }
                return true
            }
        })
        showItem()
    }

    private fun fling(keep: Boolean) {
        val w = card.width.toFloat()
        card.animate().translationX(if (keep) w * 1.5f else -w * 1.5f)
            .rotation(if (keep) 20f else -20f).setDuration(180)
            .withEndAction { act(keep) }.start()
    }

    private fun act(keep: Boolean) {
        val item = items[idx]
        if (keep) Media.keep(this, item.path)
        else if (Media.delete(this, item)) freed += item.size
        else Toast.makeText(this, "Delete aayilla: ${item.name}", Toast.LENGTH_SHORT).show()
        idx++
        card.animate().cancel()
        card.translationX = 0f; card.rotation = 0f
        tagKeep.alpha = 0f; tagDel.alpha = 0f
        showItem()
    }

    private fun showItem() {
        if (idx >= items.size) {
            card.visibility = View.GONE; buttons.visibility = View.GONE
            counter.textSize = 22f
            counter.text = "All done 🎉\nFreed ${Formatter.formatFileSize(this, freed)}"
            return
        }
        val item = items[idx]
        counter.text = "${idx + 1} / ${items.size}  •  Freed ${Formatter.formatFileSize(this, freed)}"
        nameTv.text = item.name
        infoTv.text = Formatter.formatFileSize(this, item.size)
        preview.setImageBitmap(null)
        emoji.text = Media.icons[item.cat]; emoji.visibility = View.VISIBLE
        val shown = idx
        Thread {
            val bmp = thumb(item)
            runOnUiThread {
                if (shown == idx && bmp != null) {
                    preview.setImageBitmap(bmp); emoji.visibility = View.GONE
                }
            }
        }.start()
    }

    private fun thumb(item: Item): Bitmap? = try {
        when {
            item.mime.startsWith("image/") -> decodeImage(item.path)
            item.mime.startsWith("video/") -> {
                val r = MediaMetadataRetriever()
                try { r.setDataSource(item.path); r.getFrameAtTime(1_000_000) } finally { r.release() }
            }
            else -> null
        }
    } catch (e: Exception) { null }

    private fun decodeImage(path: String): Bitmap? {
        val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, o)
        var s = 1
        while (o.outWidth / s > 1200 || o.outHeight / s > 1200) s *= 2
        return BitmapFactory.decodeFile(path, BitmapFactory.Options().apply { inSampleSize = s })
    }
}
