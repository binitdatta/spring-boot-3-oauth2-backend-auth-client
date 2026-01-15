package com.rollingstone.dto;


import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.ObjectMapper;

@JsonInclude(JsonInclude.Include.NON_NULL)
public class ErrorResponse {
    public String error;
    public String error_description;

    public ErrorResponse() { }
    public ErrorResponse(String error, String error_description) {
        this.error = error; this.error_description = error_description;
    }

    /** If Keycloak returned raw JSON, try to pass it through; otherwise wrap text. */
    public static ErrorResponse fromRaw(String raw) {
        try {
            return new ObjectMapper().readValue(raw, ErrorResponse.class);
        } catch (Exception e) {
            return new ErrorResponse("token_endpoint_error", raw);
        }
    }
}

