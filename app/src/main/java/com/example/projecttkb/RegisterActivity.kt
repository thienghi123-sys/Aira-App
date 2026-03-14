package com.example.projecttkb

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class RegisterActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_register)
        val edtUsername = findViewById<EditText>(R.id.edtRegUsername)
        val edtPassword = findViewById<EditText>(R.id.edtRegPassword)
        val edtConfirm = findViewById<EditText>(R.id.edtRegConfirm)
        val btnRegisterSubmit = findViewById<Button>(R.id.btnRegisterSubmit)
        val btnGoToLogin = findViewById<Button>(R.id.btnGoToLogin)
        btnRegisterSubmit.setOnClickListener {
            val user = edtUsername.text.toString().trim()
            val pass = edtPassword.text.toString()
            val confirm = edtConfirm.text.toString()

            if (user.isEmpty() || pass.isEmpty()) {
                Toast.makeText(this, "Nhập không đủ kìa baby", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (pass != confirm) {
                Toast.makeText(this, "Mật khẩu không giống rồi baby ", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val prefs = getSharedPreferences("UserAccounts", Context.MODE_PRIVATE)
            if (prefs.contains("USER_$user")) {
                Toast.makeText(this, "Tài khoản có rồi tạo cái khác đê ", Toast.LENGTH_SHORT).show()
            } else {
                prefs.edit().putString("USER_$user", pass).apply()
                val appPrefs = getSharedPreferences("AppConfig", Context.MODE_PRIVATE)
                appPrefs.edit().putString("CURRENT_USER", user).apply()
                Toast.makeText(this, "thành công rồi đấy ", Toast.LENGTH_SHORT).show()
                val intent = Intent(this, MainActivity::class.java)
                intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP
                startActivity(intent)
                finish()
            }
        }

        btnGoToLogin.setOnClickListener {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
        }
    }
}