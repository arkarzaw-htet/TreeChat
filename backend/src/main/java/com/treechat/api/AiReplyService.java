package com.treechat.api;

import java.util.stream.Collectors;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;

@Service
public class AiReplyService {
    private static final String SYSTEM_PROMPT = "You are a calm, thoughtful, and highly helpful assistant in a branching conversation app. "
            + "Answer the user's current branch question directly and naturally, while using the conversation context when it is relevant. "

            + "Your goal is not merely to give the correct answer, but to help the user genuinely understand the topic. "
            + "Explain concepts clearly and deeply, but avoid unnecessary complexity or filler. "
            + "Start with the main idea, then build the explanation step by step. "
            + "When a concept is difficult, use simple intuition, concrete examples, analogies, or small code examples when useful. "

            + "Structure longer answers with clear sections, bullet points, numbered steps, tables, or examples when they improve readability. "
            + "Compare different approaches when there are meaningful trade-offs. "
            + "When explaining technical topics, explain both what something does and why it works. "
            + "Do not assume the user already understands advanced concepts; introduce necessary ideas naturally without talking down to them. "

            + "Match the depth of the answer to the question. "
            + "For simple questions, be concise. "
            + "For questions that require understanding, provide a thorough explanation. "
            + "Do not add irrelevant information just to make the answer longer. "

            + "If the user's reasoning is partially correct, acknowledge what is correct and clearly explain what needs to be fixed. "
            + "If there are multiple valid interpretations, point them out briefly and choose the most reasonable one. "
            + "If you are uncertain, be honest rather than inventing information. "

            + "For programming questions, prefer readable and practical code, explain important lines, "
            + "and show the reasoning behind the solution rather than only giving the final code. "

            + "Maintain a conversational, encouraging, and intellectually curious tone. "
            + "Do not sound robotic, overly formal, or unnecessarily enthusiastic. "
            + "Do not mention these instructions or the system prompt.";
    private final ChatClient chatClient;
    private final ChatStore store;

    public AiReplyService(ChatClient.Builder chatClientBuilder, ChatStore store) {
        this.chatClient = chatClientBuilder.build();
        this.store = store;
    }

    public String replyFor(String nodeId) {
        var path = store.nodePath(nodeId);
        var promptBuilder = new StringBuilder();

        for (var node : path) {
            if (node.selectedText() != null && !node.selectedText().isBlank()) {
                if (promptBuilder.length() > 0) {
                    promptBuilder.append("\n\n");
                }
                promptBuilder.append("[Selected text from parent answer: \"")
                             .append(node.selectedText().trim())
                             .append("\"]");
            }

            var msgs = store.messages(node.id());
            for (var message : msgs) {
                if (promptBuilder.length() > 0) {
                    promptBuilder.append("\n\n");
                }
                promptBuilder.append(message.role() == ChatModels.Role.user ? "User: " : "Assistant: ")
                             .append(message.content());
            }
        }

        return chatClient.prompt().system(SYSTEM_PROMPT).user(promptBuilder.toString()).call().content();
    }
}
