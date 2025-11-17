//package com.aiask.aiaskservice.exception;
//
//public class RateLimitExceededException extends RuntimeException {
//    public RateLimitExceededException(String message) { super(message); }
//}
// src/main/java/com/aiask/aiaskservice/exception/RateLimitExceededException.java
package com.aiask.aiaskservice.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.TOO_MANY_REQUESTS)
public class RateLimitExceededException extends RuntimeException {
    public RateLimitExceededException(String msg) { super(msg); }
}
