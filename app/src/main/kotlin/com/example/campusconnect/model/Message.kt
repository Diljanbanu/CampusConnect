package com.example.campusconnect.model

import com.google.firebase.database.PropertyName

data class Message(
    var messageId: String? = null,
    var senderId: String? = null,
    var receiverId: String? = null,
    var message: String? = null,
    var fileUrl: String? = null,
    var fileName: String? = null,
    var fileSize: String? = null,
    var timestamp: Long? = null,
    var status: Int? = 1, // 1: Sent, 2: Delivered, 3: Seen
    var seenAt: Long? = null,
    var type: String? = "text",
    
    @get:PropertyName("deleted")
    @set:PropertyName("deleted")
    var deleted: Boolean? = false,
    
    var deletedFor: String? = null,
    
    @get:PropertyName("forwarded")
    @set:PropertyName("forwarded")
    var forwarded: Boolean? = false
)
