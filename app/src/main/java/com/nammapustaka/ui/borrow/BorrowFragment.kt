package com.nammapustaka.ui.borrow

import android.os.Bundle
import android.view.*
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.nammapustaka.R
import androidx.fragment.app.activityViewModels
import androidx.recyclerview.widget.LinearLayoutManager
import com.nammapustaka.adapter.TransactionAdapter
import com.nammapustaka.databinding.DialogReturnBookBinding
import com.nammapustaka.databinding.FragmentBorrowBinding
import com.nammapustaka.data.model.Transaction
import com.nammapustaka.ui.auth.AuthViewModel
import com.nammapustaka.ui.auth.AuthViewModelFactory
import com.nammapustaka.utils.Constants
import com.nammapustaka.viewmodel.LibraryViewModel
import com.nammapustaka.viewmodel.LibraryViewModelFactory

class BorrowFragment : Fragment() {
    private var _b: FragmentBorrowBinding? = null
    private val b get() = _b!!
    private val vm: LibraryViewModel by activityViewModels { LibraryViewModelFactory(requireActivity().application) }
    private val authVm: AuthViewModel by activityViewModels { 
        AuthViewModelFactory((requireActivity().application as com.nammapustaka.NammaPustakaApp).userRepository) 
    }

    private lateinit var adapter: TransactionAdapter

    override fun onCreateView(i: LayoutInflater, c: ViewGroup?, s: Bundle?): View {
        _b = FragmentBorrowBinding.inflate(i, c, false); return b.root
    }

    override fun onViewCreated(view: View, s: Bundle?) {
        super.onViewCreated(view, s)
        adapter = TransactionAdapter { tx -> showReturnDialog(tx) }
        b.recyclerTransactions.layoutManager = LinearLayoutManager(requireContext())
        b.recyclerTransactions.adapter = adapter

        // Professional UI update logic
        val updateList = { list: List<Transaction> ->
            adapter.submitList(list)
            val isEmpty = list.isEmpty()
            b.llEmpty.visibility = if (isEmpty) View.VISIBLE else View.GONE
            
            if (isEmpty) {
                if (b.tabLayout.selectedTabPosition == 0) {
                    b.tvEmptyTitle.text = "No Active Borrows"
                    b.tvEmptySubtitle.text = "You don't have any books currently borrowed."
                } else {
                    b.tvEmptyTitle.text = "No History Found"
                    b.tvEmptySubtitle.text = "Your transaction history will appear here."
                }
            }

            val countText = if (b.tabLayout.selectedTabPosition == 0) 
                "Active: ${list.size} books" else "Total: ${list.size} records"
            b.tvActiveCount.text = countText
            b.swipeRefresh.isRefreshing = false
        }

        authVm.userData.observe(viewLifecycleOwner) { user ->
            if (user == null) return@observe

            val isTeacher = user.role.equals(Constants.ROLE_TEACHER, ignoreCase = true)
            adapter.updateRole(isTeacher)

            val isStudent = user.role.equals(Constants.ROLE_STUDENT, ignoreCase = true)
            
            if (isStudent) {
                vm.getMyActiveTransactions(user.uid).observe(viewLifecycleOwner) { 
                    if (b.tabLayout.selectedTabPosition == 0) updateList(it) 
                }
                vm.getMyHistory(user.uid).observe(viewLifecycleOwner) { 
                    if (b.tabLayout.selectedTabPosition == 1) updateList(it) 
                }
            } else {
                vm.activeTransactions.observe(viewLifecycleOwner) { 
                    if (b.tabLayout.selectedTabPosition == 0) updateList(it) 
                }
                vm.allTransactions.observe(viewLifecycleOwner) { 
                    if (b.tabLayout.selectedTabPosition == 1) updateList(it) 
                }
            }
        }

        b.btnScanQr.setOnClickListener {
            findNavController().navigate(R.id.action_borrowFragment_to_qrScannerFragment)
        }

        b.swipeRefresh.setOnRefreshListener {
            vm.refreshBooks()
        }

        b.tabLayout.addOnTabSelectedListener(object : com.google.android.material.tabs.TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: com.google.android.material.tabs.TabLayout.Tab?) {
                val user = authVm.userData.value ?: return
                val isStudent = user.role.equals(Constants.ROLE_STUDENT, ignoreCase = true)
                
                when (tab?.position) {
                    0 -> {
                        if (isStudent) {
                            vm.getMyActiveTransactions(user.uid).value?.let { updateList(it) }
                        } else {
                            vm.activeTransactions.value?.let { updateList(it) }
                        }
                    }
                    1 -> {
                        if (isStudent) {
                            vm.getMyHistory(user.uid).value?.let { updateList(it) }
                        } else {
                            vm.allTransactions.value?.let { updateList(it) }
                        }
                    }
                }
            }
            override fun onTabUnselected(tab: com.google.android.material.tabs.TabLayout.Tab?) {}
            override fun onTabReselected(tab: com.google.android.material.tabs.TabLayout.Tab?) {}
        })
    }

    private fun showReturnDialog(tx: Transaction) {
        if (tx.isReturned) { Toast.makeText(requireContext(), "Already returned", Toast.LENGTH_SHORT).show(); return }
        val db = DialogReturnBookBinding.inflate(layoutInflater)
        db.tvBookName.text = tx.bookTitle
        db.tvStudentName.text = "Student: ${tx.studentName}"
        
        // Fine calculation for dialog
        val now = System.currentTimeMillis()
        val isOverdue = tx.dueDate < now
        if (isOverdue) {
            val diff = now - tx.dueDate
            val days = (diff / (1000 * 60 * 60 * 24)).toInt()
            val fine = if (days > 0) days * 1.5 else 0.0
            if (fine > 0) {
                db.tvFineAlert.visibility = View.VISIBLE
                db.tvFineAlert.text = "Overdue by $days days. Fine: Rs. ${String.format("%.2f", fine)}"
                db.tvFineAlert.setTextColor(resources.getColor(android.R.color.holo_red_dark, null))
            }
        } else {
            db.tvFineAlert.visibility = View.GONE
        }

        AlertDialog.Builder(requireContext())
            .setTitle("Return Book")
            .setView(db.root)
            .setPositiveButton("Confirm Return") { _, _ ->
                val pages = db.etPagesRead.text.toString().toIntOrNull() ?: 0
                vm.returnBook(tx, pages) {
                    Toast.makeText(requireContext(), "Book returned! ${pages} pages recorded.", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    override fun onDestroyView() { super.onDestroyView(); _b = null }
}
