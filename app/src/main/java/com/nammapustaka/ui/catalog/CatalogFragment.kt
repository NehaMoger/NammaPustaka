package com.nammapustaka.ui.catalog

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.widget.addTextChangedListener
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.GridLayoutManager
import com.google.android.material.chip.Chip
import com.nammapustaka.R
import com.nammapustaka.adapter.BookAdapter
import com.nammapustaka.databinding.FragmentCatalogBinding
import com.nammapustaka.viewmodel.LibraryViewModel
import com.nammapustaka.viewmodel.LibraryViewModelFactory

class CatalogFragment : Fragment() {
    private var _binding: FragmentCatalogBinding? = null
    private val binding get() = _binding!!
    
    private val viewModel: LibraryViewModel by viewModels { 
        LibraryViewModelFactory(requireActivity().application) 
    }
    
    private lateinit var adapter: BookAdapter

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentCatalogBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupRecyclerView()
        setupFilters()
        
        binding.swipeRefresh.setOnRefreshListener {
            viewModel.refreshBooks()
        }

        observeViewModel()
    }

    private fun setupRecyclerView() {
        adapter = BookAdapter { book ->
            val bundle = Bundle().apply { putString("bookId", book.id.toString()) }
            try {
                findNavController().navigate(R.id.action_booksFragment_to_bookDetailFragment, bundle)
            } catch (e: Exception) {
                findNavController().navigate(R.id.action_homeFragment_to_bookDetailFragment, bundle)
            }
        }
        
        binding.recyclerBooks.apply {
            layoutManager = GridLayoutManager(requireContext(), 2)
            adapter = this@CatalogFragment.adapter
        }
    }

    private fun setupFilters() {
        binding.searchView.editText.addTextChangedListener { text ->
            val query = text.toString()
            viewModel.setSearch(query)
            if (binding.searchView.isShowing) {
                binding.searchBar.setText(query)
            }
        }

        binding.searchView.editText.setOnEditorActionListener { _, _, _ ->
            binding.searchView.hide()
            false
        }
        
        binding.searchView.setupWithSearchBar(binding.searchBar)

        val categories = listOf("All", "Story", "Science", "History", "Literature", "Biography", "Personality")
        binding.chipGroupCategory.removeAllViews()
        categories.forEach { category ->
            val chip = Chip(requireContext()).apply {
                text = category
                isCheckable = true
                isChecked = category == "All"
                setOnClickListener {
                    viewModel.setCategory(category)
                }
            }
            binding.chipGroupCategory.addView(chip)
        }
    }

    private fun observeViewModel() {
        viewModel.filteredCatalogItems.observe(viewLifecycleOwner) { items ->
            adapter.submitList(items)
            binding.tvEmpty.visibility = if (items.isEmpty()) View.VISIBLE else View.GONE
            binding.swipeRefresh.isRefreshing = false
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
