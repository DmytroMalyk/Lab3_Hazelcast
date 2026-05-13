package com.micro.counter;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/counter")
public class CounterController {

    private static final Logger log = LoggerFactory.getLogger(CounterController.class);

    private final TransactionRepository repo;

    public CounterController(TransactionRepository repo) {
        this.repo = repo;
    }

    // POST /counter  body: {"uuid":"...", "msg":"..."}
    @PostMapping
    public ResponseEntity<Map<String, String>> addTransaction(@RequestBody Map<String, String> body) {
        String uuid = body.get("uuid");
        String msg  = body.get("msg");

        if (repo.existsById(uuid)) {
            log.info("[counter-service] DUPLICATE uuid={} — ignored", uuid);
            return ResponseEntity.ok(Map.of("status", "duplicate", "uuid", uuid));
        }
        repo.save(new Transaction(uuid, msg));
        log.info("[counter-service] Saved uuid={}  msg='{}'", uuid, msg);
        return ResponseEntity.ok(Map.of("status", "saved", "uuid", uuid));
    }

    // GET /counter
    @GetMapping
    public ResponseEntity<Map<String, Object>> getTransactions() {
        List<String> messages = repo.findAll().stream()
                .map(Transaction::getMessage)
                .toList();
        log.info("[counter-service] GET → {} transaction(s)", messages.size());
        return ResponseEntity.ok(Map.of("count", messages.size(), "transactions", messages));
    }
}
