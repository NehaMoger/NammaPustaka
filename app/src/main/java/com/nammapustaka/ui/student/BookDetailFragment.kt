package com.nammapustaka.ui.student

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.AutoCompleteTextView
import android.widget.RatingBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.fragment.app.viewModels
import com.bumptech.glide.Glide
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import com.nammapustaka.R
import com.nammapustaka.adapter.ReviewAdapter
import com.nammapustaka.data.model.Book
import com.nammapustaka.data.model.Review
import com.nammapustaka.databinding.FragmentBookDetailBinding
import com.nammapustaka.databinding.DialogIssueBookBinding
import com.nammapustaka.viewmodel.LibraryViewModel
import com.nammapustaka.viewmodel.LibraryViewModelFactory
import com.nammapustaka.ui.auth.AuthViewModel
import com.nammapustaka.ui.auth.AuthViewModelFactory
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class BookDetailFragment : Fragment() {
    private var _binding: FragmentBookDetailBinding? = null
    private val binding get() = _binding!!
    
    private val viewModel: LibraryViewModel by viewModels {
        LibraryViewModelFactory(requireActivity().application)
    }
    private val authViewModel: AuthViewModel by activityViewModels {
        AuthViewModelFactory((requireActivity().application as com.nammapustaka.NammaPustakaApp).userRepository)
    }
    
    private var bookId: String? = null
    private lateinit var reviewAdapter: ReviewAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        bookId = arguments?.getString("bookId")
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentBookDetailBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupReviews()

        bookId?.let { id ->
            viewModel.allBooks.observe(viewLifecycleOwner) { books ->
                val book = books.find { it.id.toString() == id || it.qrCode == id || it.firebaseId == id }
                book?.let { 
                    displayBook(it)
                    observeReviews(it.id)
                    it.firebaseId?.let { fId -> viewModel.fetchReviews(fId) }
                }
            }
        }

        binding.btnBorrow.setOnClickListener {
            borrowBook()
        }

        binding.btnAddReview.setOnClickListener {
            showReviewDialog()
        }

        authViewModel.userData.observe(viewLifecycleOwner) { user ->
            val isStudent = user?.role?.equals(com.nammapustaka.utils.Constants.ROLE_STUDENT, ignoreCase = true) == true
            val isTeacher = user?.role?.equals(com.nammapustaka.utils.Constants.ROLE_TEACHER, ignoreCase = true) == true
            
            binding.btnAddReview.visibility = if (isStudent) View.VISIBLE else View.GONE
            binding.btnBorrow.visibility = if (isStudent) View.VISIBLE else View.GONE
            binding.btnShowQr.visibility = if (isTeacher) View.VISIBLE else View.GONE
        }

        binding.btnShowQr.setOnClickListener {
            val currentBook = viewModel.allBooks.value?.find { it.id.toString() == bookId || it.qrCode == bookId || it.firebaseId == bookId }
            currentBook?.let { showQrDialog(it) }
        }

        binding.toolbar.setNavigationOnClickListener {
            requireActivity().onBackPressedDispatcher.onBackPressed()
        }

        observeAiSummary()
    }

    private fun observeAiSummary() {
        viewModel.bookSummary.observe(viewLifecycleOwner) { summary ->
            binding.tvAiSummary.text = summary
        }

        viewModel.isSummaryLoading.observe(viewLifecycleOwner) { isLoading ->
            binding.aiLoadingIndicator.visibility = if (isLoading) View.VISIBLE else View.GONE
            binding.tvAiSummary.visibility = if (isLoading) View.GONE else View.VISIBLE
        }
    }

    private fun setupReviews() {
        reviewAdapter = ReviewAdapter()
        binding.rvReviews.adapter = reviewAdapter
    }

    private fun observeReviews(id: Int) {
        viewModel.getReviewsForBook(id).observe(viewLifecycleOwner) { reviews ->
            reviewAdapter.submitList(reviews)
        }
    }

    private fun displayBook(book: Book) {
        binding.tvTitle.text = book.title
        binding.tvAuthor.text = book.author
        binding.tvDescription.text = if (book.descriptionKannada.isNotBlank()) {
            "${book.description}\n\n${book.descriptionKannada}"
        } else {
            book.description
        }
        
        val overdue = !book.isAvailable && (book.dueDate ?: Long.MAX_VALUE) < System.currentTimeMillis()
        
        binding.chipStatus.text = when {
            overdue -> "OVERDUE"
            book.isAvailable -> "Available"
            else -> "Borrowed"
        }

        if (overdue) {
            binding.chipStatus.setChipIconResource(android.R.drawable.ic_dialog_alert)
            binding.chipStatus.setChipIconTintResource(android.R.color.holo_red_dark)
            binding.chipStatus.setTextColor(android.content.res.ColorStateList.valueOf(android.graphics.Color.RED))
        }

        Glide.with(this)
            .load(book.coverImageUri)
            .placeholder(R.drawable.ic_book_placeholder)
            .into(binding.ivBookCover)

        binding.btnBorrow.isEnabled = book.isAvailable

        if (viewModel.bookSummary.value == null && ! (viewModel.isSummaryLoading.value ?: false)) {
            viewModel.fetchBookSummary(book.title, book.author)
        }
    }

    private fun showReviewDialog() {
        val dialogView = LayoutInflater.from(context).inflate(R.layout.dialog_add_review, null)
        val ratingBar = dialogView.findViewById<RatingBar>(R.id.ratingBar)
        val etReview = dialogView.findViewById<TextInputEditText>(R.id.etReview)
        val btnSubmit = dialogView.findViewById<View>(R.id.btnSubmitReview)

        val dialog = MaterialAlertDialogBuilder(requireContext())
            .setView(dialogView)
            .create()

        btnSubmit.setOnClickListener {
            val rating = ratingBar.rating
            val comment = etReview.text.toString().trim()
            if (comment.isNotEmpty() && rating > 0) {
                submitReview(rating, comment)
                dialog.dismiss()
            } else if (rating <= 0) {
                Toast.makeText(context, "Please provide a rating", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(context, "Please write a review", Toast.LENGTH_SHORT).show()
            }
        }

        dialog.show()
    }

    private fun showQrDialog(book: Book) {
        val imageView = android.widget.ImageView(requireContext()).apply {
            layoutParams = android.widget.LinearLayout.LayoutParams(
                android.widget.LinearLayout.LayoutParams.MATCH_PARENT,
                android.widget.LinearLayout.LayoutParams.WRAP_CONTENT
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

    private fun submitReview(rating: Float, comment: String) {
        val user = authViewModel.userData.value ?: return
        val currentBook = viewModel.allBooks.value?.find { it.id.toString() == bookId || it.qrCode == bookId || it.firebaseId == bookId } ?: return
        
        val review = Review(
            bookId = currentBook.id,
            bookTitle = currentBook.title,
            studentName = user.name,
            rating = rating,
            reviewText = comment
        )
        
        viewModel.addReview(review, currentBook.firebaseId, user.uid)
        Toast.makeText(context, "Review submitted! Points awarded.", Toast.LENGTH_SHORT).show()
    }

    private fun borrowBook() {
        val user = authViewModel.userData.value ?: return
        val id = bookId ?: return
        
        val currentBook = viewModel.allBooks.value?.find { it.id.toString() == id || it.qrCode == id || it.firebaseId == id } ?: return
        
        if (!currentBook.isAvailable) {
            Toast.makeText(context, "Book is not available", Toast.LENGTH_SHORT).show()
            return
        }

        val dialogBinding = DialogIssueBookBinding.inflate(layoutInflater)
        dialogBinding.tvBookTitle.text = "Borrowing: ${currentBook.title}"
        
        // Pre-fill student name and date
        dialogBinding.etStudentName.setText(user.name)
        val dateFormat = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
        dialogBinding.etBorrowDate.setText(dateFormat.format(Date()))

        // Setup Dropdowns
        val classes = (1..12).map { "$it th" }
        val classAdapter = ArrayAdapter(requireContext(), android.R.layout.simple_dropdown_item_1line, classes)
        dialogBinding.actClass.setAdapter(classAdapter)

        val sections = listOf("A", "B", "C", "D")
        val sectionAdapter = ArrayAdapter(requireContext(), android.R.layout.simple_dropdown_item_1line, sections)
        dialogBinding.actSection.setAdapter(sectionAdapter)

        val dialog = MaterialAlertDialogBuilder(requireContext())
            .setTitle("Confirm Borrowing")
            .setView(dialogBinding.root)
            .setPositiveButton("Confirm", null)
            .setNegativeButton("Cancel", null)
            .create()

        dialog.show()

        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
            val name = dialogBinding.etStudentName.text.toString().trim()
            val studentClass = dialogBinding.actClass.text.toString().trim()
            val section = dialogBinding.actSection.text.toString().trim()
            val rollNo = dialogBinding.etRollNumber.text.toString().trim()

            var isValid = true
            if (name.isEmpty()) {
                dialogBinding.tilStudentName.error = "Name is required"
                isValid = false
            } else dialogBinding.tilStudentName.error = null

            if (studentClass.isEmpty()) {
                dialogBinding.tilClass.error = "Required"
                isValid = false
            } else dialogBinding.tilClass.error = null

            if (section.isEmpty()) {
                dialogBinding.tilSection.error = "Required"
                isValid = false
            } else dialogBinding.tilSection.error = null

            if (isValid) {
                viewModel.issueBook(currentBook, name, user.uid, studentClass, section, rollNo) { success ->
                    if (success) {
                        Toast.makeText(context, "Book borrowed successfully!", Toast.LENGTH_SHORT).show()
                        dialog.dismiss()
                    } else {
                        Toast.makeText(context, "Failed to borrow book", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
