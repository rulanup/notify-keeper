package com.dsh.notifykeeper.ui

import android.app.Dialog
import android.os.Bundle
import android.widget.Toast
import androidx.fragment.app.DialogFragment
import com.dsh.notifykeeper.core.AppConfig
import com.dsh.notifykeeper.data.Stores
import com.dsh.notifykeeper.databinding.DialogSettingsBinding
import com.dsh.notifykeeper.notify.FetchScheduler
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.timepicker.MaterialTimePicker
import com.google.android.material.timepicker.TimeFormat
import java.time.LocalTime

/** 设置：鉴权 Token、每日通知时间、是否开启定时拉取。 */
class SettingsDialog : DialogFragment() {

    private var binding: DialogSettingsBinding? = null
    private var hour = 9
    private var minute = 0

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val view = DialogSettingsBinding.inflate(layoutInflater)
        binding = view

        val config = Stores.configStore(requireContext()).load()
        hour = config.notifyHour
        minute = config.notifyMinute
        view.inputToken.setText(config.token)
        view.switchAuto.isChecked = config.autoFetchEnabled
        updateTimeLabel()

        view.btnTime.setOnClickListener {
            val picker = MaterialTimePicker.Builder()
                .setTimeFormat(TimeFormat.CLOCK_24H)
                .setHour(hour)
                .setMinute(minute)
                .setTitleText("选择每日拉取时间")
                .build()
            picker.addOnPositiveButtonClickListener {
                hour = picker.hour
                minute = picker.minute
                updateTimeLabel()
            }
            picker.show(parentFragmentManager, "time_picker")
        }

        val dialog = MaterialAlertDialogBuilder(requireContext())
            .setTitle("设置")
            .setView(view.root)
            .setPositiveButton("保存", null)
            .setNegativeButton("取消", null)
            .create()

        dialog.setOnShowListener {
            dialog.getButton(android.app.AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                save(dialog)
            }
        }
        return dialog
    }

    private fun updateTimeLabel() {
        val view = binding ?: return
        val text = "每日拉取时间：" + hour.toString().padStart(2, '0') + ":" + minute.toString().padStart(2, '0')
        view.btnTime.text = text
    }

    private fun save(dialog: Dialog) {
        val view = binding ?: return
        val config = Stores.configStore(requireContext()).load()
        val updated = AppConfig(
            token = view.inputToken.text?.toString()?.trim().orEmpty(),
            notifyHour = hour,
            notifyMinute = minute,
            autoFetchEnabled = view.switchAuto.isChecked,
            lastNotifiedFingerprint = config.lastNotifiedFingerprint,
            lastFetchAtMillis = config.lastFetchAtMillis,
            lastErrorMessage = config.lastErrorMessage,
        )
        Stores.configStore(requireContext()).save(updated)

        if (updated.autoFetchEnabled) {
            FetchScheduler.scheduleNext(requireContext(), updated)
        } else {
            FetchScheduler.cancel(requireContext())
        }

        Toast.makeText(requireContext(), "设置已保存", Toast.LENGTH_SHORT).show()
        dialog.dismiss()
        (activity as? MainActivity)?.refreshUi()
    }

    override fun onDestroyView() {
        binding = null
        super.onDestroyView()
    }
}
