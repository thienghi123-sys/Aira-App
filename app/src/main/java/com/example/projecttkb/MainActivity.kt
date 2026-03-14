package com.example.projecttkb

import android.app.DatePickerDialog
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.GravityCompat
import androidx.drawerlayout.widget.DrawerLayout
import androidx.lifecycle.lifecycleScope
import com.google.android.material.floatingactionbutton.FloatingActionButton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Calendar

class MainActivity : AppCompatActivity() {
    private var currentWeekMonday: Calendar = Calendar.getInstance()
    private val weekDates = mutableListOf<String>()
    private lateinit var drawerLayout: DrawerLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        drawerLayout = findViewById(R.id.drawerLayout)

        val dayOfWeek = currentWeekMonday.get(Calendar.DAY_OF_WEEK)
        if (dayOfWeek == Calendar.SUNDAY) {
            currentWeekMonday.add(Calendar.DAY_OF_MONTH, -6)
        } else {
            currentWeekMonday.add(Calendar.DAY_OF_MONTH, Calendar.MONDAY - dayOfWeek)
        }
        val btnPrev = findViewById<Button>(R.id.btnPrev)
        val btnNext = findViewById<Button>(R.id.btnNext)
        val fabAdd = findViewById<FloatingActionButton>(R.id.fabAdd)
        val tvWeekRange = findViewById<TextView>(R.id.tvWeekRange)

        val btnDrawerLogin = findViewById<Button>(R.id.btnDrawerLogin)
        val btnDrawerRegister = findViewById<Button>(R.id.btnDrawerRegister)
        val btnLogout = findViewById<Button>(R.id.btnLogout)

        updateDrawerAuthUI()

        btnDrawerLogin?.setOnClickListener {
            startActivity(Intent(this, LoginActivity::class.java))
            drawerLayout.closeDrawers()
        }

        btnDrawerRegister?.setOnClickListener {
            startActivity(Intent(this, RegisterActivity::class.java))
            drawerLayout.closeDrawers()
        }

        btnLogout?.setOnClickListener {
            val prefs = getSharedPreferences("AppConfig", Context.MODE_PRIVATE)
            prefs.edit().remove("CURRENT_USER").apply()
            Toast.makeText(this, "Đã đăng xuất!", Toast.LENGTH_SHORT).show()
            updateDrawerAuthUI()

            loadDataFromDatabase()
        }

        btnPrev.setOnClickListener {
            currentWeekMonday.add(Calendar.DAY_OF_MONTH, -7)
            loadDataFromDatabase()
        }

        btnNext.setOnClickListener {
            currentWeekMonday.add(Calendar.DAY_OF_MONTH, 7)
            loadDataFromDatabase()
        }

        tvWeekRange.setOnClickListener {
            val c = currentWeekMonday.clone() as Calendar
            DatePickerDialog(this, { _, year, month, dayOfMonth ->
                val pickedCal = Calendar.getInstance()
                pickedCal.set(year, month, dayOfMonth)
                val pickedDay = pickedCal.get(Calendar.DAY_OF_WEEK)
                if (pickedDay == Calendar.SUNDAY) {
                    pickedCal.add(Calendar.DAY_OF_MONTH, -6)
                } else {
                    pickedCal.add(Calendar.DAY_OF_MONTH, Calendar.MONDAY - pickedDay)
                }
                currentWeekMonday = pickedCal
                loadDataFromDatabase()
            }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)).show()
        }

        fabAdd.setOnClickListener {
            val prefs = getSharedPreferences("AppConfig", Context.MODE_PRIVATE)
            val currentUser = prefs.getString("CURRENT_USER", null)

            if (currentUser == null) {
                Toast.makeText(this, " Bạn cần nạp vip để sử dụng APP", Toast.LENGTH_LONG).show()
                drawerLayout.openDrawer(GravityCompat.START)
            } else {
                val intent = Intent(this, AddScheduleActivity::class.java)
                if (weekDates.isNotEmpty()) {
                    intent.putExtra("SELECTED_DATE_FROM_MAIN", weekDates[0])
                }
                startActivity(intent)
            }
        }
    }
    override fun onResume() {
        super.onResume()
        updateDrawerAuthUI()
        loadDataFromDatabase()
    }
    private fun updateDrawerAuthUI() {
        val layoutAuth = findViewById<LinearLayout>(R.id.layoutAuth)
        val layoutProfile = findViewById<LinearLayout>(R.id.layoutProfile)
        val tvGreeting = findViewById<TextView>(R.id.tvGreeting)

        val prefs = getSharedPreferences("AppConfig", Context.MODE_PRIVATE)
        val currentUser = prefs.getString("CURRENT_USER", null)

        if (currentUser != null) {
            layoutAuth?.visibility = View.GONE
            layoutProfile?.visibility = View.VISIBLE
            tvGreeting?.text = "Xin chào, $currentUser!"
        } else {
            layoutAuth?.visibility = View.VISIBLE
            layoutProfile?.visibility = View.GONE
        }
    }

    private fun loadDataFromDatabase() {
        val tvWeekRange = findViewById<TextView>(R.id.tvWeekRange)
        if (tvWeekRange == null) return

        val dayLayouts = listOf(
            findViewById<LinearLayout>(R.id.listMon),
            findViewById<LinearLayout>(R.id.listTue),
            findViewById<LinearLayout>(R.id.listWed),
            findViewById<LinearLayout>(R.id.listThu),
            findViewById<LinearLayout>(R.id.listFri),
            findViewById<LinearLayout>(R.id.listSat),
            findViewById<LinearLayout>(R.id.listSun)
        )
        weekDates.clear()
        val tempCal = currentWeekMonday.clone() as Calendar
        for (i in 0..6) {
            val dateStr = String.format("%02d/%02d/%04d", tempCal.get(Calendar.DAY_OF_MONTH), tempCal.get(Calendar.MONTH) + 1, tempCal.get(Calendar.YEAR))
            weekDates.add(dateStr)
            tempCal.add(Calendar.DAY_OF_MONTH, 1)
        }
        val startStr = weekDates[0].substring(0, 5)
        val endStr = weekDates[6].substring(0, 5)
        tvWeekRange.text = "$startStr - $endStr"

        val prefs = getSharedPreferences("AppConfig", Context.MODE_PRIVATE)
        val currentUser = prefs.getString("CURRENT_USER", null)

        lifecycleScope.launch(Dispatchers.IO) {
            val listFromDb = if (currentUser != null) {
                AppDatabase.getDatabase(this@MainActivity).scheduleDao().getSchedulesByUser(currentUser)
            } else {
                emptyList()
            }

            withContext(Dispatchers.Main) {
                for (layout in dayLayouts) {
                    layout?.removeAllViews()
                }
                val sortedList = listFromDb.sortedBy { it.startTime }
                for (item in sortedList) {
                    val colIndex = weekDates.indexOf(item.date)
                    if (colIndex != -1) {
                        val targetLayout = dayLayouts[colIndex]
                        if (targetLayout != null) {
                            val itemView = layoutInflater.inflate(R.layout.item_schedule, targetLayout, false)
                            val tvSubject = itemView.findViewById<TextView>(R.id.tvSubject)
                            val tvRoom = itemView.findViewById<TextView>(R.id.tvRoom)
                            val tvTime = itemView.findViewById<TextView>(R.id.tvTime)
                            val imgImportant = itemView.findViewById<ImageView>(R.id.imgImportant)
                            val layoutBg = itemView.findViewById<View>(R.id.layoutBackground)

                            tvSubject.text = item.subjectName
                            tvRoom.text = "Phòng: ${item.room}"
                            tvTime?.text = "Giờ: ${item.startTime}"
                            tvSubject.setTextColor(Color.WHITE)
                            tvRoom.setTextColor(Color.WHITE)
                            tvTime?.setTextColor(Color.parseColor("#FFF59D"))
                            try {
                                layoutBg.setBackgroundColor(Color.parseColor(item.color))
                            } catch (e: Exception) {
                                layoutBg.setBackgroundColor(Color.GRAY)
                            }
                            imgImportant.visibility = if (item.isImportant) View.VISIBLE else View.GONE
                            itemView.setOnClickListener {
                                if (currentUser == null) {
                                    Toast.makeText(this@MainActivity, "Bạn cần đăng nhập để sử dụng tính năng này", Toast.LENGTH_SHORT).show()
                                    drawerLayout.openDrawer(GravityCompat.START)
                                    return@setOnClickListener
                                }

                                //  CHẶN KHÔNG CHO TƯƠNG TÁC NẾU SỰ KIỆN Đã trôi qua
                                try {
                                    val sdfCheck = java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.getDefault())
                                    val eventDate = sdfCheck.parse(item.date)
                                    val todayCal = Calendar.getInstance().apply {
                                        set(Calendar.HOUR_OF_DAY, 0)
                                        set(Calendar.MINUTE, 0)
                                        set(Calendar.SECOND, 0)
                                        set(Calendar.MILLISECOND, 0)
                                    }

                                    if (eventDate != null && eventDate.before(todayCal.time)) {
                                        Toast.makeText(this@MainActivity, "⚠ Sự kiện đã trôi qua không thể chỉnh sửa", Toast.LENGTH_LONG).show()
                                        return@setOnClickListener
                                    }
                                } catch (e: Exception) {
                                    e.printStackTrace()
                                }
                                // ====================================================================

                                val dialogView = LinearLayout(this@MainActivity).apply {
                                    orientation = LinearLayout.VERTICAL
                                    setPadding(64, 64, 64, 32)
                                }

                                val titleView = TextView(this@MainActivity).apply {
                                    text = item.subjectName
                                    textSize = 22f
                                    setTypeface(null, android.graphics.Typeface.BOLD)
                                    setTextColor(Color.parseColor("#154C79"))
                                    gravity = Gravity.CENTER
                                }

                                // Mô tả chi tiết: Phòng học và thời gian
                                val descView = TextView(this@MainActivity).apply {
                                    text = "Mô Tả của bro : ${item.room}\nThời gian: ${item.startTime}\nNgày: ${item.date}"
                                    textSize = 16f
                                    setTextColor(Color.DKGRAY)
                                    setPadding(0, 24, 0, 0)
                                    gravity = Gravity.CENTER
                                }

                                dialogView.addView(titleView)
                                dialogView.addView(descView)

                                val builder = AlertDialog.Builder(this@MainActivity)
                                builder.setView(dialogView) // Dùng giao diện custom thay vì text mặc định

                                builder.setPositiveButton("Sửa") { _, _ ->
                                    val intent = Intent(this@MainActivity, AddScheduleActivity::class.java).apply {
                                        putExtra("EXTRA_ID", item.id)
                                        putExtra("EXTRA_NAME", item.subjectName)
                                        putExtra("EXTRA_ROOM", item.room)
                                        putExtra("EXTRA_DATE", item.date)
                                        putExtra("EXTRA_TIME", item.startTime)
                                        putExtra("EXTRA_IMPORTANT", item.isImportant)
                                        putExtra("EXTRA_COLOR", item.color)
                                    }
                                    startActivity(intent)
                                }

                                builder.setNegativeButton("Xóa") { _, _ ->
                                    lifecycleScope.launch(Dispatchers.IO) {
                                        AppDatabase.getDatabase(this@MainActivity).scheduleDao().delete(item)
                                        withContext(Dispatchers.Main) { loadDataFromDatabase() }
                                    }
                                }
                                builder.setNeutralButton("Đóng") { dialog, _ -> dialog.dismiss() }
                                val dialog = builder.show()
                                dialog.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(Color.parseColor("#154C79"))
                                dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(Color.parseColor("#D32F2F"))
                                dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setTextColor(Color.GRAY)
                                // =========================================================
                            }
                            targetLayout.addView(itemView)
                        }
                    }
                }
            }
        }
    }
}