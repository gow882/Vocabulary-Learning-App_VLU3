package com.example.vocabularylearningapp

import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.widget.SearchView
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.vocabularylearningapp.databinding.DialogAddEditVocabBinding
import com.example.vocabularylearningapp.databinding.FragmentSearchBinding
import com.google.android.material.chip.Chip
import kotlinx.coroutines.launch
import java.util.Locale

class SearchFragment : Fragment(), TextToSpeech.OnInitListener {

    private var _binding: FragmentSearchBinding? = null
    private val binding get() = _binding!!

    private val viewModel: SearchViewModel by viewModels()
    private lateinit var adapter: VocabAdapter

    private var tts: TextToSpeech? = null
    private var isTtsReady = false

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentSearchBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        initTts()
        setupRecyclerView()
        setupSearchView()
        observeViewModel()
    }

    private fun initTts() {
        tts = TextToSpeech(requireContext(), this)
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            val result = tts?.setLanguage(Locale.US)
            if (result != TextToSpeech.LANG_MISSING_DATA && result != TextToSpeech.LANG_NOT_SUPPORTED) {
                isTtsReady = true
            }
        }
    }

    private fun speakWord(word: String) {
        if (isTtsReady && word.isNotBlank()) {
            tts?.speak(word, TextToSpeech.QUEUE_FLUSH, null, "search_tts_id")
        } else {
            Toast.makeText(requireContext(), "Text-To-Speech chưa sẵn sàng", Toast.LENGTH_SHORT).show()
        }
    }

    private fun setupRecyclerView() {
        adapter = VocabAdapter(
            onItemClick = { vocab ->
                speakWord(vocab.word)
            },
            onSpeakClick = { vocab ->
                speakWord(vocab.word)
            },
            onEditClick = { vocab ->
                showAddEditDialog(vocab)
            },
            onDeleteClick = { vocab ->
                showDeleteConfirmDialog(vocab)
            },
            onToggleLearnedClick = { vocab ->
                viewModel.toggleLearned(vocab)
            }
        )
        binding.rvSearchResults.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = this@SearchFragment.adapter
        }
    }

    private fun setupSearchView() {
        binding.searchView.setOnQueryTextListener(object : SearchView.OnQueryTextListener {
            override fun onQueryTextSubmit(query: String?): Boolean {
                viewModel.onSearchQueryChanged(query.orEmpty())
                binding.searchView.clearFocus()
                return true
            }

            override fun onQueryTextChange(newText: String?): Boolean {
                viewModel.onSearchQueryChanged(newText.orEmpty())
                return true
            }
        })
    }

    private fun observeViewModel() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.topics.collect { topicList ->
                        setupTopicChips(topicList)
                    }
                }

                launch {
                    viewModel.searchResults.collect { list ->
                        adapter.submitList(list)

                        if (list.isEmpty()) {
                            binding.rvSearchResults.visibility = View.GONE
                            binding.layoutEmptyState.visibility = View.VISIBLE
                            binding.tvResultCount.text = getString(R.string.no_results_found)
                        } else {
                            binding.rvSearchResults.visibility = View.VISIBLE
                            binding.layoutEmptyState.visibility = View.GONE
                            binding.tvResultCount.text = getString(R.string.result_count_format, list.size)
                        }
                    }
                }
            }
        }
    }

    private fun setupTopicChips(dynamicTopics: List<String>) {
        val chipGroup = binding.chipGroupSearchTopics
        chipGroup.removeAllViews()

        val allTopics = listOf("Tất cả") + dynamicTopics

        allTopics.forEach { topic ->
            val chip = Chip(requireContext()).apply {
                text = topic
                isCheckable = true
                isChecked = (topic == viewModel.selectedTopic.value)
                setOnClickListener {
                    viewModel.onTopicSelected(topic)
                }
            }
            chipGroup.addView(chip)
        }
    }

    private fun showAddEditDialog(vocab: Vocabulary) {
        val dialogBinding = DialogAddEditVocabBinding.inflate(layoutInflater)
        dialogBinding.tvDialogTitle.text = getString(R.string.edit_vocabulary)
        dialogBinding.edtWord.setText(vocab.word)
        dialogBinding.edtPhonetic.setText(vocab.phonetic ?: "")
        dialogBinding.edtMeaning.setText(vocab.meaning)
        dialogBinding.edtExample.setText(vocab.example ?: "")
        dialogBinding.edtTopic.setText(vocab.topic)

        AlertDialog.Builder(requireContext())
            .setView(dialogBinding.root)
            .setPositiveButton(R.string.save) { _, _ ->
                val word = dialogBinding.edtWord.text.toString()
                val phonetic = dialogBinding.edtPhonetic.text.toString()
                val meaning = dialogBinding.edtMeaning.text.toString()
                val example = dialogBinding.edtExample.text.toString()
                val topic = dialogBinding.edtTopic.text.toString()

                if (word.isBlank() || meaning.isBlank()) {
                    Toast.makeText(requireContext(), R.string.fill_required_fields, Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }

                val updatedVocab = vocab.copy(
                    word = word.trim(),
                    phonetic = phonetic.trim().ifEmpty { null },
                    meaning = meaning.trim(),
                    example = example.trim().ifEmpty { null },
                    topic = topic.trim().ifEmpty { "Chung" }
                )
                viewModel.updateVocabulary(updatedVocab)
                Toast.makeText(requireContext(), "Đã cập nhật từ vựng", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun showDeleteConfirmDialog(vocab: Vocabulary) {
        AlertDialog.Builder(requireContext())
            .setTitle(R.string.delete_vocabulary)
            .setMessage(getString(R.string.delete_confirm_msg, vocab.word))
            .setPositiveButton(R.string.delete) { _, _ ->
                viewModel.deleteVocabulary(vocab)
                Toast.makeText(requireContext(), "Đã xóa từ \"${vocab.word}\"", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        tts?.stop()
        tts?.shutdown()
        _binding = null
    }
}