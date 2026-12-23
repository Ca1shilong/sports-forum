package com.caishilong.sportsforum.service;

public record ContentBlock(String text, String imageUrl, String alt) {
    public boolean isImage() {
        return imageUrl != null;
    }

    public static ContentBlock text(String text) {
        return new ContentBlock(text, null, null);
    }

    public static ContentBlock image(String url, String alt) {
        return new ContentBlock(null, url, alt);
    }
}
