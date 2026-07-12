package org.example._k5felix_liden.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/demo/ai")
public class AiDemoController {

    @PostMapping("/timeout")
    public ResponseEntity<String> timeout() throws InterruptedException {
        Thread.sleep(3000);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_JSON)
                .body("""
                        {"summary":"Slow demo response.","category":"OTHER","sentiment":"NEUTRAL","confidence":1.0,"riskScore":0,"actionRequired":false}
                        """);
    }

    @PostMapping("/rate-limit")
    public ResponseEntity<String> rateLimit() {
        return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                .contentType(MediaType.APPLICATION_JSON)
                .body("""
                        {"error":"Demo endpoint always returns HTTP 429."}
                        """);
    }

    @PostMapping("/broken-response")
    public ResponseEntity<String> brokenResponse() {
        return ResponseEntity.ok()
                .contentType(MediaType.TEXT_PLAIN)
                .body("Visst, har ar din sammanfattning...");
    }
}
