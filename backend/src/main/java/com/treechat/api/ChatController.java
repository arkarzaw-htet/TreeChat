package com.treechat.api;

import static com.treechat.api.ChatModels.*;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class ChatController {
    private final ChatStore store;
    private final AiReplyService ai;

    public ChatController(ChatStore store, AiReplyService ai) { this.store = store; this.ai = ai; }

    @GetMapping("/chats")
    public List<Chat> listChats() { return store.listChats(); }

    @PostMapping("/chats")
    @ResponseStatus(HttpStatus.CREATED)
    public Chat createChat(@RequestBody(required = false) CreateChatRequest request) {
        return store.createChat(request == null ? null : request.title());
    }

    @GetMapping("/chats/{chatId}/tree")
    public ChatTree chatTree(@PathVariable String chatId) { return store.tree(chatId); }

    @GetMapping("/nodes/{nodeId}/messages")
    public List<Message> nodeMessages(@PathVariable String nodeId) { return store.messages(nodeId); }

    @PostMapping("/nodes/{nodeId}/messages")
    @ResponseStatus(HttpStatus.CREATED)
    public SendMessageResponse sendMessage(@PathVariable String nodeId, @Valid @RequestBody SendMessageRequest request) {
        requireContent(request.content());
        var user = store.addUserMessage(nodeId, request.content().trim());
        var assistant = store.addAssistantMessage(nodeId, ai.replyFor(nodeId));
        return new SendMessageResponse(user, assistant);
    }

    @PostMapping("/nodes/{parentId}/children")
    @ResponseStatus(HttpStatus.CREATED)
    public Node createChild(@PathVariable String parentId, @Valid @RequestBody CreateChildRequest request) {
        requireContent(request.question()); requireContent(request.selectedText());
        return store.createChild(parentId, request.sourceMessageId(), request.selectedText().trim(), request.question().trim());
    }

    private void requireContent(String value) { if (value == null || value.isBlank()) throw new IllegalArgumentException("Content cannot be blank"); }
}
