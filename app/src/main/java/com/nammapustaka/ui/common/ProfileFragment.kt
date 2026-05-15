package com.nammapustaka.ui.common

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.chip.Chip
import com.nammapustaka.R
import com.nammapustaka.adapter.TransactionAdapter
import com.nammapustaka.data.model.Transaction
import com.nammapustaka.data.model.User
import com.nammapustaka.databinding.FragmentProfileBinding
import com.nammapustaka.ui.auth.AuthViewModel
import com.nammapustaka.ui.auth.AuthViewModelFactory
import com.nammapustaka.utils.BadgeUtils
import com.nammapustaka.utils.Constants
import com.nammapustaka.viewmodel.LibraryViewModel
import com.nammapustaka.viewmodel.LibraryViewModelFactory

class ProfileFragment : Fragment() {
    private var _binding: FragmentProfileBinding? = null
    private val binding get() = _binding!!
    
    private val authViewModel: AuthViewModel by activityViewModels {
        AuthViewModelFactory((requireActivity().application as com.nammapustaka.NammaPustakaApp).userRepository)
    }
    private val libraryViewModel: LibraryViewModel by viewModels {
        LibraryViewModelFactory(requireActivity().application)
    }
    
    private lateinit var borrowedAdapter: TransactionAdapter
    private lateinit var historyAdapter: TransactionAdapter

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentProfileBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupRecyclerViews()
        observeData()

        binding.btnEditProfile.setOnClickListener {
            showEditDetailsDialog()
        }

        binding.btnViewAllHistory.setOnClickListener {
            findNavController().navigate(R.id.action_profileFragment_to_historyFragment)
        }

        binding.btnLogout.setOnClickListener {
            authViewModel.logout()
            findNavController().navigate(R.id.loginFragment)
        }
    }

    private fun setupRecyclerViews() {
        borrowedAdapter = TransactionAdapter { transaction ->
            showReturnDialog(transaction)
        }
        binding.rvBorrowed.apply {
            layoutManager = LinearLayoutManager(context)
            adapter = borrowedAdapter
        }

        historyAdapter = TransactionAdapter { /* No action for history */ }
        binding.rvHistory.apply {
            layoutManager = LinearLayoutManager(context)
            adapter = historyAdapter
        }
    }

    private fun updateBadges(points: Int) {
        binding.badgeContainer.removeAllViews()
        val earnedBadges = BadgeUtils.getBadges(points)
        if (earnedBadges.isEmpty()) {
            val emptyText = android.widget.TextView(context).apply {
                text = "No badges yet. Keep reading!"
                textSize = 12f
                alpha = 0.6f
            }
            binding.badgeContainer.addView(emptyText)
            return
        }

        earnedBadges.forEach { badge ->
            val chip = Chip(context).apply {
                text = badge.name
                setChipIconResource(badge.icon)
                isClickable = false
                isCheckable = false
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { marginEnd = 8 }
            }
            binding.badgeContainer.addView(chip)
        }
    }

    private fun observeData() {
        authViewModel.userData.observe(viewLifecycleOwner) { user ->
            user?.let {
                val isTeacher = it.role.equals(Constants.ROLE_TEACHER, ignoreCase = true)
                
                // Set shared fields
                binding.tvName.text = it.name
                binding.tvRole.text = it.role
                binding.tvProfileInitial.text = it.name.take(1).uppercase()

                if (isTeacher) {
                    // Show Teacher UI
                    binding.llTeacherInfo.visibility = View.VISIBLE
                    binding.llStudentInfo.visibility = View.GONE
                    
                    binding.tvTeacherId.text = it.uid
                    binding.tvEmail.text = if (it.email.isEmpty()) "Not Set" else it.email
                    binding.tvPhone.text = it.phone
                } else {
                    // Show Student UI
                    binding.llTeacherInfo.visibility = View.GONE
                    binding.llStudentInfo.visibility = View.VISIBLE

                    binding.tvRollNo.text = if (it.rollNumber.isEmpty()) "Not Set" else it.rollNumber
                    binding.tvClass.text = if (it.className.isEmpty()) "Not Set" else it.className
                    binding.tvPoints.text = it.points.toString()
                    binding.tvStreak.text = it.streak.toString()
                    
                    updateBadges(it.points)

                    // Fetch student transactions - Backend logic for students only
                    libraryViewModel.getTransactionsByStudent(it.uid).observe(viewLifecycleOwner) { transactions ->
                        val borrowed = transactions.filter { !it.isReturned }
                        val history = transactions.filter { it.isReturned }
                        
                        binding.tvBooksReadCount.text = history.size.toString()
                        
                        borrowedAdapter.submitList(borrowed)
                        historyAdapter.submitList(history)
                    }
                }
            }
        }
    }

    private fun showEditDetailsDialog() {
        val user = authViewModel.userData.value ?: return
        val isTeacher = user.role.equals(Constants.ROLE_TEACHER, ignoreCase = true)
        
        val layout = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(50, 40, 50, 10)
        }

        val etFirst = EditText(context).apply {
            hint = if (isTeacher) "Email Address" else "Roll Number"
            setText(if (isTeacher) user.email else user.rollNumber)
        }
        
        val etSecond = EditText(context).apply {
            hint = if (isTeacher) "Full Name" else "Class (e.g. 10th A)"
            setText(if (isTeacher) user.name else user.className)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = 20 }
        }

        layout.addView(etFirst)
        layout.addView(etSecond)

        AlertDialog.Builder(requireContext())
            .setTitle(if (isTeacher) "Edit Teacher Details" else "Edit Student Details")
            .setView(layout)
            .setPositiveButton("Save") { _, _ ->
                val updatedUser = if (isTeacher) {
                    user.copy(
                        email = etFirst.text.toString().trim(),
                        name = etSecond.text.toString().trim()
                    )
                } else {
                    user.copy(
                        rollNumber = etFirst.text.toString().trim(),
                        className = etSecond.text.toString().trim()
                    )
                }
                authViewModel.updateUser(updatedUser)
                Toast.makeText(context, "Profile updated", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun showReturnDialog(transaction: Transaction) {
        val etPages = EditText(context).apply {
            hint = "How many pages did you read?"
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
        }
        
        AlertDialog.Builder(requireContext())
            .setTitle("Return Book")
            .setMessage("Confirming return of '${transaction.bookTitle}'")
            .setView(etPages)
            .setPositiveButton("Return") { _, _ ->
                val pages = etPages.text.toString().toIntOrNull() ?: 0
                libraryViewModel.returnBook(transaction, pages) {
                    Toast.makeText(context, "Book returned!", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
