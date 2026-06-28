package com.app.lexone.ui.splash

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import com.app.lexone.app.BaseActivity
import com.app.lexone.databinding.ActivityRoleSelectionBinding
import com.app.lexone.ui.account.LoginActivity
import com.app.lexone.ui.account.SignupActivity
import com.app.lexone.ui.account.TaskerSignupActivity
import com.app.lexone.utils.Constants

class RoleSelectionActivity : BaseActivity() {

    private lateinit var binding: ActivityRoleSelectionBinding
    lateinit var mContext: Context

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityRoleSelectionBinding.inflate(layoutInflater)
        setContentView(binding.root)
        mContext = this

        initView()
    }

    private fun initView() {
        binding.cardLawyer.setOnClickListener {
            goToLogin(Constants.TAG_TASKER)
        }

        binding.cardOffice.setOnClickListener {
            goToLogin(Constants.TAG_DESPACHO)
        }

        binding.cardClient.setOnClickListener {
            goToLogin(Constants.TAG_USER)
        }

        binding.btnLogin.setOnClickListener {
            goToLogin(Constants.TAG_USER)
        }
    }

    private fun goToLogin(role: String) {
        val intent = Intent(mContext, LoginActivity::class.java)
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
        intent.putExtra(Constants.TAG_FROM, role)
        startActivity(intent)
    }

    private fun goToSignup(role: String) {
        val intent = when (role) {
            Constants.TAG_USER -> Intent(mContext, SignupActivity::class.java)
            Constants.TAG_TASKER -> Intent(mContext, TaskerSignupActivity::class.java)
            Constants.TAG_DESPACHO -> Intent(mContext, TaskerSignupActivity::class.java) // For now use TaskerSignup
            else -> Intent(mContext, SignupActivity::class.java)
        }
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
        intent.putExtra(Constants.TAG_FROM, role)
        startActivity(intent)
    }

    override fun onNetworkStateChanged(isConnected: Boolean) {}
}