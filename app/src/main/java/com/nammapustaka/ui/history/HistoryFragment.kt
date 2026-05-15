package com.nammapustaka.ui.history

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.fragment.app.viewModels
import androidx.recyclerview.widget.LinearLayoutManager
import com.nammapustaka.adapter.HistoryAdapter
import com.nammapustaka.databinding.FragmentHistoryBinding
import com.nammapustaka.ui.auth.AuthViewModel
import com.nammapustaka.ui.auth.AuthViewModelFactory
import com.nammapustaka.utils.Constants
import com.nammapustaka.viewmodel.LibraryViewModel
import com.nammapustaka.viewmodel.LibraryViewModelFactory

class HistoryFragment : Fragment() {

    private var _binding: FragmentHistoryBinding? = null
    private val binding get() = _binding!!

    private val viewModel: LibraryViewModel by viewModels {
        LibraryViewModelFactory(requireActivity().application)
    }

    private val authViewModel: AuthViewModel by activityViewModels {
        AuthViewModelFactory((requireActivity().application as com.nammapustaka.NammaPustakaApp).userRepository)
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentHistoryBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val historyAdapter = HistoryAdapter()
        binding.rvHistory.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = historyAdapter
        }

        authViewModel.userData.observe(viewLifecycleOwner) { user ->
            if (user == null) return@observe
            
            val isStudent = user.role.equals(Constants.ROLE_STUDENT, ignoreCase = true)
            
            if (isStudent) {
                viewModel.getMyHistory(user.uid).observe(viewLifecycleOwner) { transactions ->
                    updateUI(transactions, historyAdapter)
                }
            } else {
                viewModel.allTransactions.observe(viewLifecycleOwner) { transactions ->
                    updateUI(transactions, historyAdapter)
                }
            }
        }
    }

    private fun updateUI(transactions: List<com.nammapustaka.data.model.Transaction>?, adapter: HistoryAdapter) {
        if (transactions.isNullOrEmpty()) {
            binding.emptyState.visibility = View.VISIBLE
            binding.rvHistory.visibility = View.GONE
        } else {
            binding.emptyState.visibility = View.GONE
            binding.rvHistory.visibility = View.VISIBLE
            adapter.submitList(transactions)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
