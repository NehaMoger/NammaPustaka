package com.nammapustaka.ui.auth

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.navigation.fragment.findNavController
import com.nammapustaka.R
import com.nammapustaka.data.model.User
import com.nammapustaka.databinding.FragmentRegisterBinding
import com.nammapustaka.utils.Constants

class RegisterFragment : Fragment() {
    private var _binding: FragmentRegisterBinding? = null
    private val binding get() = _binding!!
    private val viewModel: AuthViewModel by activityViewModels {
        AuthViewModelFactory((requireActivity().application as com.nammapustaka.NammaPustakaApp).userRepository)
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentRegisterBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.rgRole.setOnCheckedChangeListener { _, checkedId ->
            binding.llStudentFields.isVisible = checkedId == R.id.rbStudent
        }

        binding.btnRegister.setOnClickListener {
            if (binding.tilOtp.isVisible) {
                val code = binding.etOtp.text.toString().trim()
                if (code.isNotEmpty()) {
                    viewModel.verifyOtp(code)
                } else {
                    Toast.makeText(context, getString(R.string.please_enter_otp), Toast.LENGTH_SHORT).show()
                }
            } else {
                val name = binding.etName.text.toString().trim()
                val phone = binding.etPhone.text.toString().trim()
                val role = if (binding.rbTeacher.isChecked) Constants.ROLE_TEACHER else Constants.ROLE_STUDENT
                val roll = binding.etRollNo.text.toString().trim()
                val className = binding.etClass.text.toString().trim()

                if (name.isNotEmpty() && phone.isNotEmpty()) {
                    val user = User(
                        name = name, 
                        phone = phone, 
                        role = role,
                        rollNumber = if (role == Constants.ROLE_STUDENT) roll else "",
                        className = if (role == Constants.ROLE_STUDENT) className else ""
                    )
                    viewModel.sendOtp(phone, requireActivity(), user)
                } else {
                    Toast.makeText(context, getString(R.string.please_fill_all_fields), Toast.LENGTH_SHORT).show()
                }
            }
        }

        binding.tvGoToLogin.setOnClickListener {
            findNavController().popBackStack()
        }

        observeViewModel()
    }

    private fun observeViewModel() {
        viewModel.authState.observe(viewLifecycleOwner) { state ->
            binding.progressBar.isVisible = state is AuthViewModel.AuthState.Loading
            when (state) {
                is AuthViewModel.AuthState.CodeSent -> {
                    binding.tilOtp.isVisible = true
                    binding.btnRegister.text = getString(R.string.verify_otp)
                    Toast.makeText(context, getString(R.string.otp_sent), Toast.LENGTH_SHORT).show()
                }
                is AuthViewModel.AuthState.Success -> {
                    findNavController().navigate(R.id.action_registerFragment_to_homeFragment)
                }
                is AuthViewModel.AuthState.Error -> {
                    Toast.makeText(context, state.message, Toast.LENGTH_SHORT).show()
                }
                else -> {}
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
