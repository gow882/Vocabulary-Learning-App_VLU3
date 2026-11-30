package com.example.vocabularylearningapp

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.vocabularylearningapp.databinding.FragmentUtilityBinding
import kotlinx.coroutines.launch

class UtilityFragment : Fragment() {

    private var _binding: FragmentUtilityBinding? = null
    private val binding get() = _binding!!

    private val viewModel: UtilityViewModel by viewModels()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentUtilityBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupListeners()
        observeViewModel()
    }

    override fun onResume() {
        super.onResume()
        updateStudyTimeUI()
    }

    private fun updateStudyTimeUI() {
        val formattedTime = viewModel.getFormattedStudyTime(requireContext())
        binding.tvStudyTime.text = getString(R.string.stat_study_time_format, formattedTime)
    }

    private fun setupListeners() {
        val fullName = AuthManager.getCurrentUserFullName(requireContext())
        val email = AuthManager.getCurrentUserEmail(requireContext())
        binding.tvUserProfile.text = getString(R.string.user_profile_format, fullName, email)

        binding.btnLogout.setOnClickListener {
            AuthManager.logout(requireContext())
            Toast.makeText(requireContext(), "Đã đăng xuất tài khoản", Toast.LENGTH_SHORT).show()
            LoginActivity.start(requireContext())
        }

        binding.btnResetSampleData.setOnClickListener {
            viewModel.resetSampleData()
            Toast.makeText(requireContext(), getString(R.string.data_reset_success), Toast.LENGTH_SHORT).show()
        }

        binding.btnResetStudyTime.setOnClickListener {
            viewModel.resetStudyTime(requireContext())
            updateStudyTimeUI()
            Toast.makeText(requireContext(), getString(R.string.study_time_reset_msg), Toast.LENGTH_SHORT).show()
        }
    }

    private fun observeViewModel() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.stats.collect { stats ->
                    binding.progressBarLearning.progress = stats.progressPercentage
                    binding.tvProgressPercent.text = getString(R.string.progress_percentage, stats.progressPercentage)

                    binding.tvTotalWords.text = getString(R.string.stat_total_words_clean, stats.totalWords)
                    binding.tvLearnedWords.text = getString(R.string.stat_learned_words_clean, stats.learnedWords)
                    binding.tvUnlearnedWords.text = getString(R.string.stat_unlearned_words_clean, stats.unlearnedWords)
                    binding.tvTopicsCount.text = getString(R.string.stat_topics_count_clean, stats.topicCount)

                    updateStudyTimeUI()
                }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}