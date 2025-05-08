package com.app.tudoayuda.helper

import android.annotation.SuppressLint
import android.app.Dialog
import android.content.Context
import android.widget.TextView
import android.widget.CheckBox
import android.content.SharedPreferences
import android.os.Bundle
import android.util.DisplayMetrics
import android.graphics.drawable.ColorDrawable
import android.view.*
import android.widget.ImageView
import androidx.appcompat.widget.AppCompatTextView
import androidx.fragment.app.DialogFragment
import com.app.tudoayuda.R

class DialogOverLayPermission : DialogFragment() {
    private val txtTitle: AppCompatTextView? = null
    private val dimenImage: ImageView? = null
    private var txtDescription: AppCompatTextView? = null
    private var btnAllow: TextView? = null
    private var btnDeny: TextView? = null
    private var btnDontAsk: CheckBox? = null
    private lateinit var mContext: Context
    private var callBack: com.app.tudoayuda.helper.OkCallback? = null
    var preferences: SharedPreferences? = null
    var editor: SharedPreferences.Editor? = null
    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val dialog = super.onCreateDialog(savedInstanceState)
        dialog.window!!.requestFeature(Window.FEATURE_NO_TITLE)
        return dialog
    }

    @SuppressLint("UseRequireInsteadOfGet")
    override fun onStart() {
        super.onStart()
        val dialog = dialog
        if (dialog != null) {
            val displayMetrics = DisplayMetrics()
            activity!!.windowManager.defaultDisplay.getMetrics(displayMetrics)
            dialog.window!!.setBackgroundDrawable(ColorDrawable(resources.getColor(R.color.transparent)))
            dialog.window!!.setLayout(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            val window = dialog.window
            val wlp = window!!.attributes
            wlp.gravity = Gravity.CENTER
            // wlp.flags &= ~WindowManager.LayoutParams.FLAG_DIM_BEHIND;
            window.attributes = wlp
        }
    }

    @SuppressLint("UseRequireInsteadOfGet")
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val itemView: View = inflater.inflate(R.layout.dialog_overlay_permission, container, false)
        preferences = context!!.getSharedPreferences("SavedPref", Context.MODE_PRIVATE)
        editor = preferences!!.edit()
        findViews(itemView)
        btnDontAsk!!.setOnCheckedChangeListener { compoundButton, isChecked ->
            if (isChecked) {
//                    btnAllow.setBackground(context.getDrawable(R.drawable.btn_bg_white));
                btnAllow!!.setTextColor(context!!.resources.getColor(R.color.colorPrimary))
                btnAllow!!.isEnabled = false
            } else {
//                    btnAllow.setBackground(context.getDrawable(R.drawable.btn_bg_primary));
                btnAllow!!.setTextColor(context!!.resources.getColor(R.color.colorPrimary))
                btnAllow!!.isEnabled = true
            }
        }
        return itemView
    }

    private fun findViews(itemView: View) {
        /*  txtTitle = (AppCompatTextView) itemView.findViewById(R.id.txtTitle);
        dimenImage = (ImageView) itemView.findViewById(R.id.dimenImage);*/
        txtDescription = itemView.findViewById<View>(R.id.txtDescription) as AppCompatTextView
        btnAllow = itemView.findViewById<View>(R.id.btnAllow) as TextView
        btnDeny = itemView.findViewById<View>(R.id.btnDeny) as TextView
        btnDontAsk = itemView.findViewById<View>(R.id.btnDontAsk) as CheckBox
        btnAllow!!.setOnClickListener { callBack!!.onOkClicked(true) }
        btnDeny!!.setOnClickListener {
            editor!!.putBoolean("popup_window_permission", false)
            editor!!.apply()
            callBack!!.onOkClicked(false)
        }
    }

    fun setContext(context: Context?) {
        this.context = context
    }

    fun setCallBack(callBack: com.app.tudoayuda.helper.OkCallback?) {
        this.callBack = callBack
    }

    companion object {
        private val TAG = DialogOverLayPermission::class.java.simpleName
    }
}