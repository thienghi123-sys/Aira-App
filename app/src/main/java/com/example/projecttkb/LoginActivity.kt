package com.example.projecttkb

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class LoginActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login)

        val edtUsername = findViewById<EditText>(R.id.edtLoginUsername)
        val edtPassword = findViewById<EditText>(R.id.edtLoginPassword)
        val btnLoginSubmit = findViewById<Button>(R.id.btnLoginSubmit)
        val btnGoToRegister = findViewById<Button>(R.id.btnGoToRegister)

        btnLoginSubmit.setOnClickListener {
            val user = edtUsername.text.toString().trim()
            val pass = edtPassword.text.toString()

            val prefs = getSharedPreferences("UserAccounts", Context.MODE_PRIVATE)
            val savedPass = prefs.getString("USER_$user", null)

            if (savedPass != null && savedPass == pass) {
                // Đăng nhập đúng
                val appPrefs = getSharedPreferences("AppConfig", Context.MODE_PRIVATE)
                appPrefs.edit().putString("CURRENT_USER", user).apply()
                Toast.makeText(this, "Đăng nhập thành công!", Toast.LENGTH_SHORT).show()
                finish() // Đóng màn hình đăng nhập, quay về Main
            } else {
                Toast.makeText(this, "Sai tài khoản hoặc mật khẩu!", Toast.LENGTH_SHORT).show()
            }
        }

        btnGoToRegister.setOnClickListener {
            startActivity(Intent(this, RegisterActivity::class.java))
            finish()
        }
    }
}