package com.swipeclean.app

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.Settings
import android.text.format.Formatter
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

class MainActivity : Activity() {
    private lateinit var list: LinearLayout
    private lateinit var status: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#F4F7F6"))
            setPadding(dp(20), dp(40), dp(20), dp(20))
        }
        root.addView(TextView(this).apply {
            text = "SwipeClean"; textSize = 30f; setTextColor(Color.parseColor("#00695C"))
            setTypeface(typeface, android.graphics.Typeface.BOLD)
        })
        status = TextView(this).apply {
            text = "Left Delete, Right Keep"; textSize = 15f
            setTextColor(Color.parseColor("#607D8B")); setPadding(0, dp(4), 0, dp(16))
        }
        root.addView(status)
        list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        root.addView(ScrollView(this).apply { addView(list) })
        setContentView(root)
    }

    override fun onResume() {
        super.onResume()
        if (hasAccess()) load() else showGrant()
    }

    private fun hasAccess(): Boolean =
        if (Build.VERSION.SDK_INT >= 30) Environment.isExternalStorageManager()
        else checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE) ==
            android.content.pm.PackageManager.PERMISSION_GRANTED

    private fun requestAccess() {
        if (Build.VERSION.SDK_INT >= 30) {
            startActivity(
                Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION)
                    .setData(Uri.parse("package:$packageName"))
            )
        } else {
            requestPermissions(
                arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE, Manifest.permission.WRITE_EXTERNAL_STORAGE), 1
            )
        }
    }

    private fun showGrant() {
        list.removeAllViews()
        list.addView(TextView(this).apply {
            text = "Files kaanikkaanum delete cheyyaanum 'All files access' allow cheyyanam."
            textSize = 16f; setPadding(0, 0, 0, dp(16))
        })
        list.addView(Button(this).apply {
            text = "Allow access"
            setOnClickListener { requestAccess() }
        })
    }

    private fun load() {
        status.text = "Scanning…"
        Thread {
            val items = Media.scan(this)
            runOnUiThread { render(items) }
        }.start()
    }

    private fun render(items: List<Item>) {
        status.text = "Left Delete, Right Keep"
        list.removeAllViews()
        for (cat in Media.cats) {
            val group = items.filter { it.cat == cat }
            val total = group.sumOf { it.size }
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(16), dp(16), dp(16), dp(16))
                background = round(Color.WHITE, dp(16))
                elevation = dp(3).toFloat()
                isClickable = true
                setOnClickListener {
                    if (group.isNotEmpty())
                        startActivity(Intent(this@MainActivity, SwipeActivity::class.java).putExtra("cat", cat))
                }
            }
            row.addView(TextView(this).apply { text = Media.icons[cat]; textSize = 30f; setPadding(0, 0, dp(16), 0) })
            val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
            col.addView(TextView(this).apply { text = cat; textSize = 18f; setTextColor(Color.parseColor("#263238")) })
            col.addView(TextView(this).apply {
                text = "${group.size} files • ${Formatter.formatFileSize(this@MainActivity, total)}"
                textSize = 14f; setTextColor(Color.parseColor("#78909C"))
            })
            row.addView(col)
            val lp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            lp.bottomMargin = dp(12)
            list.addView(row, lp)
        }
    }
}
