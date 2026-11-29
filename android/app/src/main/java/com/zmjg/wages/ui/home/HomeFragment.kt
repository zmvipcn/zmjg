package com.zmjg.wages.ui.home

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import com.zmjg.wages.R
import com.zmjg.wages.data.dao.ProjectDao
import com.zmjg.wages.data.manager.SessionManager
import com.zmjg.wages.ui.project.ProjectDetailActivity
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class HomeFragment : Fragment() {
    
    @Inject
    lateinit var projectDao: ProjectDao
    
    @Inject
    lateinit var sessionManager: SessionManager
    
    private lateinit var swipeRefresh: SwipeRefreshLayout
    private lateinit var recyclerView: RecyclerView
    
    private lateinit var adapter: ProjectAdapter
    
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_home, container, false)
    }
    
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        initViews(view)
        setupRecyclerView()
        loadActiveProjects()
        
        swipeRefresh.setOnRefreshListener {
            lifecycleScope.launch { loadActiveProjects() }
            swipeRefresh.isRefreshing = false
        }
    }
    
    private fun initViews(view: View) {
        swipeRefresh = view.findViewById(R.id.swipe_refresh)
        recyclerView = view.findViewById(R.id.recycler_projects)
    }
    
    private fun setupRecyclerView() {
        adapter = ProjectAdapter { project ->
            val intent = Intent(requireContext(), ProjectDetailActivity::class.java).apply {
                putExtra("PROJECT_ID", project.id)
            }
            startActivity(intent)
        }
        
        recyclerView.apply {
            layoutManager = LinearLayoutManager(context)
            this@HomeFragment.adapter.submitList(emptyList())
        }
    }
    
    private fun loadActiveProjects() {
        val userId = sessionManager.userId.toString()
        
        lifecycleScope.launch {
            try {
                val projects = projectDao.getActiveByUser(userId).firstOrNull() ?: emptyList()
                adapter.submitList(projects)
                
                if (projects.isEmpty()) {
                    // TODO: Show empty state or create button
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }
}
