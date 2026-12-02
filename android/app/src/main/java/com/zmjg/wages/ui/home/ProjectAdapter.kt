package com.zmjg.wages.ui.home

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.zmjg.wages.R
import com.zmjg.wages.data.model.ProjectEntity

enum class QuickAction {
    DAY,
    OVERTIME_1,
    OVERTIME_HALF,
    COPY_PREVIOUS
}

class ProjectAdapter(
    private val onItemClick: (ProjectEntity) -> Unit,
    private val onQuickAction: (ProjectEntity, QuickAction) -> Unit
) : ListAdapter<ProjectEntity, ProjectAdapter.ViewHolder>(ProjectDiffCallback()) {

    private val monthWageVisible = mutableMapOf<Int, Boolean>()
    private val totalWageVisible = mutableMapOf<Int, Boolean>()
    private val unsyncedIds = mutableSetOf<Int>()
    private var defaultWageVisible = false

    fun setDefaultWageVisible(visible: Boolean) {
        if (defaultWageVisible == visible) return
        defaultWageVisible = visible
        notifyDataSetChanged()
    }

    fun setUnsynced(ids: Set<Int>) {
        unsyncedIds.clear()
        unsyncedIds.addAll(ids)
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_project_card, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val project = getItem(position)
        val showMonthWage = monthWageVisible[project.id] ?: defaultWageVisible
        val showTotalWage = totalWageVisible[project.id] ?: defaultWageVisible

        holder.bind(project, showMonthWage, showTotalWage)

        holder.itemView.setOnClickListener { onItemClick(project) }
        holder.btnEdit.setOnClickListener { onItemClick(project) }
        holder.tvMonthWage.setOnClickListener {
            monthWageVisible[project.id] = !(monthWageVisible[project.id] ?: defaultWageVisible)
            notifyItemChanged(position)
        }
        holder.ivMonthWage.setOnClickListener {
            monthWageVisible[project.id] = !(monthWageVisible[project.id] ?: defaultWageVisible)
            notifyItemChanged(position)
        }
        holder.tvTotalWage.setOnClickListener {
            totalWageVisible[project.id] = !(totalWageVisible[project.id] ?: defaultWageVisible)
            notifyItemChanged(position)
        }
        holder.ivTotalWage.setOnClickListener {
            totalWageVisible[project.id] = !(totalWageVisible[project.id] ?: defaultWageVisible)
            notifyItemChanged(position)
        }
        holder.btnOt1.setOnClickListener { onQuickAction(project, QuickAction.OVERTIME_1) }
        holder.btnOt05.setOnClickListener { onQuickAction(project, QuickAction.OVERTIME_HALF) }
        holder.btnDay.setOnClickListener { onQuickAction(project, QuickAction.DAY) }
        holder.btnCopy.setOnClickListener { onQuickAction(project, QuickAction.COPY_PREVIOUS) }
    }

    inner class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val tvName: TextView = itemView.findViewById(R.id.tv_project_name)
        val ivUnsynced: View = itemView.findViewById(R.id.iv_unsynced)
        val ivDefault: ImageView = itemView.findViewById(R.id.iv_default_badge)
        val btnEdit: Button = itemView.findViewById(R.id.btn_edit)
        val tvToday: TextView = itemView.findViewById(R.id.tv_today)
        val tvYesterday: TextView = itemView.findViewById(R.id.tv_yesterday)
        val tvMonth: TextView = itemView.findViewById(R.id.tv_month)
        val tvTotal: TextView = itemView.findViewById(R.id.tv_total)
        val tvMonthWage: TextView = itemView.findViewById(R.id.tv_month_wage)
        val tvTotalWage: TextView = itemView.findViewById(R.id.tv_total_wage)
        val ivMonthWage: ImageView = itemView.findViewById(R.id.iv_month_wage)
        val ivTotalWage: ImageView = itemView.findViewById(R.id.iv_total_wage)
        val btnOt1: Button = itemView.findViewById(R.id.btn_ot1)
        val btnOt05: Button = itemView.findViewById(R.id.btn_ot05)
        val btnDay: Button = itemView.findViewById(R.id.btn_day)
        val btnCopy: Button = itemView.findViewById(R.id.btn_copy)

        fun bind(project: ProjectEntity, showMonthWage: Boolean, showTotalWage: Boolean) {
            tvName.text = project.name
            ivUnsynced.visibility = if (unsyncedIds.contains(project.id)) View.VISIBLE else View.GONE
            ivDefault.visibility = if (project.is_default) View.VISIBLE else View.GONE

            tvToday.text = "今日上班 ${formatDays(project.today_display)} 天　加班 ${formatHours(project.today_overtime)} 小时"
            tvYesterday.text = "昨日上班 ${formatDays(project.yesterday_display)} 天　加班 ${formatHours(project.yesterday_overtime)} 小时"
            tvMonth.text = "本月累计上班 ${formatDays(project.current_month_days)} 天　加班 ${formatHours(project.current_month_overtime)} 小时"
            tvTotal.text = "项目累计上班 ${formatDays(project.total_days.toDouble())} 天　加班 ${formatHours(project.total_overtime)} 小时"

            tvMonthWage.text = if (showMonthWage) {
                "本月总工资：¥${formatMoney(project.calculateMonthWage())}"
            } else {
                "本月总工资：***"
            }
            tvTotalWage.text = if (showTotalWage) {
                "项目总工资：¥${formatMoney(project.calculateTotalWage())}"
            } else {
                "项目总工资：***"
            }
            ivMonthWage.setImageResource(
                if (showMonthWage) R.drawable.ic_visibility else R.drawable.ic_visibility_off
            )
            ivTotalWage.setImageResource(
                if (showTotalWage) R.drawable.ic_visibility else R.drawable.ic_visibility_off
            )

            btnCopy.text = copyButtonText(project)
        }

        private fun copyButtonText(project: ProjectEntity): String {
            val days = project.yesterday_display
            val hours = project.yesterday_overtime
            if (days <= 0.0 && hours <= 0f) return "一键记工（前日无记录）"
            val parts = mutableListOf<String>()
            if (days > 0.0) parts.add("${formatDays(days)}天")
            if (hours > 0f) parts.add("加班${formatHours(hours)}h")
            return "一键记工（${parts.joinToString("+")}）"
        }
    }

    private fun formatDays(days: Double): String = when {
        days == 0.0 -> "0"
        days % 1.0 == 0.0 -> days.toInt().toString()
        else -> String.format("%.1f", days)
    }

    private fun formatHours(hours: Float): String = String.format("%.1f", hours)

    private fun formatMoney(amount: Double): String = String.format("%.2f", amount)

    class ProjectDiffCallback : DiffUtil.ItemCallback<ProjectEntity>() {
        override fun areItemsTheSame(oldItem: ProjectEntity, newItem: ProjectEntity): Boolean {
            return oldItem.id == newItem.id
        }

        override fun areContentsTheSame(oldItem: ProjectEntity, newItem: ProjectEntity): Boolean {
            return oldItem == newItem
        }
    }
}