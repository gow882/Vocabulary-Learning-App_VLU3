package com.example.vocabularylearningapp

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.vocabularylearningapp.databinding.ActivityTypingQuizBinding
import com.example.vocabularylearningapp.databinding.DialogFlashcardResultBinding
import kotlinx.coroutines.launch
import java.util.Locale

class TypingQuizActivity : AppCompatActivity(), TextToSpeech.OnInitListener {

    private lateinit var binding: ActivityTypingQuizBinding
    private val viewModel: TypingQuizViewModel by viewModels()

    private var tts: TextToSpeech? = null
    private var isTtsReady = false
    private var resultDialog: AlertDialog? = null
    private var sessionStartTime: Long = 0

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

    companion object {
        const val EXTRA_TOPIC_NAME = "extra_topic_name"

        fun start(context: Context, topicName: String) {
            val intent = Intent(context, TypingQuizActivity::class.java).apply {
                putExtra(EXTRA_TOPIC_NAME, topicName)
            }
            context.startActivity(intent)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityTypingQuizBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val topicName = intent.getStringExtra(EXTRA_TOPIC_NAME) ?: "Tất cả từ vựng"
        viewModel.initSession(topicName)

        setupToolbar(topicName)
        initTts()
        setupListeners()
        observeViewModel()
    }

    private fun setupToolbar(topicName: String) {
        binding.toolbarTypingQuiz.title = getString(R.string.typing_quiz_title)
        binding.tvQuizTopicTitle.text = getString(R.string.topic_title_format, topicName)
        binding.toolbarTypingQuiz.setNavigationOnClickListener {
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
            tts?.speak(word, TextToSpeech.QUEUE_FLUSH, null, "typing_quiz_tts")
        }
    }

    private fun setupListeners() {
        binding.btnQuizCheck.setOnClickListener {
            performCheck()
        }

        binding.edtQuizAnswer.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                performCheck()
                true
            } else {
                false
            }
        }

        binding.btnQuizSkip.setOnClickListener {
            viewModel.skipQuestion()
        }

        binding.btnQuizNext.setOnClickListener {
            binding.edtQuizAnswer.text?.clear()
            binding.cardFeedback.visibility = View.GONE
            binding.layoutInputActions.visibility = View.VISIBLE
            binding.inputLayoutAnswer.isEnabled = true
            viewModel.nextQuestion()
        }

        binding.btnQuizSpeak.setOnClickListener {
            val list = viewModel.vocabularies.value
            val index = viewModel.currentIndex.value
            if (index in list.indices) {
                speakWord(list[index].word)
            }
        }
    }

    private fun performCheck() {
        val answer = binding.edtQuizAnswer.text.toString()
        viewModel.checkAnswer(answer)
    }

    private fun observeViewModel() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.vocabularies.collect { list ->
                        if (list.isNotEmpty()) {
                            updateQuestionUI(list, viewModel.currentIndex.value)
                        } else if (!viewModel.isLoading.value) {
                            Toast.makeText(this@TypingQuizActivity, "Không có từ vựng nào trong chủ đề này", Toast.LENGTH_SHORT).show()
                            finish()
                        }
                    }
                }

                launch {
                    viewModel.currentIndex.collect { index ->
                        updateQuestionUI(viewModel.vocabularies.value, index)
                    }
                }

                launch {
                    viewModel.isAnswerChecked.collect { isChecked ->
                        if (isChecked) {
                            showFeedback(viewModel.isCorrect.value)
                        } else {
                            binding.cardFeedback.visibility = View.GONE
                            binding.layoutInputActions.visibility = View.VISIBLE
                            binding.inputLayoutAnswer.isEnabled = true
                        }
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

    private fun updateQuestionUI(list: List<Vocabulary>, index: Int) {
        if (list.isEmpty() || index !in list.indices) return

        val total = list.size
        val current = index + 1
        val progressPct = (current * 100) / total

        binding.tvQuizProgress.text = getString(R.string.card_progress_format, current, total)
        binding.progressQuiz.progress = progressPct

        val vocab = list[index]
        binding.tvQuizTopicChip.text = vocab.topic.ifEmpty { "Chung" }
        binding.tvQuizMeaning.text = vocab.meaning

        if (vocab.example.isNullOrEmpty()) {
            binding.tvQuizExampleHint.visibility = View.GONE
        } else {
            binding.tvQuizExampleHint.visibility = View.VISIBLE
            binding.tvQuizExampleHint.text = getString(R.string.example_hint_format, vocab.example)
        }
    }

    private fun showFeedback(isCorrect: Boolean) {
        val list = viewModel.vocabularies.value
        val index = viewModel.currentIndex.value
        if (index !in list.indices) return

        val vocab = list[index]
        speakWord(vocab.word)

        binding.layoutInputActions.visibility = View.GONE
        binding.inputLayoutAnswer.isEnabled = false
        binding.cardFeedback.visibility = View.VISIBLE

        val phoneticText = vocab.phonetic ?: ""
        if (isCorrect) {
            binding.cardFeedback.setCardBackgroundColor(Color.parseColor("#F0FDF4"))
            binding.cardFeedback.strokeColor = Color.parseColor("#BBF7D0")
            binding.tvFeedbackStatus.text = getString(R.string.correct_feedback)
            binding.tvFeedbackStatus.setTextColor(Color.parseColor("#15803D"))
            binding.tvCorrectAnswerDisplay.text = getString(R.string.vocab_phonetic_format, vocab.word, phoneticText)
        } else {
            binding.cardFeedback.setCardBackgroundColor(Color.parseColor("#FEF2F2"))
            binding.cardFeedback.strokeColor = Color.parseColor("#FECACA")
            binding.tvFeedbackStatus.text = getString(R.string.incorrect_feedback)
            binding.tvFeedbackStatus.setTextColor(Color.parseColor("#B91C1C"))

            val userTyped = viewModel.userAnswerText.value
            val displayInfo = if (userTyped.isBlank()) {
                "Đáp án đúng: ${vocab.word} ${vocab.phonetic ?: ""}"
            } else {
                "Bạn nhập: \"$userTyped\" ➔ Đáp án đúng: ${vocab.word} ${vocab.phonetic ?: ""}"
            }
            binding.tvCorrectAnswerDisplay.text = displayInfo
        }
    }

    private fun showResultDialog() {
        if (resultDialog?.isShowing == true) return

        val dialogBinding = DialogFlashcardResultBinding.inflate(layoutInflater)
        val totalCards = viewModel.vocabularies.value.size
        val correctCount = viewModel.correctCount.value
        val accuracyPct = if (totalCards > 0) (correctCount * 100) / totalCards else 0
        val incorrectItems = viewModel.incorrectList.value

        dialogBinding.tvResultTitle.text = getString(R.string.quiz_result_title)
        dialogBinding.tvAccuracyPercent.text = getString(R.string.accuracy_percent_format, accuracyPct)
        dialogBinding.tvScoreText.text = getString(R.string.quiz_score_format, correctCount, totalCards)

        if (incorrectItems.isEmpty() || accuracyPct == 100) {
            dialogBinding.tvAdvice.text = getString(R.string.advice_perfect)
            dialogBinding.tvUnlearnedHeader.visibility = View.GONE
            dialogBinding.rvResultUnlearned.visibility = View.GONE
        } else {
            dialogBinding.tvAdvice.text = getString(R.string.quiz_advice)
            dialogBinding.tvUnlearnedHeader.visibility = View.VISIBLE
            dialogBinding.rvResultUnlearned.visibility = View.VISIBLE

            val missedVocabList = incorrectItems.map { it.vocabulary }
            val resultAdapter = VocabAdapter(
                onSpeakClick = { vocab -> speakWord(vocab.word) }
            )
            dialogBinding.rvResultUnlearned.apply {
                layoutManager = LinearLayoutManager(this@TypingQuizActivity)
                adapter = resultAdapter
            }
            resultAdapter.submitList(missedVocabList)
        }

        dialogBinding.btnRestartStudy.text = getString(R.string.restart_study)
        dialogBinding.btnRestartStudy.setOnClickListener {
            resultDialog?.dismiss()
            binding.edtQuizAnswer.text?.clear()
            binding.cardFeedback.visibility = View.GONE
            binding.layoutInputActions.visibility = View.VISIBLE
            binding.inputLayoutAnswer.isEnabled = true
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