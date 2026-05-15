package com.nammapustaka.ui.home

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import com.nammapustaka.R
import com.nammapustaka.databinding.FragmentHomeWrapperBinding
import com.nammapustaka.ui.auth.AuthViewModel
import com.nammapustaka.ui.auth.AuthViewModelFactory
import com.nammapustaka.ui.student.StudentDashboardFragment
import com.nammapustaka.ui.teacher.TeacherDashboardFragment
import com.nammapustaka.utils.Constants

class HomeFragment : Fragment() {
    private var _binding: FragmentHomeWrapperBinding? = null
    private val binding get() = _binding!!

    private val authViewModel: AuthViewModel by activityViewModels {
        AuthViewModelFactory((requireActivity().application as com.nammapustaka.NammaPustakaApp).userRepository)
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentHomeWrapperBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        authViewModel.userData.observe(viewLifecycleOwner) { user ->
            user?.let {
                val targetFragment = when {
                    it.role.equals(Constants.ROLE_TEACHER, ignoreCase = true) -> TeacherDashboardFragment()
                    it.role.equals(Constants.ROLE_STUDENT, ignoreCase = true) -> StudentDashboardFragment()
                    else -> StudentDashboardFragment() // Defensive fallback
                }
                
                val currentFragment = childFragmentManager.findFragmentById(R.id.homeContainer)
                
                // Only replace if the fragment class has changed to avoid unnecessary refreshes
                if (currentFragment == null || currentFragment::class.java != targetFragment::class.java) {
                    childFragmentManager.beginTransaction()
                        .replace(R.id.homeContainer, targetFragment)
                        .commit()
                }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
