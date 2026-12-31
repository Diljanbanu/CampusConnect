package com.example.campusconnect.view.adapter

import android.app.AlertDialog
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.recyclerview.widget.RecyclerView
import com.example.campusconnect.R
import com.example.campusconnect.databinding.ItemDateHeaderBinding
import com.example.campusconnect.databinding.ItemMessageReceivedBinding
import com.example.campusconnect.databinding.ItemMessageSentBinding
import com.example.campusconnect.model.ChatListItem
import com.example.campusconnect.model.Message
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase
import java.text.SimpleDateFormat
import java.util.*

class MessageAdapter(
    private val itemList: List<ChatListItem>,
    private val chatRoomId: String,
    private val onForwardClick: (Message) -> Unit
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    private val VIEW_TYPE_SENT = 1
    private val VIEW_TYPE_RECEIVED = 2
    private val VIEW_TYPE_DATE = 3

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return when (viewType) {
            VIEW_TYPE_SENT -> SentViewHolder(ItemMessageSentBinding.inflate(inflater, parent, false))
            VIEW_TYPE_RECEIVED -> ReceivedViewHolder(ItemMessageReceivedBinding.inflate(inflater, parent, false))
            else -> DateViewHolder(ItemDateHeaderBinding.inflate(inflater, parent, false))
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        if (position >= itemList.size) return
        val item = itemList[position]

        when (holder) {
            is DateViewHolder -> {
                if (item is ChatListItem.DateHeader) {
                    holder.binding.tvDateHeader.text = item.date
                }
            }
            is SentViewHolder -> {
                if (item is ChatListItem.MessageItem) {
                    bindSentMessage(holder, item.message, position == itemList.size - 1)
                }
            }
            is ReceivedViewHolder -> {
                if (item is ChatListItem.MessageItem) {
                    bindReceivedMessage(holder, item.message)
                }
            }
        }
    }

    private fun bindSentMessage(holder: SentViewHolder, message: Message, isLast: Boolean) {
        val binding = holder.binding
        val context = holder.itemView.context
        
        binding.tvForwardedLabel.visibility = if (message.forwarded == true) View.VISIBLE else View.GONE
        
        if (message.deleted == true) {
            binding.tvMessage.visibility = View.VISIBLE
            binding.cardImage.visibility = View.GONE
            binding.llFileContainer.visibility = View.GONE
            binding.tvMessage.text = "This message was deleted"
            binding.tvMessage.alpha = 0.5f
            holder.itemView.setOnLongClickListener(null)
        } else {
            binding.tvMessage.alpha = 1.0f
            renderMessageContent(message, binding.tvMessage, binding.cardImage, binding.ivImage, binding.llFileContainer, binding.tvFileName, binding.tvFileSize, context)
            
            holder.itemView.setOnLongClickListener {
                showOptionsDialog(context, message)
                true
            }
        }

        binding.tvTimestamp.text = formatTime(message.timestamp)

        if (isLast && (message.status ?: 1) == 3) {
            binding.tvSeenStatus.visibility = View.VISIBLE
            binding.tvSeenStatus.text = formatSeenStatus(message.seenAt)
        } else {
            binding.tvSeenStatus.visibility = View.GONE
        }

        when (message.status ?: 1) {
            3 -> {
                binding.ivMessageTicks.setImageResource(R.drawable.ic_double_tick)
                binding.ivMessageTicks.setColorFilter(context.getColor(R.color.unread_green))
            }
            2 -> {
                binding.ivMessageTicks.setImageResource(R.drawable.ic_double_tick)
                binding.ivMessageTicks.setColorFilter(0xFF757575.toInt())
            }
            else -> {
                binding.ivMessageTicks.setImageResource(R.drawable.copy)
                binding.ivMessageTicks.setColorFilter(0xFF757575.toInt())
            }
        }
    }

    private fun bindReceivedMessage(holder: ReceivedViewHolder, message: Message) {
        val binding = holder.binding
        val context = holder.itemView.context
        
        binding.tvForwardedLabel.visibility = if (message.forwarded == true) View.VISIBLE else View.GONE

        if (message.deleted == true) {
            binding.tvMessage.visibility = View.VISIBLE
            binding.cardImage.visibility = View.GONE
            binding.llFileContainer.visibility = View.GONE
            binding.tvMessage.text = "This message was deleted"
            binding.tvMessage.alpha = 0.5f
        } else {
            binding.tvMessage.alpha = 1.0f
            renderMessageContent(message, binding.tvMessage, binding.cardImage, binding.ivImage, binding.llFileContainer, binding.tvFileName, binding.tvFileSize, context)
            
            holder.itemView.setOnLongClickListener {
                showOptionsDialog(context, message)
                true
            }
        }
        binding.tvTimestamp.text = formatTime(message.timestamp)
    }

    private fun renderMessageContent(
        message: Message, 
        tvMsg: View, 
        cardImg: View, 
        ivImg: android.widget.ImageView, 
        fileCont: View,
        tvFileName: android.widget.TextView,
        tvFileSize: android.widget.TextView,
        context: Context
    ) {
        when (message.type) {
            "image" -> {
                tvMsg.visibility = View.GONE
                fileCont.visibility = View.GONE
                cardImg.visibility = View.VISIBLE
                
                // Using safer BitmapFactory logic to avoid Glide potential classpath issues
                if (!message.fileUrl.isNullOrEmpty() && message.fileUrl!!.startsWith("data:image")) {
                     try {
                        val base64 = message.fileUrl!!.substringAfter("base64,")
                        val decodedByte = Base64.decode(base64, Base64.DEFAULT)
                        ivImg.setImageBitmap(BitmapFactory.decodeByteArray(decodedByte, 0, decodedByte.size))
                    } catch (e: Exception) {
                        ivImg.setImageResource(R.drawable.ic_profile_placeholder)
                    }
                } else if (!message.message.isNullOrEmpty() && message.message!!.length > 100) {
                    try {
                        val decodedByte = Base64.decode(message.message, Base64.DEFAULT)
                        ivImg.setImageBitmap(BitmapFactory.decodeByteArray(decodedByte, 0, decodedByte.size))
                    } catch (e: Exception) {
                        ivImg.setImageResource(R.drawable.ic_profile_placeholder)
                    }
                } else {
                    // Fallback to placeholder if it's a remote URL and Glide is missing
                    // or better, try to use a simple image loader if available.
                    ivImg.setImageResource(R.drawable.ic_profile_placeholder)
                }
            }
            "pdf", "file", "document" -> {
                tvMsg.visibility = View.GONE
                cardImg.visibility = View.GONE
                fileCont.visibility = View.VISIBLE
                tvFileName.text = message.fileName ?: "Document"
                tvFileSize.text = message.fileSize ?: ""
                fileCont.setOnClickListener { openFile(context, message.fileUrl) }
            }
            else -> {
                tvMsg.visibility = View.VISIBLE
                cardImg.visibility = View.GONE
                fileCont.visibility = View.GONE
                if (tvMsg is android.widget.TextView) tvMsg.text = message.message ?: ""
            }
        }
    }

    private fun formatTime(timestamp: Long?): String {
        if (timestamp == null) return "00:00"
        return SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date(timestamp))
    }

    private fun openFile(context: Context, url: String?) {
        if (url.isNullOrEmpty()) return
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
            context.startActivity(intent)
        } catch (e: Exception) {
            Toast.makeText(context, "Cannot open file", Toast.LENGTH_SHORT).show()
        }
    }

    private fun formatSeenStatus(seenAt: Long?): String {
        if (seenAt == null) return "seen"
        val diff = System.currentTimeMillis() - seenAt
        val mins = diff / (1000 * 60)
        return when {
            mins < 1 -> "seen just now"
            mins < 60 -> "seen ${mins}m ago"
            else -> "seen " + SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date(seenAt))
        }
    }

    private fun showOptionsDialog(context: Context, message: Message) {
        val options = arrayOf("Copy Text", "Forward", "Delete")
        AlertDialog.Builder(context)
            .setItems(options) { _, which ->
                when (which) {
                    0 -> copyToClipboard(context, message.message ?: "")
                    1 -> onForwardClick(message)
                    2 -> showDeleteOptions(context, message)
                }
            }.show()
    }

    private fun copyToClipboard(context: Context, text: String) {
        if (text.isEmpty()) return
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("CC_MSG", text))
        Toast.makeText(context, "Copied", Toast.LENGTH_SHORT).show()
    }

    private fun showDeleteOptions(context: Context, message: Message) {
        val options = arrayOf("Delete for me", "Delete for everyone", "Cancel")
        AlertDialog.Builder(context)
            .setTitle("Delete Message")
            .setItems(options) { _, which ->
                when (which) {
                    0 -> deleteForMe(message)
                    1 -> deleteForEveryone(message)
                }
            }.show()
    }

    private fun deleteForMe(message: Message) {
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return
        val mid = message.messageId ?: return
        FirebaseDatabase.getInstance().reference.child("Chats").child(chatRoomId)
            .child(mid).child("deletedFor").setValue(uid)
    }

    private fun deleteForEveryone(message: Message) {
        val mid = message.messageId ?: return
        FirebaseDatabase.getInstance().reference.child("Chats").child(chatRoomId)
            .child(mid).child("deleted").setValue(true)
    }

    override fun getItemViewType(position: Int): Int {
        if (position >= itemList.size) return VIEW_TYPE_DATE
        return when (val item = itemList[position]) {
            is ChatListItem.DateHeader -> VIEW_TYPE_DATE
            is ChatListItem.MessageItem -> {
                if (FirebaseAuth.getInstance().currentUser?.uid == item.message.senderId) VIEW_TYPE_SENT else VIEW_TYPE_RECEIVED
            }
        }
    }

    override fun getItemCount(): Int = itemList.size

    class SentViewHolder(val binding: ItemMessageSentBinding) : RecyclerView.ViewHolder(binding.root)
    class ReceivedViewHolder(val binding: ItemMessageReceivedBinding) : RecyclerView.ViewHolder(binding.root)
    class DateViewHolder(val binding: ItemDateHeaderBinding) : RecyclerView.ViewHolder(binding.root)
}
