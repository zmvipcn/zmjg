package com.zmjg.wages.ui.home

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.zmjg.wages.R
import com.zmjg.wages.data.model.ProjectEntity

class ProjectAdapter(
    private val onItemClick: (ProjectEntity) -> Unit
) : ListAdapter<ProjectEntity, ProjectAdapter.ViewHolder>(ProjectDiffCallback()) {
    
    private val wageVisibility = mutableMapOf<Int, Boolean>() // projectId -> visible
    
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_project_card, parent, false)
        return ViewHolder(view)
    }
    
    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val project = getItem(position)
        val showWage = wageVisibility[project.id] ?: false
        
        holder.bind(project, showWage)
        
        holder.ivToggleWage.setOnClickListener {
            val newState = !showWage
            wageVisibility[project.id] = newState
            notifyItemChanged(position)
        }
        
        holder.rootView.setOnClickListener {
            onItemClick(project)
        }
    }
    
    inner class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val rootView: View = itemView
        val tvName: TextView = itemView.findViewById(R.id.tv_project_name)
        val tvStatus: TextView = itemView.findViewById(R.id.tv_status)
        val tvTodayDays: TextView = itemView.findViewById(R.id.tv_today_days)
        val tvMonthStat: TextView = itemView.findViewById(R.id.tv_month_stat)
        val tvWageDetail: TextView = itemView.findViewById(R.id.tv_wage_detail)
        val ivToggleWage: ImageButton = itemView.findViewById(R.id.iv_toggle_wage)
        private val layoutWage: View = itemView.findViewById(R.id.layout_wage_info)
        private val ivDefault: View = itemView.findViewById(R.id.iv_default_badge)
        
        fun bind(project: ProjectEntity, showWage: Boolean) {
            tvName.text = project.name
            ivDefault.visibility = if (project.is_default) View.VISIBLE else View.GONE
            ivToggleWage.setImageResource(if (showWage) android.R.drawable.ic_menu_sort_by_size else android.R.drawable.ic_lock_idle_locked)
            layoutWage.visibility = if (showWage) View.VISIBLE else View.GONE
            
            tvStatus.text = "${ProjectEntity.byStatus(project.status)}"
            
            tvTodayDays.text = "今日：${formatWorkDays(project.today_daily)}"
            
            tvMonthStat.text = "本月：${formatWorkDays(project.current_month_days)}天 • 加班 ${String.format("%.1f", project.current_month_overtime)}h"
            
            tvWageDetail.text = buildString {
                append("日薪：¥${String.format("%.2f", project.daily_wage)}")
                appendLine()
                append("加班系数：x${project.overtime_coefficient}")
                appendLine()
                append("本月预估：¥${String.format("%.2f", project.calculateMonthWage())}")
                appendLine()
                append("累计收入：¥${String.format("%.2f", project.calculateTotalWage())}")
            }
        }
    }
    
    private fun formatWorkDays(days: Double): String = when {
        days == 0.0 -> "0 天"
        days % 1 == 0L -> "${days.toInt()}天"
        else -> String.format("%.1f 天", days)
    }
    
    class ProjectDiffCallback : DiffUtil.ItemCallback<ProjectEntity>() {
        override fun areItemsTheSame(oldItem: ProjectEntity, newItem: ProjectEntity): Boolean {
            return oldItem.id == newItem.id
        }
        
        override fun areContentsTheSame(oldItem: ProjectEntity, newItem: ProjectEntity): Boolean {
            return oldItem == newItem
        }
    }
}
