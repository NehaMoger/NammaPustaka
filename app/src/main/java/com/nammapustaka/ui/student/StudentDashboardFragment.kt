package com.nammapustaka.ui.student

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.animation.AnimationUtils
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import com.nammapustaka.R
import com.nammapustaka.databinding.FragmentStudentDashboardBinding
import com.nammapustaka.viewmodel.LibraryViewModel
import com.nammapustaka.viewmodel.LibraryViewModelFactory
import androidx.recyclerview.widget.LinearLayoutManager
import com.nammapustaka.adapter.BookAdapter
import com.nammapustaka.adapter.TransactionAdapter
import com.nammapustaka.ui.auth.AuthViewModel
import com.nammapustaka.ui.auth.AuthViewModelFactory
import java.util.Calendar

class StudentDashboardFragment : Fragment() {
    private var _binding: FragmentStudentDashboardBinding? = null
    private val binding get() = _binding!!
    
    private val viewModel: LibraryViewModel by viewModels {
        LibraryViewModelFactory(requireActivity().application)
    }

    private val authViewModel: AuthViewModel by activityViewModels {
        AuthViewModelFactory((requireActivity().application as com.nammapustaka.NammaPustakaApp).userRepository)
    }
    
    private lateinit var bookAdapter: BookAdapter
    private lateinit var recentAdapter: TransactionAdapter

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentStudentDashboardBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupRecyclerViews()
        setupClickListeners()
        setupSwipeRefresh()
        setupAnimations()
        updateMotivationalMessage()
        observeViewModel()
    }

    private fun setupRecyclerViews() {
        bookAdapter = BookAdapter { book ->
            val bundle = Bundle().apply { putString("bookId", book.id.toString()) }
            findNavController().navigate(R.id.action_homeFragment_to_bookDetailFragment, bundle)
        }
        binding.rvBooks.apply {
            adapter = bookAdapter
            setHasFixedSize(true)
        }

        recentAdapter = TransactionAdapter { /* No action on dashboard recent items */ }
        binding.rvRecent.apply {
            layoutManager = LinearLayoutManager(context)
            adapter = recentAdapter
        }
    }

    private fun setupClickListeners() {
        binding.btnScanQr.setOnClickListener {
            findNavController().navigate(R.id.action_homeFragment_to_qrScannerFragment)
        }
        
        binding.fabScan.setOnClickListener {
            findNavController().navigate(R.id.action_homeFragment_to_qrScannerFragment)
        }

        binding.cardBorrowed.setOnClickListener {
            findNavController().navigate(R.id.action_homeFragment_to_borrowFragment)
        }

        binding.cardHistory.setOnClickListener {
            findNavController().navigate(R.id.historyFragment)
        }

        binding.cardLeaderboard.setOnClickListener {
            findNavController().navigate(R.id.leaderboardFragment)
        }

        binding.cardProfile.setOnClickListener {
            findNavController().navigate(R.id.profileFragment)
        }

        binding.btnViewAll.setOnClickListener {
            findNavController().navigate(R.id.booksFragment)
        }

        binding.btnNotifications.setOnClickListener {
            // Future notifications implementation
        }
    }

    private fun setupSwipeRefresh() {
        binding.swipeRefresh.setOnRefreshListener {
            // Refresh data from repository if needed, for now just hide after delay
            binding.swipeRefresh.postDelayed({
                binding.swipeRefresh.isRefreshing = false
                updateMotivationalMessage()
            }, 1000)
        }
    }

    private fun updateMotivationalMessage() {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val message = when (hour) {
            in 5..11 -> "Good Morning! Ready to learn something new?"
            in 12..16 -> "Good Afternoon! A perfect time for a quick read."
            in 17..20 -> "Good Evening! Wind down with a great book."
            else -> "Burning the midnight oil? Knowledge never sleeps."
        }
        binding.tvMotivational.text = message
    }

    private fun setupAnimations() {
        val slideUp = AnimationUtils.loadAnimation(requireContext(), android.R.anim.fade_in)
        binding.root.startAnimation(slideUp)
    }

    private fun observeViewModel() {
        authViewModel.userData.observe(viewLifecycleOwner) { user ->
            user?.let {
                binding.tvWelcome.text = "Hello, ${it.name}!"
                binding.tvPoints.text = it.points.toString()
                binding.tvStreak.text = it.streak.toString()
                viewModel.setCurrentUser(it)
                
                viewModel.getTransactionsByStudent(it.uid).observe(viewLifecycleOwner) { transactions ->
                    val booksRead = transactions.count { tx -> tx.isReturned }
                    binding.tvBooksRead.text = booksRead.toString()
                    
                    // Show last 3 activities
                    val recent = transactions.take(3)
                    recentAdapter.submitList(recent)
                    binding.rvRecent.visibility = if (recent.isEmpty()) View.GONE else View.VISIBLE
                    binding.tvRecentTitle.visibility = if (recent.isEmpty()) View.GONE else View.VISIBLE
                }

                viewModel.getOverdueBooksForStudent(it.uid).observe(viewLifecycleOwner) { overdue ->
                    if (overdue.isNotEmpty()) {
                        binding.cardOverdueAlert.visibility = View.VISIBLE
                        binding.tvOverdueAlert.text = "You have ${overdue.size} overdue book(s). Please return them soon!"
                    } else {
                        binding.cardOverdueAlert.visibility = View.GONE
                    }
                }
            }
        }
        
        viewModel.groupedBooks.observe(viewLifecycleOwner) { books ->
            bookAdapter.submitList(books.take(6))
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
