package com.example.ungdungbanthoitrang.activity;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

final class SupportConversationSummary {
    final String customerName;
    final String avatarUrl;
    final String preview;
    final long latestMessageAt;
    final long sortTime;
    final int unreadCount;
    final String statusLabel;

    private SupportConversationSummary(String customerName, String avatarUrl, String preview,
                                       long latestMessageAt, long sortTime, int unreadCount,
                                       String statusLabel) {
        this.customerName = customerName;
        this.avatarUrl = avatarUrl;
        this.preview = preview;
        this.latestMessageAt = latestMessageAt;
        this.sortTime = sortTime;
        this.unreadCount = unreadCount;
        this.statusLabel = statusLabel;
    }

    static Map<String, SupportConversationSummary> build(
            Map<String, Map<String, Object>> tickets,
            List<Map<String, Object>> messages,
            Map<String, Map<String, Object>> accounts,
            String adminId) {
        Map<String, MessageSummary> latestByTicket = new HashMap<>();
        for (Map<String, Object> message : messages) {
            String ticketId = string(message, "ticketId");
            if (ticketId.isEmpty()) continue;

            MessageSummary summary = latestByTicket.get(ticketId);
            if (summary == null) {
                summary = new MessageSummary();
                latestByTicket.put(ticketId, summary);
            }
            long createdAt = (long) number(message, "createdAt");
            if (summary.latestData == null || createdAt >= summary.latestAt) {
                summary.latestAt = createdAt;
                summary.latestData = message;
            }
            String senderId = string(message, "senderId");
            if (!bool(message, "read")
                    && (adminId == null || !adminId.equals(senderId))) {
                summary.unreadCount++;
            }
        }

        Map<String, SupportConversationSummary> result = new HashMap<>();
        for (Map.Entry<String, Map<String, Object>> ticket : tickets.entrySet()) {
            Map<String, Object> ticketData = ticket.getValue();
            String userId = string(ticketData, "userId");
            Map<String, Object> account = accounts.get(userId);
            String name = account == null ? "" : firstNonEmpty(account, "name", "fullName", "hoTen");
            if (name.isEmpty()) name = "Khách hàng";

            MessageSummary latest = latestByTicket.get(ticket.getKey());
            String preview = "Chưa có tin nhắn";
            long latestAt = 0L;
            int unreadCount = 0;
            if (latest != null && latest.latestData != null) {
                preview = string(latest.latestData, "text").trim();
                if (preview.isEmpty()) preview = "Tin nhắn mới";
                latestAt = latest.latestAt;
                unreadCount = latest.unreadCount;
            }
            long sortTime = latestAt > 0
                    ? latestAt : (long) number(ticketData, "createdAt");
            String status = supportStatusLabel(string(ticketData, "status"));
            String avatar = account == null ? ""
                    : firstNonEmpty(account, "avatar", "avatarUrl", "imageUrl", "image_url");
            result.put(ticket.getKey(), new SupportConversationSummary(
                    name, avatar, preview, latestAt, sortTime, unreadCount, status));
        }
        return result;
    }

    private static String supportStatusLabel(String status) {
        String normalized = status == null ? "" : status.trim().toUpperCase(java.util.Locale.ROOT);
        if ("DA_DONG".equals(normalized) || "ĐÃ ĐÓNG".equals(normalized)
                || "CLOSED".equals(normalized) || "CLOSE".equals(normalized)) {
            return "Đã đóng";
        }
        if ("DANG_XU_LY".equals(normalized) || "ĐANG XỬ LÝ".equals(normalized)
                || "IN_PROGRESS".equals(normalized) || "PROCESSING".equals(normalized)) {
            return "Đang xử lý";
        }
        return "Mới";
    }

    private static String firstNonEmpty(Map<String, Object> data, String... keys) {
        for (String key : keys) {
            String value = string(data, key).trim();
            if (!value.isEmpty()) return value;
        }
        return "";
    }

    private static String string(Map<String, Object> data, String key) {
        Object value = data == null ? null : data.get(key);
        return value == null ? "" : value.toString();
    }

    private static double number(Map<String, Object> data, String key) {
        Object value = data == null ? null : data.get(key);
        return value instanceof Number ? ((Number) value).doubleValue() : 0d;
    }

    private static boolean bool(Map<String, Object> data, String key) {
        return data != null && Boolean.TRUE.equals(data.get(key));
    }

    private static final class MessageSummary {
        private Map<String, Object> latestData;
        private long latestAt;
        private int unreadCount;
    }
}
