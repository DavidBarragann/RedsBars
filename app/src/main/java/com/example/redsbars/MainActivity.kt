package com.example.redsbars

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import com.example.redsbars.databinding.ActivityMainBinding
import com.example.redsbars.ui.ClientesFragment
import com.example.redsbars.ui.HomeFragment
import com.example.redsbars.ui.PaymentsFragment
import com.google.android.material.navigation.NavigationView

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupNavigation()
    }
    private fun openFragment(fragment: Fragment) {
        supportFragmentManager
            .beginTransaction()
            .replace(R.id.fragmentContainer, fragment)
            .commit()
    }


    private fun setupNavigation() {

        // Default
        binding.navigationView.setCheckedItem(R.id.nav_home)
        openFragment(HomeFragment())
        binding.navigationView.setNavigationItemSelectedListener { item ->
            item.isChecked = true

            when (item.itemId) {
                R.id.nav_home -> openFragment(HomeFragment())
                R.id.nav_users -> openFragment(fragment=ClientesFragment())
                R.id.nav_payments -> openFragment(fragment= PaymentsFragment())
            }
            true
        }
    }

}
