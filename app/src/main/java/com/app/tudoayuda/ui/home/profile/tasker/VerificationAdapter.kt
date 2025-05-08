package com.app.tudoayuda.ui.home.profile.tasker

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.app.tudoayuda.R
import com.app.tudoayuda.databinding.ItemUploadVerificationBinding
import com.app.tudoayuda.helper.callback.OnItemClicked
import com.app.tudoayuda.model.FilesResponse
import com.app.tudoayuda.utils.Constants
import com.app.tudoayuda.utils.FileUriUtils
import com.app.tudoayuda.utils.StorageUtils

class VerificationAdapter internal constructor(
    private val activity: AppCompatActivity,
    private val itemList: MutableList<FilesResponse.Items>,
    private val itemListener: OnItemClicked,
    private val from: String
) :
    RecyclerView.Adapter<VerificationAdapter.VerificationViewHolder>() {
    companion object {
        val TAG: String = VerificationAdapter::class.java.simpleName
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VerificationViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(
            R.layout.item_upload_verification, parent, false
        )
        return VerificationViewHolder(view)
    }

    override fun onBindViewHolder(holder: VerificationViewHolder, position: Int) {
        val item: FilesResponse.Items = itemList[position]
        holder.binding.progressBar.max = 100
        holder.binding.txtFileName.text = item.itemName
        if (FileUriUtils.getFileExtension(item.itemName).equals(StorageUtils.EXT_TYPE_PDF)) {
            holder.binding.iconDocument.setImageDrawable(
                ContextCompat.getDrawable(
                    activity,
                    R.drawable.pdf
                )
            )
        } else {
            holder.binding.iconDocument.setImageDrawable(
                ContextCompat.getDrawable(
                    activity,
                    R.drawable.image
                )
            )
        }

        holder.binding.itemLay.setOnClickListener(View.OnClickListener {
//            holder.binding.btnDownload.performClick()
        })
        holder.binding.btnDownload.setOnClickListener(View.OnClickListener {
            itemListener.onItemClicked(itemList[position], Constants.TAG_DOWNLOAD, position)
        })
        holder.binding.iconDocument.setOnClickListener(View.OnClickListener {
//            holder.binding.btnDownload.performClick()
        })

        holder.binding.btnRemove.setOnClickListener(View.OnClickListener {
            itemListener.onItemClicked(itemList[position], Constants.TAG_REMOVE, position)
        })
        if (item.progress == null) {
            holder.binding.progressBar.progress = 100
            if (from == Constants.TAG_SIGNUP) {
                holder.binding.btnDownload.visibility = View.GONE
            } else {
                holder.binding.btnDownload.visibility = View.VISIBLE
            }
            holder.binding.btnRemove.visibility = View.VISIBLE
        } else {
            try {
                if (item.progress!! == 100) {
                    if (from == Constants.TAG_SIGNUP) {
                        holder.binding.btnDownload.visibility = View.GONE
                    } else {
                        holder.binding.btnDownload.visibility = View.VISIBLE
                    }
                    holder.binding.btnRemove.visibility = View.VISIBLE
                    holder.binding.progressBar.progress = 100
                } else {
                    holder.binding.btnDownload.visibility = View.GONE
                    holder.binding.btnRemove.visibility = View.GONE
                    holder.binding.progressBar.progress = item.progress!!
                }
            } catch (e: Exception) {
                e.printStackTrace()
                holder.binding.btnDownload.visibility = View.GONE
                holder.binding.btnRemove.visibility = View.GONE
                holder.binding.progressBar.progress = 0
            }
        }
    }

    override fun getItemCount(): Int {
        return itemList.size
    }

    inner class VerificationViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val binding = ItemUploadVerificationBinding.bind(itemView)
    }

}