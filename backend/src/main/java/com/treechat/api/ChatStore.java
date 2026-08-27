package com.treechat.api;

import static com.treechat.api.ChatModels.*;

import java.time.Instant;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Service;

/** In-memory persistence boundary. Replace this class with a repository implementation when adding a database. */
@Service
public class ChatStore {
    private final Map<String, Chat> chats = new ConcurrentHashMap<>();
    private final Map<String, Node> nodes = new ConcurrentHashMap<>();
    private final Map<String, List<Message>> messages = new ConcurrentHashMap<>();

    public List<Chat> listChats() {
        return chats.values().stream().sorted(Comparator.comparing(Chat::updatedAt).reversed()).toList();
    }

    public synchronized Chat createChat(String requestedTitle) {
        var chatId = UUID.randomUUID().toString(); var rootId = UUID.randomUUID().toString(); var time = Instant.now();
        var title = requestedTitle == null || requestedTitle.isBlank() ? "New conversation" : requestedTitle.trim();
        var chat = new Chat(chatId, title, rootId, time, time);
        chats.put(chatId, chat);
        nodes.put(rootId, new Node(rootId, chatId, null, null, null, "New conversation", List.of()));
        messages.put(rootId, new ArrayList<>());
        return chat;
    }

    public ChatTree tree(String chatId) {
        var chat = chat(chatId);
        return new ChatTree(chat, nodes.values().stream().filter(node -> node.chatId().equals(chatId)).toList());
    }

    public List<Message> messages(String nodeId) { node(nodeId); return List.copyOf(messages.get(nodeId)); }
    public Node node(String nodeId) { return Optional.ofNullable(nodes.get(nodeId)).orElseThrow(() -> new NoSuchElementException("Node not found: " + nodeId)); }
    public Chat chat(String chatId) { return Optional.ofNullable(chats.get(chatId)).orElseThrow(() -> new NoSuchElementException("Chat not found: " + chatId)); }

    public List<Node> nodePath(String nodeId) {
        List<Node> path = new ArrayList<>();
        Node current = node(nodeId);
        while (current != null) {
            path.add(current);
            if (current.parentNodeId() == null) {
                break;
            }
            current = nodes.get(current.parentNodeId());
        }
        Collections.reverse(path);
        return List.copyOf(path);
    }

    public synchronized Message addUserMessage(String nodeId, String content) {
        var node = node(nodeId); var message = new Message(UUID.randomUUID().toString(), nodeId, Role.user, content, Instant.now());
        messages.get(nodeId).add(message); updateChat(node, content); return message;
    }

    public synchronized Message addAssistantMessage(String nodeId, String content) {
        var node = node(nodeId); var message = new Message(UUID.randomUUID().toString(), nodeId, Role.assistant, content, Instant.now());
        messages.get(nodeId).add(message); updateChat(node, null); return message;
    }

    public synchronized Node createChild(String parentId, String sourceMessageId, String selectedText, String question) {
        var parent = node(parentId); var childId = UUID.randomUUID().toString();
        var child = new Node(childId, parent.chatId(), parentId, sourceMessageId, selectedText, question, List.of());
        nodes.put(childId, child); messages.put(childId, new ArrayList<>());
        nodes.put(parentId, new Node(parent.id(), parent.chatId(), parent.parentNodeId(), parent.sourceMessageId(), parent.selectedText(), parent.question(), append(parent.childIds(), childId)));
        updateChat(parent, question); return child;
    }

    private List<String> append(List<String> items, String item) { var result = new ArrayList<>(items); result.add(item); return List.copyOf(result); }
    private void updateChat(Node node, String possibleTitle) {
        var chat = chat(node.chatId()); var title = chat.title();
        if (node.parentNodeId() == null && "New conversation".equals(title) && possibleTitle != null && !possibleTitle.isBlank()) title = possibleTitle.substring(0, Math.min(42, possibleTitle.length()));
        chats.put(chat.id(), new Chat(chat.id(), title, chat.rootNodeId(), chat.createdAt(), Instant.now()));
    }
}
