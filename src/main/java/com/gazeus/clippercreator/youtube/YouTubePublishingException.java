package com.gazeus.clippercreator.youtube;

public class YouTubePublishingException extends RuntimeException {

    public YouTubePublishingException(String message) {
        super(message);
    }

    public YouTubePublishingException(String message, Throwable cause) {
        super(message, cause);
    }
}
