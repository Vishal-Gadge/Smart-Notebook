package com.dangerarmy.noteservice.controller;

import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

import com.dangerarmy.noteservice.client.AuthClient;

import java.io.IOException;
import java.util.Map;

@RestController
@Slf4j
@RequiredArgsConstructor
public class UserController {

    private final AuthClient authClient;

    @GetMapping("/api/profile")
    public ResponseEntity<Map<String, String>> getProfile(@RequestHeader("X-User-Id") Long id) {
        log.info("Note-service: profile request received for id: {}", id);
        long start = System.currentTimeMillis();
        try {
            ResponseEntity<Map<String, String>> response = authClient.getProfile(id);
            log.info("Note-service: AuthClient call succeeded in {}ms, status: {}",
                    System.currentTimeMillis() - start, response.getStatusCode());
            return response;
        } catch (Exception e) {
            log.error("Note-service: AuthClient call failed after {}ms",
                    System.currentTimeMillis() - start, e);
            throw e;
        }
    }

    @GetMapping("/health")
    public void checkHealth(HttpServletResponse httpServletResponse) throws IOException {
        httpServletResponse.setStatus(HttpStatus.OK.value());
        httpServletResponse.setContentType("application/json");
        httpServletResponse.getWriter().write("I am ok");
    }

}
