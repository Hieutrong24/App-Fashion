package com.example.ungdungbanthoitrang.activity;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertEquals;

public class SupportConversationSummaryTest {
    @Test
    public void buildsTwoCustomerRowsAndUsesLatestMessageForOrdering() {
        Map<String, Map<String, Object>> tickets = new HashMap<>();
        tickets.put("ticket-a", map("userId", "customer-a", "status", "MOI", "createdAt", 9000L));
        tickets.put("ticket-b", map("userId", "customer-b", "status", "DANG_XU_LY", "createdAt", 1000L));

        Map<String, Map<String, Object>> accounts = new HashMap<>();
        String longCustomerName = "Nguyễn Thị Minh Khai Nguyễn";
        accounts.put("customer-a", map("name", longCustomerName, "avatar", "https://example.test/a.jpg"));
        accounts.put("customer-b", map("name", ""));

        List<Map<String, Object>> messages = Arrays.asList(
                map("ticketId", "ticket-a", "senderId", "customer-a", "text", "Tin trước",
                        "createdAt", 2000L, "read", true),
                map("ticketId", "ticket-a", "senderId", "customer-a", "text", "Tin nhắn mới nhất",
                        "createdAt", 3000L, "read", false),
                map("ticketId", "ticket-b", "senderId", "customer-b", "text", "Xin chào",
                        "createdAt", 2500L, "read", false)
        );

        Map<String, SupportConversationSummary> result =
                SupportConversationSummary.build(tickets, messages, accounts, "admin");

        assertEquals(longCustomerName, result.get("ticket-a").customerName);
        assertEquals("Tin nhắn mới nhất", result.get("ticket-a").preview);
        assertEquals(1, result.get("ticket-a").unreadCount);
        assertEquals("Khách hàng", result.get("ticket-b").customerName);
        assertEquals("", result.get("ticket-b").avatarUrl);
        assertEquals("Đang xử lý", result.get("ticket-b").statusLabel);
        assertEquals("ticket-a", latestTicketId(result));
    }

    @Test
    public void showsLatestAdminMessageWithoutCountingItUnread() {
        Map<String, Map<String, Object>> tickets = new HashMap<>();
        tickets.put("ticket", map("userId", "customer", "status", "DA_DONG", "createdAt", 1000L));
        List<Map<String, Object>> messages = new ArrayList<>();
        messages.add(map("ticketId", "ticket", "senderId", "admin", "text", "Đã phản hồi",
                "createdAt", 2000L, "read", false));

        SupportConversationSummary summary = SupportConversationSummary
                .build(tickets, messages, new HashMap<>(), "admin").get("ticket");

        assertEquals("Đã phản hồi", summary.preview);
        assertEquals(0, summary.unreadCount);
        assertEquals("Đã đóng", summary.statusLabel);
    }

    @Test
    public void usesEmptyConversationPreviewWhenThereAreNoMessages() {
        Map<String, Map<String, Object>> tickets = new HashMap<>();
        tickets.put("ticket", map("userId", "customer", "status", "MOI", "createdAt", 1000L));

        SupportConversationSummary summary = SupportConversationSummary
                .build(tickets, new ArrayList<>(), new HashMap<>(), "admin").get("ticket");

        assertEquals("Chưa có tin nhắn", summary.preview);
        assertEquals("Khách hàng", summary.customerName);
    }

    private String latestTicketId(Map<String, SupportConversationSummary> conversations) {
        String latest = null;
        long latestAt = Long.MIN_VALUE;
        for (Map.Entry<String, SupportConversationSummary> entry : conversations.entrySet()) {
            if (entry.getValue().sortTime > latestAt) {
                latestAt = entry.getValue().sortTime;
                latest = entry.getKey();
            }
        }
        return latest;
    }

    private static Map<String, Object> map(Object... pairs) {
        Map<String, Object> values = new HashMap<>();
        for (int i = 0; i < pairs.length; i += 2) {
            values.put((String) pairs[i], pairs[i + 1]);
        }
        return values;
    }
}
