package com.example.vocabularylearningapp

import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.vocabularylearningapp.databinding.DialogAddEditVocabBinding
import com.example.vocabularylearningapp.databinding.FragmentHomeBinding
import kotlinx.coroutines.launch
import java.util.Locale

class HomeFragment : Fragment(), TextToSpeech.OnInitListener {

    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!

    private val viewModel: HomeViewModel by viewModels()
    private lateinit var topicAdapter: TopicAdapter
    private lateinit var vocabAdapter: VocabAdapter

    private var tts: TextToSpeech? = null
    private var isTtsReady = false

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentHomeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        initTts()
        setupRecyclerViews()
        setupListeners()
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
            tts?.speak(word, TextToSpeech.QUEUE_FLUSH, null, "home_tts_id")
        } else {
            Toast.makeText(requireContext(), "Text-To-Speech chưa sẵn sàng", Toast.LENGTH_SHORT).show()
        }
    }

    private fun setupRecyclerViews() {
        // Topics RecyclerView
        topicAdapter = TopicAdapter(
            onStartStudyClick = { topicProgress ->
                FlashcardActivity.start(requireContext(), topicProgress.topicName)
            },
            onStartTypeQuizClick = { topicProgress ->
                TypingQuizActivity.start(requireContext(), topicProgress.topicName)
            }
        )
        binding.rvTopics.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = topicAdapter
        }

        // Vocabularies RecyclerView
        vocabAdapter = VocabAdapter(
            onItemClick = { vocab -> speakWord(vocab.word) },
            onSpeakClick = { vocab -> speakWord(vocab.word) },
            onEditClick = { vocab -> showAddEditDialog(vocab) },
            onDeleteClick = { vocab -> showDeleteConfirmDialog(vocab) },
            onToggleLearnedClick = { vocab -> viewModel.toggleLearned(vocab) }
        )
        binding.rvVocabList.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = vocabAdapter
        }
    }

    private fun setupListeners() {
        binding.btnAddWord.setOnClickListener {
            showAddEditDialog(null)
        }
    }

    private fun observeViewModel() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.topicProgressList.collect { list ->
                        topicAdapter.submitList(list)
                    }
                }

                launch {
                    viewModel.vocabularies.collect { list ->
                        // Take top 30 items for smooth UI rendering inside NestedScrollView
                        vocabAdapter.submitList(list.take(30))
                    }
                }
            }
        }
    }

    private fun showAddEditDialog(vocabToEdit: Vocabulary?) {
        val dialogBinding = DialogAddEditVocabBinding.inflate(layoutInflater)
        val isEditing = vocabToEdit != null

        if (isEditing) {
            dialogBinding.tvDialogTitle.text = getString(R.string.edit_vocabulary)
            dialogBinding.edtWord.setText(vocabToEdit.word)
            dialogBinding.edtPhonetic.setText(vocabToEdit.phonetic ?: "")
            dialogBinding.edtMeaning.setText(vocabToEdit.meaning)
            dialogBinding.edtExample.setText(vocabToEdit.example ?: "")
            dialogBinding.edtTopic.setText(vocabToEdit.topic)
        } else {
            dialogBinding.tvDialogTitle.text = getString(R.string.add_vocabulary)
        }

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

                if (vocabToEdit != null) {
                    val updatedVocab = vocabToEdit.copy(
                        word = word.trim(),
                        phonetic = phonetic.trim().ifEmpty { null },
                        meaning = meaning.trim(),
                        example = example.trim().ifEmpty { null },
                        topic = topic.trim().ifEmpty { "Chung" }
                    )
                    viewModel.updateVocabulary(updatedVocab)
                    Toast.makeText(requireContext(), "Đã cập nhật từ vựng", Toast.LENGTH_SHORT).show()
                } else {
                    val cleanWord = word.trim()
                    viewModel.addVocabulary(cleanWord, phonetic, meaning, example, topic) { isSuccess ->
                        viewLifecycleOwner.lifecycleScope.launch {
                            if (isSuccess) {
                                Toast.makeText(requireContext(), getString(R.string.word_added_success, cleanWord), Toast.LENGTH_SHORT).show()
                            } else {
                                Toast.makeText(requireContext(), getString(R.string.word_already_exists_warning, cleanWord), Toast.LENGTH_LONG).show()
                            }
                        }
                    }
                }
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