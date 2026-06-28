package com.example.remitrate

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import com.example.remitrate.databinding.ActivityMainBinding
import com.example.remitrate.user.HomeFragment
import com.example.remitrate.user.exchange.ExchangeFragment
import com.example.remitrate.user.mine.ProfileFragment
import com.example.remitrate.user.remit.RemitFragment
import com.example.remitrate.user.trade.RecordsFragment

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private val fragments = mutableMapOf<Int, Fragment>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val isAdmin = intent.getBooleanExtra("isAdmin", false)
        val username = intent.getStringExtra("username") ?: "用户"

        Toast.makeText(this, "欢迎回来，$username", Toast.LENGTH_SHORT).show()

        if (isAdmin) {
            Toast.makeText(this, "管理员模式", Toast.LENGTH_SHORT).show()
        }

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

        binding.bottomNav.selectedItemId = R.id.nav_home
    }

    private fun initFragments() {
        fragments[R.id.nav_home] = HomeFragment()
        fragments[R.id.nav_exchange] = ExchangeFragment()
        fragments[R.id.nav_remit] = RemitFragment()
        fragments[R.id.nav_records] = RecordsFragment()
        fragments[R.id.nav_profile] = ProfileFragment()
    }

    private fun switchFragment(fragment: Fragment) {
        supportFragmentManager.beginTransaction()
            .replace(R.id.container, fragment)
            .commit()
    }

    // 新增：供其他Fragment调用的切换方法
    fun switchToFragment(itemId: Int) {
        val fragment = fragments[itemId]
        if (fragment != null) {
            binding.bottomNav.selectedItemId = itemId
            switchFragment(fragment)
        }
    }
}