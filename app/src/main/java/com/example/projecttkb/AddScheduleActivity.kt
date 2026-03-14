package com.example.projecttkb

import android.Manifest
import android.app.AlarmManager
import android.app.DatePickerDialog
import android.app.PendingIntent
import android.app.TimePickerDialog
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Switch
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class AddScheduleActivity : AppCompatActivity() {
    private var selectedTime = "06:00"
    private var selectedDates = mutableSetOf<String>()
    private var isEditMode = false
    private var scheduleIdToEdit = -1
    private var currentColor = "#154C79"
    private lateinit var colorViews: List<View>
    private val colorHexes = listOf("#154C79", "#D32F2F", "#388E3C", "#FBC02D", "#8E24AA")
    private val selectionBorderColor = Color.parseColor("#154C79")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_add_schedule)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.POST_NOTIFICATIONS), 101)
            }
        }

        val edtSubject = findViewById<EditText>(R.id.edtSubject)
        val edtRoom = findViewById<EditText>(R.id.edtRoom)
        val swImportant = findViewById<Switch>(R.id.swImportant)
        val btnPickDate = findViewById<Button>(R.id.btnPickDate)
        val btnPickTime = findViewById<Button>(R.id.btnPickTime)
        val btnSave = findViewById<Button>(R.id.btnSave)
        val chipGroupDates = findViewById<ChipGroup>(R.id.chipGroupDates)

        val layoutRecurring = findViewById<LinearLayout>(R.id.layoutRecurring)
        val edtRepeatWeeks = findViewById<EditText>(R.id.edtRepeatWeeks)

        val vColor1 = findViewById<View>(R.id.vColor1)
        val vColor2 = findViewById<View>(R.id.vColor2)
        val vColor3 = findViewById<View>(R.id.vColor3)
        val vColor4 = findViewById<View>(R.id.vColor4)
        val vColor5 = findViewById<View>(R.id.vColor5)
        colorViews = listOf(vColor1, vColor2, vColor3, vColor4, vColor5)

        fun updateColorSelectionUI() {
            for (i in colorViews.indices) {
                val view = colorViews[i]
                val colorHex = colorHexes[i]
                val isSelected = (colorHex == currentColor)
                val drawable = GradientDrawable().apply {
                    shape = GradientDrawable.RECTANGLE
                    setColor(Color.parseColor(colorHex))
                    if (isSelected) setStroke(3 * resources.displayMetrics.density.toInt(), selectionBorderColor)
                    else setStroke(0, Color.TRANSPARENT)
                }
                view.background = drawable
            }
        }

        vColor1.setOnClickListener { currentColor = "#154C79"; updateColorSelectionUI() }
        vColor2.setOnClickListener { currentColor = "#D32F2F"; updateColorSelectionUI() }
        vColor3.setOnClickListener { currentColor = "#388E3C"; updateColorSelectionUI() }
        vColor4.setOnClickListener { currentColor = "#FBC02D"; updateColorSelectionUI() }
        vColor5.setOnClickListener { currentColor = "#8E24AA"; updateColorSelectionUI() }

        scheduleIdToEdit = intent.getIntExtra("EXTRA_ID", -1)
        isEditMode = (scheduleIdToEdit != -1)

        // === THÊM MỚI 1: Công cụ để kiểm tra ngày quá khứ ===
        val sdfCheck = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
        val todayCal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        // ====================================================

        if (isEditMode) {
            edtSubject.setText(intent.getStringExtra("EXTRA_NAME"))
            edtRoom.setText(intent.getStringExtra("EXTRA_ROOM"))
            swImportant.isChecked = intent.getBooleanExtra("EXTRA_IMPORTANT", false)
            selectedTime = intent.getStringExtra("EXTRA_TIME") ?: "08:00"
            currentColor = intent.getStringExtra("EXTRA_COLOR") ?: "#154C79"
            val oldDate = intent.getStringExtra("EXTRA_DATE") ?: ""
            selectedDates.add(oldDate)
            btnPickDate.text = "Đổi ngày khác"
            btnSave.text = "CẬP NHẬT SỰ KIỆN"
            layoutRecurring.visibility = View.GONE
        } else {
            val dateFromMain = intent.getStringExtra("SELECTED_DATE_FROM_MAIN")
            if (!dateFromMain.isNullOrEmpty()) {
                // === THÊM MỚI 2: Ép ngày quá khứ từ màn hình chính thành ngày hôm nay ===
                try {
                    val dateObj = sdfCheck.parse(dateFromMain)
                    if (dateObj != null && dateObj.before(todayCal.time)) {
                        val todayStr = sdfCheck.format(Calendar.getInstance().time)
                        selectedDates.add(todayStr)
                    } else {
                        selectedDates.add(dateFromMain)
                    }
                } catch (e: Exception) {
                    selectedDates.add(dateFromMain)
                }
                // ========================================================================
            } else {
                val today = Calendar.getInstance()
                selectedDates.add(String.format("%02d/%02d/%04d", today.get(Calendar.DAY_OF_MONTH), today.get(Calendar.MONTH) + 1, today.get(Calendar.YEAR)))
            }
            currentColor = "#154C79"
        }

        updateColorSelectionUI()

        fun updateDatesUI() {
            chipGroupDates.removeAllViews()
            for (dateStr in selectedDates) {
                val chip = Chip(this)
                chip.text = dateStr
                chip.isCloseIconVisible = true
                chip.setOnCloseIconClickListener {
                    selectedDates.remove(dateStr)
                    updateDatesUI()
                }
                chipGroupDates.addView(chip)
            }
        }

        updateDatesUI()
        btnPickTime.text = "Giờ: $selectedTime"

        btnPickDate.setOnClickListener {
            val c = Calendar.getInstance()
            val dpd = DatePickerDialog(this, { _, year, month, dayOfMonth ->
                val newDate = String.format("%02d/%02d/%04d", dayOfMonth, month + 1, year)
                if (isEditMode) selectedDates.clear()
                selectedDates.add(newDate)
                updateDatesUI()
            }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH))

            // === THÊM MỚI 3: Đóng băng (làm mờ) các ngày quá khứ trong bộ chọn lịch ===
            dpd.datePicker.minDate = System.currentTimeMillis() - 1000
            dpd.show()
            // ========================================================================
        }

        btnPickTime.setOnClickListener {
            val timeParts = selectedTime.split(":")
            val currentHour = try { timeParts[0].toInt() } catch (e: Exception) { 8 }
            val currentMinute = try { timeParts[1].toInt() } catch (e: Exception) { 0 }
            TimePickerDialog(this, { _, hour, minute ->
                selectedTime = String.format("%02d:%02d", hour, minute)
                btnPickTime.text = "Giờ: $selectedTime"
            }, currentHour, currentMinute, true).show()
        }

        btnSave.setOnClickListener {
            val name = edtSubject.text.toString()
            val room = edtRoom.text.toString()
            val isImportant = swImportant.isChecked

            if (name.isEmpty() || room.isEmpty()) {
                Toast.makeText(this, "Vui lòng nhập đủ thông tin", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (selectedDates.isEmpty()) {
                Toast.makeText(this, "Vui lòng chọn  ngày", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            // === THÊM MỚI 4: Kiểm tra lần cuối trước khi Lưu, chặn tuyệt đối ngày quá khứ ===
            for (dateStr in selectedDates) {
                try {
                    val dateObj = sdfCheck.parse(dateStr)
                    if (dateObj != null && dateObj.before(todayCal.time)) {
                        Toast.makeText(this, "⚠️ Bạn không thể lưu sự kiện vào quá khứ!", Toast.LENGTH_LONG).show()
                        return@setOnClickListener
                    }
                } catch (e: Exception) { e.printStackTrace() }
            }
            // ==============================================================================

            // LẤY TÊN TÀI KHOẢN ĐANG ĐĂNG NHẬP
            val prefs = getSharedPreferences("AppConfig", Context.MODE_PRIVATE)
            val currentUser = prefs.getString("CURRENT_USER", "unknown")

            val repeatWeeksStr = edtRepeatWeeks.text.toString()
            var repeatWeeks = try { repeatWeeksStr.toInt() } catch (e: Exception) { 1 }
            if (repeatWeeks < 1) repeatWeeks = 1
            if (repeatWeeks > 20) repeatWeeks = 20

            val finalDatesToSave = mutableSetOf<String>()
            val sdf = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())

            if (!isEditMode) {
                for (baseDateStr in selectedDates) {
                    try {
                        val date = sdf.parse(baseDateStr)
                        val cal = Calendar.getInstance()
                        cal.time = date!!
                        for (i in 0 until repeatWeeks) {
                            val futureDateStr = sdf.format(cal.time)
                            finalDatesToSave.add(futureDateStr)
                            cal.add(Calendar.WEEK_OF_YEAR, 1)
                        }
                    } catch (e: Exception) { e.printStackTrace() }
                }
            } else {
                finalDatesToSave.add(selectedDates.first())
            }

            lifecycleScope.launch(Dispatchers.IO) {
                val dao = AppDatabase.getDatabase(this@AddScheduleActivity).scheduleDao()

                if (isEditMode) {
                    val updatedSchedule = Schedule(
                        id = scheduleIdToEdit, subjectName = name, room = room,
                        date = finalDatesToSave.first(), startTime = selectedTime,
                        color = currentColor, isImportant = isImportant, owner = currentUser!!
                    )
                    dao.update(updatedSchedule)
                    scheduleNotification(finalDatesToSave.first(), selectedTime, name, room)
                } else {
                    // ĐÓNG DẤU CHỦ SỞ HỮU KHI THÊM MỚI
                    for (dateStr in finalDatesToSave) {
                        val newSchedule = Schedule(
                            id = 0, subjectName = name, room = room,
                            date = dateStr, startTime = selectedTime,
                            color = currentColor, isImportant = isImportant, owner = currentUser!!
                        )
                        dao.insert(newSchedule)
                        scheduleNotification(dateStr, selectedTime, name, room)
                    }
                }

                withContext(Dispatchers.Main) {
                    Toast.makeText(this@AddScheduleActivity, "Đã lưu lịch học thành công!", Toast.LENGTH_SHORT).show()
                    finish()
                }
            }
        }
    }

    private fun scheduleNotification(date: String, time: String, subjectName: String, room: String) {
        val alarmManager = getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(this, AlarmReceiver::class.java).apply {
            putExtra("SUBJECT_NAME", subjectName)
            putExtra("ROOM", room)
        }
        val pendingIntent = PendingIntent.getBroadcast(this, System.currentTimeMillis().toInt(), intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

        val dateParts = date.split("/")
        val day = try { dateParts[0].toInt() } catch (e: Exception) { 1 }
        val month = try { dateParts[1].toInt() - 1 } catch (e: Exception) { 0 }
        val year = try { dateParts[2].toInt() } catch (e: Exception) { 2024 }

        val timeParts = time.split(":")
        val hour = try { timeParts[0].toInt() } catch (e: Exception) { 8 }
        val minute = try { timeParts[1].toInt() } catch (e: Exception) { 0 }

        val calendar = Calendar.getInstance()
        calendar.set(Calendar.YEAR, year)
        calendar.set(Calendar.MONTH, month)
        calendar.set(Calendar.DAY_OF_MONTH, day)
        calendar.set(Calendar.HOUR_OF_DAY, hour)
        calendar.set(Calendar.MINUTE, minute)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)

        if (calendar.timeInMillis > System.currentTimeMillis()) {
            try {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, calendar.timeInMillis, pendingIntent)
            } catch (e: SecurityException) { e.printStackTrace() }
        }
    }
}