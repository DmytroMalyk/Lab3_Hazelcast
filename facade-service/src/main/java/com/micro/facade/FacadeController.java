package com.micro.facade;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/messages")
public class FacadeController {

    private static final Logger log = LoggerFactory.getLogger(FacadeController.class);

    private final FacadeService facadeService;

    public FacadeController(FacadeService facadeService) {
        this.facadeService = facadeService;
    }

    // POST /messages  body: { "msg": "..." }
    @PostMapping
    public ResponseEntity<Map<String, String>> postMessage(@RequestBody Map<String, String> body) {
        String msg  = body.get("msg");
        String uuid = body.containsKey("uuid") ? body.get("uuid") : UUID.randomUUID().toString();
        log.info("[facade-service] POST  uuid={}  msg='{}'", uuid, msg);

        try {
            facadeService.logMessage(uuid, msg);
            return ResponseEntity.ok(Map.of("uuid", uuid, "msg", msg, "status", "logged"));
        } catch (RuntimeException e) {
            return ResponseEntity.status(503).body(Map.of("error", e.getMessage()));
        }
    }

    // GET /messages
    @GetMapping
    public ResponseEntity<Map<String, String>> getMessages() {
        log.info("[facade-service] GET /messages");
        String logged   = facadeService.fetchLoggedMessages();
        String statik   = facadeService.fetchStaticMessage();
        String combined = logged + " | " + statik;
        log.info("[facade-service] Returning: {}", combined);
        return ResponseEntity.ok(Map.of("messages", combined));
    }
}
