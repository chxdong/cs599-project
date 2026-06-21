package com.cs599.legalassistant.service;

import com.cs599.legalassistant.dto.MemorySnapshot;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class SessionMemoryService {
    private final Map<String, SessionMemory> sessions = new ConcurrentHashMap<>();

    public MemorySnapshot getSnapshot(String sessionId) {
        String resolvedSessionId = normalizeSessionId(sessionId);
        SessionMemory memory = sessions.computeIfAbsent(resolvedSessionId, SessionMemory::new);
        return memory.toSnapshot();
    }

    public MemorySnapshot appendUserQuestion(String sessionId, String question) {
        String resolvedSessionId = normalizeSessionId(sessionId);
        SessionMemory memory = sessions.computeIfAbsent(resolvedSessionId, SessionMemory::new);
        memory.appendQuestion(question);
        return memory.toSnapshot();
    }

    public int activeSessionCount() {
        return sessions.size();
    }

    private String normalizeSessionId(String sessionId) {
        if (sessionId == null || sessionId.isBlank()) {
            return "session-" + UUID.randomUUID();
        }
        return sessionId.trim();
    }

    private static final class SessionMemory {
        private static final int MAX_RECENT_QUESTIONS = 6;

        private final String sessionId;
        private final Deque<String> recentQuestions = new ArrayDeque<>();
        private LocalDateTime lastUpdated = LocalDateTime.now();

        private SessionMemory(String sessionId) {
            this.sessionId = sessionId;
        }

        private void appendQuestion(String question) {
            if (question == null || question.isBlank()) {
                return;
            }
            if (recentQuestions.size() >= MAX_RECENT_QUESTIONS) {
                recentQuestions.removeFirst();
            }
            recentQuestions.addLast(question.trim());
            lastUpdated = LocalDateTime.now();
        }

        private MemorySnapshot toSnapshot() {
            List<String> questions = new ArrayList<>(recentQuestions);
            String summary;
            if (questions.isEmpty()) {
                summary = "当前会话暂无历史问题。";
            } else {
                summary = "最近咨询主题：" + String.join("；", questions.subList(Math.max(0, questions.size() - 3), questions.size()));
            }
            return new MemorySnapshot(sessionId, summary, questions);
        }
    }
}
