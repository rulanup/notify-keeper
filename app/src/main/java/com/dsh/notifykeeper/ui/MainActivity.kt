package com.dsh.notifykeeper.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.LinearLayoutManager
import com.dsh.notifykeeper.R
import com.dsh.notifykeeper.core.ApiConfig
import com.dsh.notifykeeper.core.Brief
import com.dsh.notifykeeper.core.FetchOutcome
import com.dsh.notifykeeper.core.ScheduleCalculator
import com.dsh.notifykeeper.data.Stores
import com.dsh.notifykeeper.databinding.ActivityMainBinding
import com.dsh.notifykeeper.notify.FetchRunner
import com.dsh.notifykeeper.notify.FetchScheduler
import com.dsh.notifykeeper.notify.Notifications
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import java.io.File

/** 主界面：接口状态、简报导语、编号要点、免费资源按钮。 */
class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var adapter: PointAdapter
    private lateinit var freebieAdapter: FreebieAdapter
    private var currentBrief: Brief? = null

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (!granted) {
            Toast.makeText(this, R.string.permission_needed, Toast.LENGTH_LONG).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setSupportActionBar(binding.toolbar)

        Notifications.ensureChannel(this)

        adapter = PointAdapter()
        binding.pointList.layoutManager = LinearLayoutManager(this)
        binding.pointList.adapter = adapter
        binding.pointList.isNestedScrollingEnabled = false

        freebieAdapter = FreebieAdapter { action -> openUrl(action.url) }
        binding.freebieList.layoutManager = LinearLayoutManager(this)
        binding.freebieList.adapter = freebieAdapter
        binding.freebieList.isNestedScrollingEnabled = false

        binding.btnFetch.setOnClickListener { fetchNow() }
        binding.btnSettings.setOnClickListener { SettingsDialog().show(supportFragmentManager, "settings") }
        binding.switchAuto.setOnCheckedChangeListener { _, checked ->
            val config = Stores.configStore(this).load().copy(autoFetchEnabled = checked)
            Stores.configStore(this).save(config)
            if (checked) {
                FetchScheduler.scheduleNext(this, config)
            } else {
                FetchScheduler.cancel(this)
            }
        }

        requestNotificationPermission()
    }

    override fun onResume() {
        super.onResume()
        refreshUi()
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.menu_main, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean = when (item.itemId) {
        R.id.action_export_csv -> {
            export("csv")
            true
        }

        R.id.action_export_json -> {
            export("json")
            true
        }

        R.id.action_history -> {
            showHistory()
            true
        }

        R.id.action_clear_history -> {
            Stores.briefStore(this).clear()
            refreshUi()
            true
        }

        else -> super.onOptionsItemSelected(item)
    }

    /** 刷新界面：配置状态 + 最新一份简报。 */
    fun refreshUi() {
        val config = Stores.configStore(this).load()
        binding.endpointText.text = "接口地址：" + ApiConfig.briefUrl()
        binding.switchAuto.isChecked = config.autoFetchEnabled

        val timeText = if (config.lastFetchAtMillis > 0) {
            ScheduleCalculator.formatDateTime(config.lastFetchAtMillis)
        } else {
            "尚未拉取"
        }
        binding.statusText.text = if (config.lastErrorMessage.isBlank()) {
            "上次拉取：" + timeText + "　通知时间：" +
                config.notifyHour.toString().padStart(2, '0') + ":" +
                config.notifyMinute.toString().padStart(2, '0')
        } else {
            "上次拉取：" + timeText + "　失败原因：" + config.lastErrorMessage
        }

        showBrief(Stores.briefStore(this).load().firstOrNull())
    }

    private fun showBrief(brief: Brief?) {
        currentBrief = brief
        if (brief == null) {
            binding.briefText.text = getString(R.string.no_brief)
            binding.briefMeta.visibility = View.GONE
            binding.freebiesNote.visibility = View.GONE
            binding.freebiesHeader.visibility = View.GONE
            binding.freebieList.visibility = View.GONE
            adapter.submitList(emptyList())
            freebieAdapter.submitList(emptyList())
            return
        }

        binding.briefText.text = brief.text.ifBlank { getString(R.string.no_brief) }
        binding.briefMeta.text = buildString {
            append(brief.date)
            append("　来源：").append(if (brief.isDegraded) "降级规则" else "模型 " + brief.model)
        }
        binding.briefMeta.visibility = View.VISIBLE
        if (brief.isDegraded && brief.error.isNotBlank()) {
            binding.briefMeta.text = binding.briefMeta.text.toString() + "（" + brief.error + "）"
        }

        adapter.submitList(brief.orderedPoints)

        val freebies = brief.orderedFreebies
        binding.freebiesHeader.visibility = if (freebies.isEmpty()) View.GONE else View.VISIBLE
        binding.freebieList.visibility = if (freebies.isEmpty()) View.GONE else View.VISIBLE
        freebieAdapter.submitList(freebies)

        binding.freebiesNote.text = brief.freebiesNote
        binding.freebiesNote.visibility = if (brief.freebiesNote.isBlank()) View.GONE else View.VISIBLE
    }

    private fun fetchNow() {
        binding.btnFetch.isEnabled = false
        val appContext = applicationContext
        Thread {
            val outcome = FetchRunner.run(appContext, notify = true)
            runOnUiThread {
                binding.btnFetch.isEnabled = true
                refreshUi()
                when (outcome) {
                    is FetchOutcome.Success -> {
                        val message = if (outcome.isNewContent) {
                            "已获取新简报并发送通知"
                        } else {
                            "简报内容未变化，未重复通知"
                        }
                        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
                    }

                    is FetchOutcome.Failed -> {
                        Toast.makeText(this, outcome.message, Toast.LENGTH_LONG).show()
                    }
                }
            }
        }.start()
    }

    private fun showHistory() {
        val briefs = Stores.briefStore(this).load()
        if (briefs.isEmpty()) {
            Toast.makeText(this, R.string.no_brief, Toast.LENGTH_SHORT).show()
            return
        }
        val labels = briefs.map { it.date + "　" + it.orderedPoints.size + " 要点" }.toTypedArray()
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.action_history)
            .setItems(labels) { _, which -> showBrief(briefs[which]) }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun export(extension: String) {
        val dir = getExternalFilesDir(null) ?: filesDir
        val target = File(dir, "exports/daily-brief." + extension)
        val store = Stores.briefStore(this)
        if (extension == "csv") {
            store.exportCsv(target)
        } else {
            store.exportJson(target)
        }
        Toast.makeText(this, "已导出到 " + target.absolutePath, Toast.LENGTH_LONG).show()
    }

    /** 用系统浏览器打开外链。 */
    private fun openUrl(url: String) {
        if (url.isBlank()) return
        runCatching { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
            .onFailure { Toast.makeText(this, R.string.open_link_failed, Toast.LENGTH_SHORT).show() }
    }

    private fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
}
