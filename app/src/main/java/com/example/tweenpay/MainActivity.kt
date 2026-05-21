package com.example.tweenpay

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.navigation.fragment.NavHostFragment
import androidx.navigation.ui.NavigationUI
import com.google.android.material.bottomnavigation.BottomNavigationView

class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val navHostFragment = supportFragmentManager.findFragmentById(R.id.nav_host_fragment) as NavHostFragment
        val navController = navHostFragment.navController
        val bottomNavigationView = findViewById<BottomNavigationView>(R.id.bottom_navigation)

        NavigationUI.setupWithNavController(bottomNavigationView, navController)
    }

    override fun onStart() {
        super.onStart()

        // Check authentication status using SharedPreferences
        val sharedPreferences = getSharedPreferences("TweenPayPrefs", MODE_PRIVATE)
        val isAuthenticated = sharedPreferences.getBoolean("isAuthenticated", false)

        if (!isAuthenticated) {
            val intent = Intent(this, AppLockActivity::class.java)
            startActivity(intent)
            finish()
        }
    }
}
