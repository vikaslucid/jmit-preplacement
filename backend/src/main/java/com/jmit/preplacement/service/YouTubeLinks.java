package com.jmit.preplacement.service;

import com.jmit.preplacement.domain.Video;

import java.net.URI;
import java.util.regex.Pattern;

/**
 * Turns whatever a teacher pastes (watch, youtu.be, shorts, embed or playlist link) into a kind and an id.
 * Only the id is stored, and only ids that match YouTube's format are accepted, so a pasted link can never
 * make the page embed some other website.
 */
public final class YouTubeLinks {
    private YouTubeLinks() { }

    public record Parsed(Video.Kind kind, String id) { }

    private static final Pattern VIDEO_ID = Pattern.compile("[A-Za-z0-9_-]{11}");
    private static final Pattern LIST_ID = Pattern.compile("[A-Za-z0-9_-]{10,64}");

    public static Parsed parse(String raw) {
        String fail = "That does not look like a YouTube link. Paste the video or playlist address from YouTube.";
        if (raw == null || raw.isBlank()) throw ApiException.badRequest(fail);
        String text = raw.trim();
        if (!text.matches("(?i)^https?://.*")) text = "https://" + text;

        URI uri;
        try {
            uri = URI.create(text);
        } catch (IllegalArgumentException e) {
            throw ApiException.badRequest(fail);
        }
        String host = uri.getHost() == null ? "" : uri.getHost().toLowerCase();
        boolean short_ = host.equals("youtu.be");
        boolean yt = host.equals("youtube.com") || host.endsWith(".youtube.com")
                || host.equals("youtube-nocookie.com") || host.endsWith(".youtube-nocookie.com");
        if (!short_ && !yt) throw ApiException.badRequest(fail);

        String path = uri.getPath() == null ? "" : uri.getPath();
        String query = uri.getRawQuery() == null ? "" : uri.getRawQuery();
        String v = param(query, "v");
        String list = param(query, "list");

        String id = null;
        if (short_) {
            id = firstSegment(path);
        } else if (path.startsWith("/shorts/") || path.startsWith("/embed/") || path.startsWith("/live/")) {
            id = path.split("/").length > 2 ? path.split("/")[2] : null;
        } else if (v != null) {
            id = v;
        }
        // A playlist page, or an embed of a playlist, has no usable video id.
        if (id != null && VIDEO_ID.matcher(id).matches()) {
            return new Parsed(Video.Kind.VIDEO, id);
        }
        if (list != null && LIST_ID.matcher(list).matches()) {
            return new Parsed(Video.Kind.PLAYLIST, list);
        }
        throw ApiException.badRequest(fail);
    }

    public static String embedUrl(Video.Kind kind, String id) {
        return kind == Video.Kind.PLAYLIST
                ? "https://www.youtube-nocookie.com/embed/videoseries?list=" + id
                : "https://www.youtube-nocookie.com/embed/" + id;
    }

    public static String watchUrl(Video.Kind kind, String id) {
        return kind == Video.Kind.PLAYLIST
                ? "https://www.youtube.com/playlist?list=" + id
                : "https://www.youtube.com/watch?v=" + id;
    }

    private static String firstSegment(String path) {
        String p = path.startsWith("/") ? path.substring(1) : path;
        int slash = p.indexOf('/');
        return slash < 0 ? p : p.substring(0, slash);
    }

    private static String param(String query, String name) {
        for (String pair : query.split("&")) {
            int eq = pair.indexOf('=');
            if (eq > 0 && pair.substring(0, eq).equals(name)) return pair.substring(eq + 1);
        }
        return null;
    }
}
