package com.example.vocabularylearningapp

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.view.View
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.vocabularylearningapp.databinding.ActivityTestBinding
import com.example.vocabularylearningapp.databinding.DialogFlashcardResultBinding
import kotlinx.coroutines.launch
import java.util.Locale

class TestActivity : AppCompatActivity(), TextToSpeech.OnInitListener {

    private lateinit var binding: ActivityTestBinding
    private val viewModel: TestViewModel by viewModels()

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

    private var topicFilterArg = "Tất cả"
    private var levelFilterArg = "Tất cả"
    private var questionCountArg = 10

    companion object {
        const val EXTRA_TOPIC_FILTER = "extra_topic_filter"
        const val EXTRA_LEVEL_FILTER = "extra_level_filter"
        const val EXTRA_QUESTION_COUNT = "extra_question_count"

        fun start(context: Context, topicFilter: String, levelFilter: String, questionCount: Int) {
            val intent = Intent(context, TestActivity::class.java).apply {
                putExtra(EXTRA_TOPIC_FILTER, topicFilter)
                putExtra(EXTRA_LEVEL_FILTER, levelFilter)
                putExtra(EXTRA_QUESTION_COUNT, questionCount)
            }
            context.startActivity(intent)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityTestBinding.inflate(layoutInflater)
        setContentView(binding.root)

        topicFilterArg = intent.getStringExtra(EXTRA_TOPIC_FILTER) ?: "Tất cả"
        levelFilterArg = intent.getStringExtra(EXTRA_LEVEL_FILTER) ?: "Tất cả"
        questionCountArg = intent.getIntExtra(EXTRA_QUESTION_COUNT, 10)

        viewModel.initTest(topicFilterArg, levelFilterArg, questionCountArg)

        setupToolbar()
        initTts()
        setupOptionListeners()
        observeViewModel()
    }

    private fun setupToolbar() {
        binding.toolbarTest.title = getString(R.string.test_title)
        binding.toolbarTest.setNavigationOnClickListener {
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
            tts?.speak(word, TextToSpeech.QUEUE_FLUSH, null, "test_activity_tts")
        }
    }

    private fun setupOptionListeners() {
        binding.cardOptionA.setOnClickListener { viewModel.selectOption(0) }
        binding.cardOptionB.setOnClickListener { viewModel.selectOption(1) }
        binding.cardOptionC.setOnClickListener { viewModel.selectOption(2) }
        binding.cardOptionD.setOnClickListener { viewModel.selectOption(3) }

        binding.btnNextTestQuestion.setOnClickListener {
            viewModel.nextQuestion()
        }
    }

    private fun observeViewModel() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.questions.collect { qList ->
                        if (qList.isNotEmpty()) {
                            updateQuestionUI(qList, viewModel.currentIndex.value)
                        }
                    }
                }

                launch {
                    viewModel.currentIndex.collect { index ->
                        updateQuestionUI(viewModel.questions.value, index)
                    }
                }

                launch {
                    viewModel.isAnswered.collect { isAnswered ->
                        if (isAnswered) {
                            highlightOptions(
                                viewModel.questions.value,
                                viewModel.currentIndex.value,
                                viewModel.selectedOptionIndex.value
                            )
                        } else {
                            resetOptionsUI()
                        }
                    }
                }

                launch {
                    viewModel.isTestFinished.collect { isFinished ->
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

    private fun updateQuestionUI(qList: List<TestQuestion>, index: Int) {
        if (qList.isEmpty() || index !in qList.indices) return

        val q = qList[index]
        val current = index + 1
        val total = qList.size
        val progressPct = (current * 100) / total

        binding.tvTestQuestionProgress.text = getString(R.string.test_question_format, current, total)
        binding.progressTest.progress = progressPct

        binding.chipTestTopic.text = q.vocabulary.topic.ifEmpty { "Chung" }
        binding.chipTestLevel.text = q.vocabulary.level.ifEmpty { "A1" }

        binding.tvTestPromptMeaning.text = q.vocabulary.meaning

        val opts = q.options
        binding.tvOptionA.text = getString(R.string.option_a_format, opts.getOrNull(0) ?: "")
        binding.tvOptionB.text = getString(R.string.option_b_format, opts.getOrNull(1) ?: "")
        binding.tvOptionC.text = getString(R.string.option_c_format, opts.getOrNull(2) ?: "")
        binding.tvOptionD.text = getString(R.string.option_d_format, opts.getOrNull(3) ?: "")

        resetOptionsUI()
    }

    private fun resetOptionsUI() {
        val defaultStroke = Color.parseColor("#CBD5E1")
        val defaultBg = Color.parseColor("#FFFFFF")

        listOf(binding.cardOptionA, binding.cardOptionB, binding.cardOptionC, binding.cardOptionD).forEach { card ->
            card.setCardBackgroundColor(defaultBg)
            card.strokeColor = defaultStroke
            card.isEnabled = true
        }

        binding.btnNextTestQuestion.visibility = View.GONE
    }

    private fun highlightOptions(qList: List<TestQuestion>, index: Int, selectedIdx: Int) {
        if (index !in qList.indices) return
        val q = qList[index]

        speakWord(q.vocabulary.word)

        val correctIdx = q.correctIndex
        val cards = listOf(binding.cardOptionA, binding.cardOptionB, binding.cardOptionC, binding.cardOptionD)

        cards.forEachIndexed { i, card ->
            card.isEnabled = false
            when (i) {
                correctIdx -> {
                    card.setCardBackgroundColor(Color.parseColor("#F0FDF4"))
                    card.strokeColor = Color.parseColor("#16A34A")
                }
                selectedIdx -> {
                    card.setCardBackgroundColor(Color.parseColor("#FEF2F2"))
                    card.strokeColor = Color.parseColor("#DC2626")
                }
                else -> {
                    card.setCardBackgroundColor(Color.parseColor("#F8FAFC"))
                    card.strokeColor = Color.parseColor("#E2E8F0")
                }
            }
        }

        binding.btnNextTestQuestion.visibility = View.VISIBLE
    }

    private fun showResultDialog() {
        if (resultDialog?.isShowing == true) return

        val dialogBinding = DialogFlashcardResultBinding.inflate(layoutInflater)
        val total = viewModel.questions.value.size
        val correct = viewModel.correctCount.value
        val accuracyPct = if (total > 0) (correct * 100) / total else 0
        val estLevel = viewModel.calculateEstimatedLevel()
        val incorrectVocab = viewModel.incorrectList.value

        dialogBinding.tvResultTitle.text = getString(R.string.test_result_title)
        dialogBinding.tvAccuracyPercent.text = getString(R.string.accuracy_percent_format, accuracyPct)
        dialogBinding.tvScoreText.text = getString(R.string.test_score_format, correct, total)

        val adviceMsg = "${getString(R.string.estimated_level_format, estLevel)}\n" +
                if (accuracyPct >= 80) "Khả năng ghi nhớ đa chủ đề của bạn rất xuất sắc! 🎉"
                else "Hãy tiếp tục ôn luyện các từ chưa thuộc bên dưới nhé! 💪"

        dialogBinding.tvAdvice.text = adviceMsg

        if (incorrectVocab.isEmpty()) {
            dialogBinding.tvUnlearnedHeader.visibility = View.GONE
            dialogBinding.rvResultUnlearned.visibility = View.GONE
        } else {
            dialogBinding.tvUnlearnedHeader.visibility = View.VISIBLE
            dialogBinding.rvResultUnlearned.visibility = View.VISIBLE

            val resultAdapter = VocabAdapter(
                onSpeakClick = { vocab -> speakWord(vocab.word) }
            )
            dialogBinding.rvResultUnlearned.apply {
                layoutManager = LinearLayoutManager(this@TestActivity)
                adapter = resultAdapter
            }
            resultAdapter.submitList(incorrectVocab)
        }

        dialogBinding.btnRestartStudy.text = getString(R.string.restart_study)
        dialogBinding.btnRestartStudy.setOnClickListener {
            resultDialog?.dismiss()
            viewModel.restartTest(topicFilterArg, levelFilterArg, questionCountArg)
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