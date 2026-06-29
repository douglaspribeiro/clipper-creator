package com.gazeus.clippercreator.youtube;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Optional;

public final class YoutubeUrlParser {

    private YoutubeUrlParser() {
    }

    public static Optional<String> extractVideoId(String url) {
        if (url == null || url.isBlank()) {
            return Optional.empty();
        }

        URI uri;
        try {
            uri = new URI(url.trim());
        } catch (URISyntaxException e) {
            return Optional.empty();
        }

        String host = uri.getHost();
        if (host == null) {
            return Optional.empty();
        }

        host = host.toLowerCase();
        if (host.equals("youtu.be")) {
            return cleanId(uri.getPath());
        }
        if (!host.equals("youtube.com") && !host.equals("www.youtube.com")) {
            return Optional.empty();
        }

        String path = uri.getPath();
        if ("/watch".equals(path)) {
            return queryParam(uri.getRawQuery(), "v").flatMap(YoutubeUrlParser::cleanId);
        }
        if (path != null && path.startsWith("/live/")) {
            return cleanId(path.substring("/live/".length()));
        }
        return Optional.empty();
    }

    public static Optional<String> embedUrl(String url) {
        return extractVideoId(url).map(id -> "https://www.youtube.com/embed/" + id + "?enablejsapi=1");
    }

    private static Optional<String> queryParam(String query, String name) {
        if (query == null || query.isBlank()) {
            return Optional.empty();
        }
        for (String pair : query.split("&")) {
            int equals = pair.indexOf('=');
            String key = equals >= 0 ? pair.substring(0, equals) : pair;
            if (name.equals(key)) {
                return Optional.of(equals >= 0 ? pair.substring(equals + 1) : "");
            }
        }
        return Optional.empty();
    }

    private static Optional<String> cleanId(String raw) {
        if (raw == null) {
            return Optional.empty();
        }
        String value = raw.strip();
        if (value.startsWith("/")) {
            value = value.substring(1);
        }
        int slash = value.indexOf('/');
        if (slash >= 0) {
            value = value.substring(0, slash);
        }
        int question = value.indexOf('?');
        if (question >= 0) {
            value = value.substring(0, question);
        }
        if (value.matches("[A-Za-z0-9_-]{6,32}")) {
            return Optional.of(value);
        }
        return Optional.empty();
    }
}
