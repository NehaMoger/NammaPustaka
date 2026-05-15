package com.nammapustaka.ui.teacher

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.bumptech.glide.Glide
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.textfield.TextInputEditText
import com.nammapustaka.R
import com.nammapustaka.databinding.FragmentTeacherDashboardBinding
import com.nammapustaka.viewmodel.LibraryViewModel
import com.nammapustaka.viewmodel.LibraryViewModelFactory
import com.nammapustaka.adapter.BookAdapter
import com.nammapustaka.adapter.TransactionAdapter
import com.nammapustaka.data.model.Book
import com.nammapustaka.data.model.Transaction
import com.nammapustaka.ui.auth.AuthViewModel
import com.nammapustaka.ui.auth.AuthViewModelFactory

class TeacherDashboardFragment : Fragment() {
    private var _binding: FragmentTeacherDashboardBinding? = null
    private val binding get() = _binding!!
    
    private val viewModel: LibraryViewModel by viewModels {
        LibraryViewModelFactory(requireActivity().application)
    }

    private val authViewModel: AuthViewModel by activityViewModels {
        AuthViewModelFactory((requireActivity().application as com.nammapustaka.NammaPustakaApp).userRepository)
    }
    
    private lateinit var adapter: BookAdapter
    private lateinit var transactionAdapter: TransactionAdapter

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentTeacherDashboardBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        adapter = BookAdapter { book ->
            val bundle = Bundle().apply { putString("bookId", book.id.toString()) }
            findNavController().navigate(R.id.action_homeFragment_to_bookDetailFragment, bundle)
        }
        binding.rvBooks.apply {
            adapter = this@TeacherDashboardFragment.adapter
            setHasFixedSize(true)
        }

        transactionAdapter = TransactionAdapter(isTeacher = true) { tx ->
            showReturnDialog(tx)
        }
        binding.rvTransactions.apply {
            adapter = transactionAdapter
            layoutManager = LinearLayoutManager(context)
            setHasFixedSize(false)
        }

        binding.fabAddBook.setOnClickListener {
            findNavController().navigate(R.id.action_homeFragment_to_addBookFragment)
        }

        binding.cardTotalBooks.setOnClickListener {
            findNavController().navigate(R.id.action_homeFragment_to_booksFragment)
        }

        binding.cardBorrowedBooks.setOnClickListener {
            findNavController().navigate(R.id.action_homeFragment_to_borrowFragment)
        }

        binding.cardOverdueBooks.setOnClickListener {
            findNavController().navigate(R.id.action_homeFragment_to_borrowFragment)
        }

        observeViewModel()
    }

    private fun observeViewModel() {
        authViewModel.userData.observe(viewLifecycleOwner) { user ->
            viewModel.setCurrentUser(user)
        }

        viewModel.groupedBooks.observe(viewLifecycleOwner) { items ->
            adapter.submitList(items)
        }

        viewModel.allBooks.observe(viewLifecycleOwner) { books ->
            binding.tvTotalBooks.text = books.size.toString()
            binding.tvBorrowedBooks.text = books.count { !it.isAvailable }.toString()
            binding.tvOverdueBooks.text = "0" // Simplified
        }

        viewModel.activeTransactions.observe(viewLifecycleOwner) { txs ->
            val now = System.currentTimeMillis()
            val overdueCount = txs.count { it.dueDate < now }
            binding.tvOverdueBooks.text = overdueCount.toString()
            
            // Calculate total estimated fine for all active transactions
            val totalFine = txs.sumOf { tx ->
                if (tx.dueDate < now) {
                    val diff = now - tx.dueDate
                    val days = (diff / (1000 * 60 * 60 * 24)).toInt()
                    if (days > 0) days * 1.5 else 0.0
                } else 0.0
            }
            binding.tvTotalFine.text = "Rs ${String.format("%.0f", totalFine)}"

            transactionAdapter.submitList(txs)
        }
    }

    private fun showReturnDialog(tx: Transaction) {
        val dialogView = LayoutInflater.from(context).inflate(R.layout.dialog_return_book, null)
        val etPagesRead = dialogView.findViewById<TextInputEditText>(R.id.et_pages_read)
        val tvBookName = dialogView.findViewById<TextView>(R.id.tv_book_name)
        val tvStudentName = dialogView.findViewById<TextView>(R.id.tv_student_name)
        val tvFineAlert = dialogView.findViewById<TextView>(R.id.tvFineAlert)

        tvBookName.text = tx.bookTitle
        tvStudentName.text = "Student: ${tx.studentName}"
        
        val now = System.currentTimeMillis()
        if (tx.dueDate < now) {
            val diff = now - tx.dueDate
            val days = (diff / (1000 * 60 * 60 * 24)).toInt()
            val fine = if (days > 0) days * 1.5 else 0.0
            if (fine > 0) {
                tvFineAlert.visibility = View.VISIBLE
                tvFineAlert.text = "Overdue by $days days. Fine: Rs. ${String.format("%.2f", fine)}"
            }
        }

        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Return Book")
            .setView(dialogView)
            .setPositiveButton("Confirm Return") { _, _ ->
                val pages = etPagesRead.text.toString().toIntOrNull() ?: 0
                viewModel.returnBook(tx, pages) {
                    Toast.makeText(requireContext(), "Book returned! $pages pages recorded.", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun showQrDialog(book: Book) {
        val imageView = ImageView(requireContext()).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            setPadding(48, 48, 48, 48)
            adjustViewBounds = true
        }

        Glide.with(this)
            .load(book.qrCodeUrl)
            .placeholder(R.drawable.ic_book_placeholder)
            .into(imageView)

        MaterialAlertDialogBuilder(requireContext())
            .setTitle(book.title)
            .setMessage("QR Code for this book:")
            .setView(imageView)
            .setPositiveButton("Close", null)
            .show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
