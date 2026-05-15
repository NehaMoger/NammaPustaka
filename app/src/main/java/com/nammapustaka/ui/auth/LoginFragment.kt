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
import com.nammapustaka.databinding.FragmentLoginBinding

class LoginFragment : Fragment() {
    private var _binding: FragmentLoginBinding? = null
    private val binding get() = _binding!!
    private val viewModel: AuthViewModel by activityViewModels {
        AuthViewModelFactory((requireActivity().application as com.nammapustaka.NammaPustakaApp).userRepository)
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentLoginBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.btnLogin.setOnClickListener {
            if (binding.tilOtp.isVisible) {
                val code = binding.etOtp.text.toString().trim()
                if (code.isNotEmpty()) {
                    viewModel.verifyOtp(code)
                } else {
                    Toast.makeText(context, getString(R.string.please_enter_otp), Toast.LENGTH_SHORT).show()
                }
            } else {
                val phone = binding.etPhone.text.toString().trim()
                if (phone.isNotEmpty()) {
                    viewModel.sendOtp(phone, requireActivity())
                } else {
                    Toast.makeText(context, getString(R.string.please_enter_phone), Toast.LENGTH_SHORT).show()
                }
            }
        }

        binding.tvGoToRegister.setOnClickListener {
            findNavController().navigate(R.id.action_loginFragment_to_registerFragment)
        }

        observeViewModel()
    }

    private fun observeViewModel() {
        viewModel.authState.observe(viewLifecycleOwner) { state ->
            binding.progressBar.isVisible = state is AuthViewModel.AuthState.Loading
            when (state) {
                is AuthViewModel.AuthState.CodeSent -> {
                    binding.tilOtp.isVisible = true
                    binding.btnLogin.text = getString(R.string.verify_otp)
                    Toast.makeText(context, getString(R.string.otp_sent), Toast.LENGTH_SHORT).show()
                }
                is AuthViewModel.AuthState.Success -> {
                    findNavController().navigate(R.id.action_loginFragment_to_homeFragment)
                }
                is AuthViewModel.AuthState.UserNotFound -> {
                    Toast.makeText(context, getString(R.string.user_not_registered), Toast.LENGTH_LONG).show()
                    findNavController().navigate(R.id.action_loginFragment_to_registerFragment)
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
