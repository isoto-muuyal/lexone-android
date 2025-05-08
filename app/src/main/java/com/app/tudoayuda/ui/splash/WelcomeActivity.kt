package com.app.tudoayuda.ui.splash

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import com.app.tudoayuda.app.BaseActivity
import com.app.tudoayuda.databinding.ActivityWelcomeBinding
import com.app.tudoayuda.ui.account.SignupActivity
import com.app.tudoayuda.ui.account.TaskerSignupActivity
import com.app.tudoayuda.utils.AppUtils
import com.app.tudoayuda.utils.Constants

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
}