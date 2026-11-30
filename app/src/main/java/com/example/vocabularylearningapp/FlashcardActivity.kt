package com.example.vocabularylearningapp

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.view.View
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.vocabularylearningapp.databinding.ActivityFlashcardBinding
import com.example.vocabularylearningapp.databinding.DialogFlashcardResultBinding
import kotlinx.coroutines.launch
import java.util.Locale

class FlashcardActivity : AppCompatActivity(), TextToSpeech.OnInitListener {

    private lateinit var binding: ActivityFlashcardBinding
    private val viewModel: FlashcardViewModel by viewModels()

    private var tts: TextToSpeech? = null
    private var isTtsReady = false
    private var resultDialog: AlertDialog? = null
    private var sessionStartTime: Long = 0

    companion object {
        const val EXTRA_TOPIC_NAME = "extra_topic_name"

        fun start(context: Context, topicName: String) {
            val intent = Intent(context, FlashcardActivity::class.java).apply {
                putExtra(EXTRA_TOPIC_NAME, topicName)
            }
            context.startActivity(intent)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityFlashcardBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val topicName = intent.getStringExtra(EXTRA_TOPIC_NAME) ?: "Tất cả từ vựng"
        viewModel.initSession(topicName)

        setupToolbar(topicName)
        initTts()
        setupListeners()
        observeViewModel()
    }

    override fun onResume() {
        super.onResume()
        sessionStartTime = System.currentTimeMillis()
    }

    override fun onPause() {
        super.onPause()
        if (sessionStartTime > 0) {
            val elapsed = (System.currentTimeMillis() - sessionStartTime) / 1000
            StudyTimeManager.addStudyTimeSeconds(this, elapsed)
            sessionStartTime = 0
        }
    }

    private fun setupToolbar(topicName: String) {
        binding.toolbarFlashcard.title = getString(R.string.flashcard_title)
        binding.tvStudyTopicTitle.text = getString(R.string.topic_title_format, topicName)
        binding.toolbarFlashcard.setNavigationOnClickListener {
            finish()
        }
    }

    private fun initTts() {
        tts = TextToSpeech(this, this)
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
            tts?.speak(word, TextToSpeech.QUEUE_FLUSH, null, "flashcard_activity_tts")
        } else {
            Toast.makeText(this, "Text-To-Speech chưa sẵn sàng", Toast.LENGTH_SHORT).show()
        }
    }

    private fun setupListeners() {
        binding.cardFlashcard.setOnClickListener {
            viewModel.flipCard()
        }

        binding.btnSpeakFront.setOnClickListener {
            val list = viewModel.vocabularies.value
            val index = viewModel.currentIndex.value
            if (index in list.indices) {
                speakWord(list[index].word)
            }
        }

        binding.btnSpeakBack.setOnClickListener {
            val list = viewModel.vocabularies.value
            val index = viewModel.currentIndex.value
            if (index in list.indices) {
                speakWord(list[index].word)
            }
        }

        binding.btnPrevCard.setOnClickListener {
            viewModel.previousCard()
        }

        binding.btnNextCard.setOnClickListener {
            viewModel.nextCard()
        }

        binding.btnLearnedAction.setOnClickListener {
            val list = viewModel.vocabularies.value
            val index = viewModel.currentIndex.value
            if (index in list.indices) {
                val vocab = list[index]
                viewModel.markCurrentLearned(true)
                Toast.makeText(this, "Đã thuộc từ \"${vocab.word}\"", Toast.LENGTH_SHORT).show()
            }
        }

        binding.btnNotLearnedAction.setOnClickListener {
            val list = viewModel.vocabularies.value
            val index = viewModel.currentIndex.value
            if (index in list.indices) {
                val vocab = list[index]
                viewModel.markCurrentLearned(false)
                Toast.makeText(this, "Chưa thuộc từ \"${vocab.word}\"", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun observeViewModel() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.vocabularies.collect { list ->
                        if (list.isNotEmpty()) {
                            updateUI(list, viewModel.currentIndex.value)
                        } else if (!viewModel.isLoading.value) {
                            Toast.makeText(this@FlashcardActivity, "Không có từ vựng nào trong chủ đề này", Toast.LENGTH_SHORT).show()
                            finish()
                        }
                    }
                }

                launch {
                    viewModel.currentIndex.collect { index ->
                        updateUI(viewModel.vocabularies.value, index)
                    }
                }

                launch {
                    viewModel.isFlipped.collect { isFlipped ->
                        updateCardFlipState(isFlipped)
                    }
                }

                launch {
                    viewModel.isSessionFinished.collect { isFinished ->
                        if (isFinished) {
                            showResultDialog()
                        } else {
                            resultDialog?.dismiss()
                        }
                    }
                }
            }
        }
    }

    private fun updateUI(list: List<Vocabulary>, index: Int) {
        if (list.isEmpty() || index !in list.indices) return

        val total = list.size
        val current = index + 1
        val progressPct = (current * 100) / total

        binding.tvCardProgress.text = getString(R.string.card_progress_format, current, total)
        binding.progressDeck.progress = progressPct

        val vocab = list[index]

        // Front Card
        binding.tvFrontTopic.text = vocab.topic.ifEmpty { "Chung" }
        binding.tvFrontWord.text = vocab.word
        binding.tvFrontPhonetic.text = vocab.phonetic ?: ""
        binding.tvFrontPhonetic.visibility = if (vocab.phonetic.isNullOrEmpty()) View.GONE else View.VISIBLE
        binding.tvFrontLearnedBadge.visibility = if (vocab.isLearned) View.VISIBLE else View.GONE

        // Back Card
        binding.tvBackTopic.text = vocab.topic.ifEmpty { "Chung" }
        binding.tvBackMeaning.text = vocab.meaning
        if (vocab.example.isNullOrEmpty()) {
            binding.tvBackExample.visibility = View.GONE
        } else {
            binding.tvBackExample.visibility = View.VISIBLE
            binding.tvBackExample.text = getString(R.string.example_format, vocab.example)
        }
    }

    private fun updateCardFlipState(isFlipped: Boolean) {
        if (isFlipped) {
            binding.layoutCardFront.visibility = View.GONE
            binding.layoutCardBack.visibility = View.VISIBLE
        } else {
            binding.layoutCardFront.visibility = View.VISIBLE
            binding.layoutCardBack.visibility = View.GONE
        }
    }

    private fun showResultDialog() {
        if (resultDialog?.isShowing == true) return

        val dialogBinding = DialogFlashcardResultBinding.inflate(layoutInflater)
        val totalCards = viewModel.vocabularies.value.size
        val learnedCount = viewModel.sessionLearnedCount.value
        val accuracyPct = if (totalCards > 0) (learnedCount * 100) / totalCards else 0
        val unlearned = viewModel.unlearnedList.value

        dialogBinding.tvAccuracyPercent.text = getString(R.string.accuracy_percent_format, accuracyPct)
        dialogBinding.tvScoreText.text = getString(R.string.score_format, learnedCount, totalCards)

        if (unlearned.isEmpty() || accuracyPct == 100) {
            dialogBinding.tvAdvice.text = getString(R.string.advice_perfect)
            dialogBinding.tvUnlearnedHeader.visibility = View.GONE
            dialogBinding.rvResultUnlearned.visibility = View.GONE
        } else {
            dialogBinding.tvAdvice.text = getString(R.string.advice_needs_review, unlearned.size)
            dialogBinding.tvUnlearnedHeader.visibility = View.VISIBLE
            dialogBinding.rvResultUnlearned.visibility = View.VISIBLE

            val resultAdapter = VocabAdapter(
                onSpeakClick = { vocab -> speakWord(vocab.word) }
            )
            dialogBinding.rvResultUnlearned.apply {
                layoutManager = LinearLayoutManager(this@FlashcardActivity)
                adapter = resultAdapter
            }
            resultAdapter.submitList(unlearned)
        }

        dialogBinding.btnRestartStudy.setOnClickListener {
            resultDialog?.dismiss()
            viewModel.restartSession()
        }

        dialogBinding.btnFinishStudy.setOnClickListener {
            resultDialog?.dismiss()
            finish()
        }

        resultDialog = AlertDialog.Builder(this)
            .setView(dialogBinding.root)
            .setCancelable(false)
            .create()

        resultDialog?.show()
    }

    override fun onDestroy() {
        super.onDestroy()
        tts?.stop()
        tts?.shutdown()
    }
}