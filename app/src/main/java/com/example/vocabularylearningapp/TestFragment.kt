package com.example.vocabularylearningapp

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.vocabularylearningapp.databinding.FragmentTestBinding
import com.google.android.material.chip.Chip
import kotlinx.coroutines.launch

class TestFragment : Fragment() {

    private var _binding: FragmentTestBinding? = null
    private val binding get() = _binding!!

    private var selectedTopic = "Tất cả"
    private var selectedLevel = "Tất cả"
    private var selectedQuestionCount = 10

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentTestBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupStaticCountChips()
        loadDynamicFilterChips()
        setupListeners()
    }

    private fun setupStaticCountChips() {
        binding.chipCount10.setOnClickListener { selectedQuestionCount = 10 }
        binding.chipCount15.setOnClickListener { selectedQuestionCount = 15 }
        binding.chipCount20.setOnClickListener { selectedQuestionCount = 20 }
        binding.chipCount30.setOnClickListener { selectedQuestionCount = 30 }
    }

    private fun loadDynamicFilterChips() {
        val database = AppDatabase.getDatabase(requireContext())
        val repository = VocabRepository(database.vocabDao())

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    repository.allTopics.collect { topics ->
                        setupTopicChips(topics)
                    }
                }

                launch {
                    repository.allLevels.collect { levels ->
                        setupLevelChips(levels)
                    }
                }
            }
        }
    }

    private fun setupTopicChips(topics: List<String>) {
        val chipGroup = binding.chipGroupTestTopic
        chipGroup.removeAllViews()

        val allTopics = listOf(getString(R.string.all_topics_option)) + topics

        allTopics.forEachIndexed { index, topic ->
            val chip = Chip(requireContext()).apply {
                text = topic
                isCheckable = true
                isChecked = (index == 0)
                setOnClickListener {
                    selectedTopic = if (index == 0) "Tất cả" else topic
                }
            }
            chipGroup.addView(chip)
        }
    }

    private fun setupLevelChips(levels: List<String>) {
        val chipGroup = binding.chipGroupTestLevel
        chipGroup.removeAllViews()

        val defaultLevels = listOf("A1", "A2", "B1", "B2", "C1", "C2")
        val mergedLevels = (defaultLevels + levels).distinct()
        val allLevels = listOf(getString(R.string.all_levels_option)) + mergedLevels

        allLevels.forEachIndexed { index, level ->
            val chip = Chip(requireContext()).apply {
                text = level
                isCheckable = true
                isChecked = (index == 0)
                setOnClickListener {
                    selectedLevel = if (index == 0) "Tất cả" else level
                }
            }
            chipGroup.addView(chip)
        }
    }

    private fun setupListeners() {
        binding.btnStartTest.setOnClickListener {
            TestActivity.start(
                requireContext(),
                topicFilter = selectedTopic,
                levelFilter = selectedLevel,
                questionCount = selectedQuestionCount
            )
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}