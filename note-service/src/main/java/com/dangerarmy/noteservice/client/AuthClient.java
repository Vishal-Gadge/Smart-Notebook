package com.dangerarmy.noteservice.client;

import java.util.Map;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;

//Goes to auth-service/** directly without gateway
@FeignClient(name = "auth-service")
public interface AuthClient {

    @GetMapping("/api/profile")
    ResponseEntity<Map<String, String>> getProfile(@RequestHeader("X-User-Id") Long id);
}
