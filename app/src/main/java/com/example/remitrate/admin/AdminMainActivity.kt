package com.example.remitrate.admin

import android.content.Intent
import android.os.Bundle
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import com.example.remitrate.R
import com.example.remitrate.databinding.ActivityAdminMainBinding

class AdminMainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAdminMainBinding
    private val fragments = mutableMapOf<Int, Fragment>()
    private var username = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAdminMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        username = intent.getStringExtra("username") ?: "管理员"

        initFragments()

        binding.bottomNav.setOnItemSelectedListener { menuItem ->
            val fragment = fragments[menuItem.itemId]
            if (fragment != null) {
                switchFragment(fragment)
                true
            } else {
                false
            }
        }

        binding.bottomNav.selectedItemId = R.id.nav_admin_home
    }

    private fun initFragments() {
        fragments[R.id.nav_admin_home] = AdminHomeFragment()
        fragments[R.id.nav_admin_users] = AdminUserFragment()
        fragments[R.id.nav_admin_rates] = AdminRateFragment()
        fragments[R.id.nav_admin_transactions] = AdminTransactionFragment()
        fragments[R.id.nav_admin_notifications] = AdminNotificationFragment()
    }

    private fun switchFragment(fragment: Fragment) {
        supportFragmentManager.beginTransaction()
            .replace(R.id.container, fragment)
            .commit()
    }

    fun switchToFragment(itemId: Int) {
        val fragment = fragments[itemId]
        if (fragment != null) {
            binding.bottomNav.selectedItemId = itemId
            switchFragment(fragment)
        }
    }
}