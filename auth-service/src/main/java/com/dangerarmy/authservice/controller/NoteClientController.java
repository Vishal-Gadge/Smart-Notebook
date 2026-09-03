package com.dangerarmy.authservice.controller;

import com.dangerarmy.authservice.model.UserModel;
import com.dangerarmy.authservice.repo.UserRepo;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.hc.core5.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;
import java.util.Optional;

@RestController
@RequiredArgsConstructor
@Slf4j
//note-service endpoints used through feign
public class NoteClientController {

    private final UserRepo userRepo;

    @GetMapping("/api/profile")
    public ResponseEntity<Map<String, String>> getProfile(@RequestHeader("X-User-Id") Long id){
        log.info("Received profile request for user id: {}", id);
        long start = System.currentTimeMillis();

        Optional<UserModel> user = userRepo.findById(Math.toIntExact(id));
        if(user.isEmpty()){
            log.warn("User not found for id: {}", id);
            return ResponseEntity.status(HttpStatus.SC_NOT_FOUND).body(Map.of("message", "User not found"));
        } else {
            long duration = System.currentTimeMillis() - start;
            log.info("Profile response ready for id: {} in {}ms", id, duration);
            return ResponseEntity.ok(Map.of(
                    "username", user.orElseThrow().getUsername(),
                    "email", user.orElseThrow().getEmail()
            ));
        }
    }
}
