package com.micro.messages;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
public class MessagesController {

    private static final Logger log = LoggerFactory.getLogger(MessagesController.class);

    @GetMapping("/messages")
    public Map<String, String> getMessages() {
        log.info("[messages-service] GET /messages called");
        return Map.of("message", "not implemented yet");
    }
}
