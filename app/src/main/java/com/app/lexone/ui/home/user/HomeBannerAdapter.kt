package com.app.lexone.ui.home.user

import android.view.ViewGroup
import android.widget.ImageView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.app.lexone.model.HomeBanner
import com.app.lexone.utils.AppLinks

/** Full-width, snapping admin banners at the top of the client home chat. Tap opens the link. */
class HomeBannerAdapter(private val banners: List<HomeBanner>) :
    RecyclerView.Adapter<HomeBannerAdapter.ViewHolder>() {

    class ViewHolder(val image: ImageView) : RecyclerView.ViewHolder(image)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val image = ImageView(parent.context).apply {
            layoutParams = RecyclerView.LayoutParams(parent.width.takeIf { it > 0 } ?: ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT)
            scaleType = ImageView.ScaleType.CENTER_CROP
            val pad = (8 * parent.resources.displayMetrics.density).toInt()
            setPadding(pad * 2, 0, pad * 2, 0)
            clipToOutline = true
        }
        return ViewHolder(image)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val banner = banners[position]
        Glide.with(holder.image.context).load(AppLinks.safeWebUrl(banner.image)).into(holder.image)
        holder.image.setOnClickListener {
            AppLinks.safeWebUrl(banner.url)?.let { AppLinks.open(holder.image.context, it) }
        }
    }

    override fun getItemCount(): Int = banners.size
}
