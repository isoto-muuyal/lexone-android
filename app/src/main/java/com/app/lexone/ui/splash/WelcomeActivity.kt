package com.app.lexone.ui.splash

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import com.app.lexone.app.BaseActivity
import com.app.lexone.databinding.ActivityWelcomeBinding
import com.app.lexone.ui.account.SignupActivity
import com.app.lexone.ui.account.TaskerSignupActivity
import com.app.lexone.utils.AppUtils
import com.app.lexone.utils.Constants

class WelcomeActivity : BaseActivity() {
    companion object {
        val TAG = WelcomeActivity::class.java.simpleName
    }

    private lateinit var activityBinding: ActivityWelcomeBinding
    lateinit var mContext: Context

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val inflate: ActivityWelcomeBinding = ActivityWelcomeBinding.inflate(layoutInflater)
        activityBinding = inflate;
        setContentView(inflate.root)
        mContext = this
    }

    override fun onNetworkStateChanged(isConnected: Boolean) {
        AppUtils.showNoInternetSnack(
            this@WelcomeActivity,
            activityBinding.parentLay,
            isConnected
        )
    }

    fun onUserClicked(view: View) {
        val intent: Intent = Intent(mContext, SignupActivity::class.java)
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
        intent.putExtra(Constants.TAG_FROM, Constants.TAG_USER)
        startActivity(intent)
    }

    fun onTaskerClicked(view: View) {
        val intent: Intent = Intent(mContext, TaskerSignupActivity::class.java)
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
        intent.putExtra(Constants.TAG_FROM, Constants.TAG_TASKER)
        startActivity(intent)
    }

    fun onDespachoClicked(view: View) {
        val intent = Intent(mContext, com.app.lexone.ui.account.LoginActivity::class.java)
        intent.putExtra(Constants.TAG_FROM, Constants.TAG_DESPACHO)
        startActivity(intent)
    }
}