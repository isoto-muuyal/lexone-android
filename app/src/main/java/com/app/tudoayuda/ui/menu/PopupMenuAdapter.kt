package com.app.tudoayuda.ui.menu

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.app.tudoayuda.R
import com.app.tudoayuda.databinding.ItemPopupMenuBinding
import com.app.tudoayuda.helper.callback.OnClicked

class PopupMenuAdapter(val context: Context, val itemListener: OnClicked) :
    RecyclerView.Adapter<PopupMenuAdapter.MyViewHolder>() {

    var menuList: List<String> = mutableListOf()

    private var selectedItem: Int = -1

    fun addMenuValues(filers: List<String>) {
        menuList = filers.toMutableList()
        notifyDataSetChanged()
    }

    fun selectedItem(position: Int) {
        selectedItem = position
        notifyItemChanged(position)
    }

    override fun onBindViewHolder(holder: MyViewHolder, position: Int) {
        val item = menuList[position]
        holder.binding.txtTitle.text = item
    }

    override fun onCreateViewHolder(p0: ViewGroup, p1: Int): MyViewHolder {
        val view = LayoutInflater.from(p0.context).inflate(R.layout.item_popup_menu, p0, false)
        return MyViewHolder(view)
    }

    override fun getItemCount(): Int {
        return menuList.size
    }

    inner class MyViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val binding = ItemPopupMenuBinding.bind(itemView)

        init {
            setClickListener(binding.itemLay)
        }

        private fun setClickListener(view: View) {
            view.setOnClickListener {
                itemListener.onItemClicked(menuList[adapterPosition])
            }
        }
    }

}