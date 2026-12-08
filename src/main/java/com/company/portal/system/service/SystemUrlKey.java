package com.company.portal.system.service;

import java.net.URI;
import java.util.Locale;

/** Normalizes a system base URL to scheme://host:port so duplicate registrations can be detected. */
final class SystemUrlKey {

    private SystemUrlKey() {
    }

    static String of(String url) {
        URI uri = URI.create(url.trim());
        String scheme = uri.getScheme().toLowerCase(Locale.ROOT);
        int port = uri.getPort() != -1 ? uri.getPort() : "https".equals(scheme) ? 443 : 80;
        return scheme + "://" + uri.getHost().toLowerCase(Locale.ROOT) + ":" + port;
    }
}
