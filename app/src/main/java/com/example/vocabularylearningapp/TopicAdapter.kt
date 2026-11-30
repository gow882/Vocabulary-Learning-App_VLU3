package com.example.vocabularylearningapp

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.vocabularylearningapp.databinding.ItemTopicBinding

class TopicAdapter(
    private val onStartStudyClick: (TopicProgress) -> Unit,
    private val onStartTypeQuizClick: (TopicProgress) -> Unit
) : ListAdapter<TopicProgress, TopicAdapter.TopicViewHolder>(TopicDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TopicViewHolder {
        val binding = ItemTopicBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return TopicViewHolder(binding)
    }

    override fun onBindViewHolder(holder: TopicViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class TopicViewHolder(
        private val binding: ItemTopicBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(item: TopicProgress) {
            val context = binding.root.context
            binding.tvTopicName.text = item.topicName
            binding.tvTopicProgress.text = context.getString(
                R.string.topic_progress_format,
                item.learnedCount,
                item.totalCount,
                item.progressPercentage
            )
            binding.progressTopic.progress = item.progressPercentage

            binding.btnStartStudy.setOnClickListener {
                onStartStudyClick(item)
            }

            binding.btnStartTypeQuiz.setOnClickListener {
                onStartTypeQuizClick(item)
            }

            binding.root.setOnClickListener {
                onStartStudyClick(item)
            }
        }
    }

    private class TopicDiffCallback : DiffUtil.ItemCallback<TopicProgress>() {
        override fun areItemsTheSame(oldItem: TopicProgress, newItem: TopicProgress): Boolean {
            return oldItem.topicName == newItem.topicName
        }

        override fun areContentsTheSame(oldItem: TopicProgress, newItem: TopicProgress): Boolean {
            return oldItem == newItem
        }
    }
}