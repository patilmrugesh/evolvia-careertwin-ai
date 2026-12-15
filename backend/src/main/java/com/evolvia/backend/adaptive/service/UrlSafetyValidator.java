package com.evolvia.backend.adaptive.service;

import org.springframework.stereotype.Component;

import java.net.InetAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Set;
import java.util.TreeMap;

/**
 * Validates external resource URLs against an HTTPS-only domain allowlist,
 * rejects private/loopback/link-local IP ranges (SSRF & DNS rebinding defense),
 * forbids embedded credentials, and canonicalizes URLs for deduplication.
 */
@Component
public class UrlSafetyValidator {

    private static final Set<String> ALLOWED_HOSTS = Set.of(
            "developer.mozilla.org",
            "youtube.com",
            "www.youtube.com",
            "youtu.be",
            "stackoverflow.com",
            "api.stackexchange.com",
            "github.com",
            "api.github.com",
            "docs.spring.io",
            "postgresql.org",
            "www.postgresql.org",
            "docs.python.org",
            "react.dev",
            "typescriptlang.org",
            "www.typescriptlang.org"
    );

    private static final Set<String> TRACKING_PARAMS = Set.of(
            "utm_source", "utm_medium", "utm_campaign", "utm_term", "utm_content", "fbclid", "gclid", "ref"
    );

    public String validateAndCanonicalize(String rawUrl) {
        return validateAndCanonicalize(rawUrl, true);
    }

    public String validateAndCanonicalize(String rawUrl, boolean resolveDns) {
        if (rawUrl == null || rawUrl.isBlank()) {
            throw new IllegalArgumentException("URL must not be blank");
        }
        URI uri;
        try {
            uri = URI.create(rawUrl.trim());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Malformed URL");
        }
        String scheme = uri.getScheme();
        if (scheme == null || !scheme.equalsIgnoreCase("https")) {
            throw new IllegalArgumentException("Only HTTPS URLs are permitted");
        }
        if (uri.getRawUserInfo() != null) {
            throw new IllegalArgumentException("Embedded credentials are not permitted in URLs");
        }
        String host = uri.getHost();
        if (host == null || host.isBlank()) {
            throw new IllegalArgumentException("URL host is required");
        }
        String lowerHost = host.toLowerCase(Locale.ROOT);
        if (!ALLOWED_HOSTS.contains(lowerHost)) {
            throw new IllegalArgumentException("Host is not in the approved educational allowlist: " + lowerHost);
        }
        if (resolveDns) {
            verifyPublicAddresses(lowerHost);
        }

        String path = uri.getRawPath();
        if (path == null || path.isEmpty()) {
            path = "/";
        } else if (path.length() > 1 && path.endsWith("/")) {
            path = path.substring(0, path.length() - 1);
        }

        String filteredQuery = filterQueryParams(uri.getRawQuery());
        StringBuilder canonical = new StringBuilder("https://").append(lowerHost);
        if (uri.getPort() > 0 && uri.getPort() != 443) {
            canonical.append(':').append(uri.getPort());
        }
        canonical.append(path);
        if (!filteredQuery.isEmpty()) {
            canonical.append('?').append(filteredQuery);
        }
        return canonical.toString();
    }

    public boolean isSafeUrl(String rawUrl, boolean resolveDns) {
        try {
            validateAndCanonicalize(rawUrl, resolveDns);
            return true;
        } catch (IllegalArgumentException ex) {
            return false;
        }
    }

    public String sha256(String canonicalUrl) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest(canonicalUrl.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (Exception e) {
            throw new IllegalStateException("SHA-256 unavailable", e);
        }
    }

    private void verifyPublicAddresses(String host) {
        try {
            InetAddress[] addresses = InetAddress.getAllByName(host);
            if (addresses.length == 0) {
                throw new IllegalArgumentException("DNS resolution returned no addresses");
            }
            for (InetAddress addr : addresses) {
                if (addr.isAnyLocalAddress()
                        || addr.isLoopbackAddress()
                        || addr.isLinkLocalAddress()
                        || addr.isSiteLocalAddress()
                        || addr.isMulticastAddress()) {
                    throw new IllegalArgumentException("Private or loopback IP address rejected");
                }
            }
        } catch (IllegalArgumentException e) {
            throw e;
        } catch (Exception e) {
            throw new IllegalArgumentException("Unable to verify DNS safety for host: " + host);
        }
    }

    private String filterQueryParams(String rawQuery) {
        if (rawQuery == null || rawQuery.isBlank()) {
            return "";
        }
        TreeMap<String, String> kept = new TreeMap<>();
        for (String pair : rawQuery.split("&")) {
            if (pair.isBlank()) {
                continue;
            }
            int idx = pair.indexOf('=');
            String key = idx >= 0 ? pair.substring(0, idx) : pair;
            if (TRACKING_PARAMS.contains(key.toLowerCase(Locale.ROOT))) {
                continue;
            }
            kept.put(key, idx >= 0 ? pair.substring(idx + 1) : "");
        }
        StringBuilder sb = new StringBuilder();
        kept.forEach((k, v) -> {
            if (!sb.isEmpty()) {
                sb.append('&');
            }
            sb.append(k);
            if (!v.isEmpty()) {
                sb.append('=').append(v);
            }
        });
        return sb.toString();
    }
}
