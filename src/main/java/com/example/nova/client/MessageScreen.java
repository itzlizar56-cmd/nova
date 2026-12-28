package com.example.nova.client;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

// Chat history, kept until Minecraft is closed
public class MessageScreen {
    static final String TAG = "[Nova msg] ";
    private static final Map<String, List<String>> CHATS = new HashMap<>();

    static void add(String friend, String line) {
        CHATS.computeIfAbsent(friend.toLowerCase(), k -> new ArrayList<>()).add(line);
    }

    static List<String> get(String friend) {
        return CHATS.getOrDefault(friend.toLowerCase(), List.of());
    }
}
