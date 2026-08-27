package com.treechat.api;

import java.time.Instant;
import java.util.List;

public final class ChatModels {
    private ChatModels() { }

    public record Chat(String id, String title, String rootNodeId, Instant createdAt, Instant updatedAt) { }
    public record Node(String id, String chatId, String parentNodeId, String sourceMessageId, String selectedText, String question, List<String> childIds) { }
    public record Message(String id, String nodeId, Role role, String content, Instant createdAt) { }
    public enum Role { user, assistant }

    public record CreateChatRequest(String title) { }
    public record SendMessageRequest(String content) { }
    public record CreateChildRequest(String sourceMessageId, String selectedText, String question) { }
    public record ChatTree(Chat chat, List<Node> nodes) { }
    public record SendMessageResponse(Message user, Message assistant) { }
}
