package com.makerly.exception;

import org.springframework.http.HttpStatus;

public class ConfigurationException extends ApiException {
    public ConfigurationException(String message) { super(HttpStatus.SERVICE_UNAVAILABLE, message); }
}
