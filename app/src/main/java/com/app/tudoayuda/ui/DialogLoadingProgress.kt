package com.app.tudoayuda.ui

import android.app.Dialog
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.util.DisplayMetrics
import android.view.*
import androidx.annotation.Nullable
import androidx.core.content.ContextCompat
import androidx.fragment.app.DialogFragment
import com.app.tudoayuda.R


class DialogLoadingProgress : DialogFragment() {

    override fun onCreateDialog(@Nullable savedInstanceState: Bundle?): Dialog {
        val dialog: Dialog = super.onCreateDialog(savedInstanceState)
        dialog.window?.requestFeature(Window.FEATURE_NO_TITLE)
        return dialog
    }

    override fun onStart() {
        super.onStart()
        if (dialog != null) {
            val tempDialog: Dialog = dialog as Dialog
            tempDialog.setCancelable(false)
            val displayMetrics = DisplayMetrics()
            activity!!.windowManager.defaultDisplay.getMetrics(displayMetrics)
            tempDialog.window
                ?.setBackgroundDrawable(
                    ColorDrawable(
                        ContextCompat.getColor(
                            context!!,
                            android.R.color.transparent
                        )
                    )
                )
            tempDialog.window
                ?.setLayout(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
            val window: Window? = tempDialog.window
            if (window != null) {
                val wlp: WindowManager.LayoutParams = window.attributes
                wlp.gravity = Gravity.CENTER
                window.attributes = wlp
            }
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        // Inflate the layout for this fragment
        return inflater.inflate(R.layout.layout_loading, container, false)
    }
}