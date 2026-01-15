package com.rollingstone.controller;



import com.rollingstone.dto.ErrorResponse;
import com.rollingstone.dto.TokenResponse;
import com.rollingstone.service.TokenService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/auth")
public class AuthController {

    private final TokenService tokens;

    public AuthController(TokenService tokens) {
        this.tokens = tokens;
    }

    // POST /auth/password  { "username":"alice", "password":"s3cr3t", "scope":"openid profile" }
    public record PasswordReq(String username, String password, String scope) {}
    @PostMapping("/password")
    public TokenResponse password(@RequestBody PasswordReq req) {
        return tokens.passwordGrant(req.username(), req.password(), req.scope());
    }

    // POST /auth/client  { "scope":"custom" }
    public record ClientReq(String scope) {}
    @PostMapping("/client")
    public TokenResponse client(@RequestBody(required = false) ClientReq req) {
        String scope = (req == null) ? null : req.scope();
        return tokens.clientCredentials(scope);
    }

    @ExceptionHandler(TokenService.TokenHttpException.class)
    public ResponseEntity<ErrorResponse> handleTokenError(TokenService.TokenHttpException ex) {
        return ResponseEntity.status(ex.getStatus().value())
                .body(ErrorResponse.fromRaw(ex.getRawBody()));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleGeneric(Exception ex) {
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(new ErrorResponse("server_error", ex.getMessage()));
    }
}

