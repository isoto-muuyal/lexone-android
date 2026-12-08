package com.app.lexone.ui.home.tasker.crm

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.app.lexone.R
import com.app.lexone.databinding.ItemCrmHeaderBinding
import com.app.lexone.databinding.ItemCrmRowBinding
import java.text.DateFormat
import java.text.ParseException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/** Rows shown by the CRM lists: day/section headers and two-line items with a status badge. */
sealed class CrmRow {
    data class Header(val text: String) : CrmRow()
    data class Item(
        val title: String,
        val subtitle: String = "",
        val detail: String = "",
        val status: String = "",
        val muted: Boolean = false,
        val onClick: (() -> Unit)? = null
    ) : CrmRow()
}

class CrmRowAdapter(private var rows: List<CrmRow> = emptyList()) :
    RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    private class HeaderHolder(val binding: ItemCrmHeaderBinding) : RecyclerView.ViewHolder(binding.root)
    private class ItemHolder(val binding: ItemCrmRowBinding) : RecyclerView.ViewHolder(binding.root)

    fun submit(newRows: List<CrmRow>) {
        rows = newRows
        notifyDataSetChanged()
    }

    override fun getItemViewType(position: Int): Int = if (rows[position] is CrmRow.Header) 0 else 1

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return if (viewType == 0) HeaderHolder(ItemCrmHeaderBinding.inflate(inflater, parent, false))
        else ItemHolder(ItemCrmRowBinding.inflate(inflater, parent, false))
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        when (val row = rows[position]) {
            is CrmRow.Header -> (holder as HeaderHolder).binding.txtHeader.text = row.text
            is CrmRow.Item -> {
                val b = (holder as ItemHolder).binding
                val context = b.root.context
                b.txtTitle.text = row.title
                b.txtSubtitle.text = row.subtitle
                b.txtSubtitle.visibility = if (row.subtitle.isEmpty()) View.GONE else View.VISIBLE
                b.txtDetail.text = row.detail
                b.txtDetail.visibility = if (row.detail.isEmpty()) View.GONE else View.VISIBLE
                b.txtStatus.text = row.status
                b.txtStatus.visibility = if (row.status.isEmpty()) View.GONE else View.VISIBLE
                val color = ContextCompat.getColor(context, if (row.muted) R.color.colorSecondaryText else R.color.colorAccent)
                b.txtStatus.setTextColor(color)
                b.statusBar.setBackgroundColor(color)
                b.root.isClickable = row.onClick != null
                b.root.setOnClickListener(row.onClick?.let { action -> View.OnClickListener { action() } })
            }
        }
    }

    override fun getItemCount(): Int = rows.size
}

object CrmDates {
    private val isoFormats = listOf("yyyy-MM-dd'T'HH:mm:ss.SSSX", "yyyy-MM-dd'T'HH:mm:ssX")

    fun parse(value: String?): Date? {
        if (value.isNullOrEmpty()) return null
        for (pattern in isoFormats) {
            try {
                val format = SimpleDateFormat(pattern, Locale.US)
                format.timeZone = TimeZone.getTimeZone("UTC")
                return format.parse(value)
            } catch (e: ParseException) {
                // try the next pattern
            }
        }
        return null
    }

    fun toIso(date: Date): String {
        val format = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US)
        format.timeZone = TimeZone.getTimeZone("UTC")
        return format.format(date)
    }

    fun dateTime(value: String?): String {
        val date = parse(value) ?: return ""
        return DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(date)
    }

    fun date(value: String?): String {
        val date = parse(value) ?: return ""
        return DateFormat.getDateInstance(DateFormat.MEDIUM).format(date)
    }

    fun time(date: Date): String = DateFormat.getTimeInstance(DateFormat.SHORT).format(date)

    fun dayKey(date: Date): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(date)

    fun dayTitle(date: Date): String =
        SimpleDateFormat("EEEE d MMMM", Locale.getDefault()).format(date).replaceFirstChar { it.uppercase() }

    fun caseStatus(context: Context, status: String?): String = context.getString(
        when (status) {
            "completed" -> R.string.crm_case_completed
            "settled" -> R.string.crm_case_settled
            "pending" -> R.string.crm_case_pending
            "accepted" -> R.string.crm_case_accepted
            else -> R.string.crm_case_started
        }
    )
}
