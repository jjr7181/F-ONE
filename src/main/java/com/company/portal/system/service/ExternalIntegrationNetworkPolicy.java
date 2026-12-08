package com.company.portal.system.service;

import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.stereotype.Component;

/**
 * Single source of truth for the environment-aware HTTP/HTTPS and network-address
 * policy applied to external system integration (onboarding tests, SSO ticket
 * exchange, menu synchronization).
 *
 * <p>local/dev (Spring profile {@code local} without {@code prod}): HTTP and HTTPS are
 * both allowed, and loopback/private addresses are allowed so the portal can integrate
 * with systems running on the developer's machine or local network.
 *
 * <p>production (profile {@code local} not active, or {@code prod} active alongside it):
 * only HTTPS is allowed, and loopback/private addresses are rejected unless the exact
 * {@code host:port} has been explicitly approved via
 * {@code portal.external-integration.approved-internal-targets}.
 *
 * <p>This class intentionally owns the only Spring Profile check for this policy so the
 * "local &amp; !prod" rule is not duplicated across unrelated services.
 */
@Component
public class ExternalIntegrationNetworkPolicy {

    private final boolean localDevelopment;
    private final Set<String> approvedInternalTargets;

    public ExternalIntegrationNetworkPolicy(
            Environment environment,
            @Value("${portal.external-integration.approved-internal-targets:}") String approvedInternalTargets) {
        this.localDevelopment = environment.acceptsProfiles(Profiles.of("local & !prod"));
        Set<String> targets = new LinkedHashSet<>();
        for (String entry : approvedInternalTargets.split(",")) {
            String trimmed = entry.trim().toLowerCase(Locale.ROOT);
            if (!trimmed.isEmpty()) {
                targets.add(trimmed);
            }
        }
        this.approvedInternalTargets = Set.copyOf(targets);
    }

    /** True when the local/dev profile rule applies and non-HTTPS/loopback/private targets are allowed. */
    public boolean isLocalDevelopment() {
        return localDevelopment;
    }

    /**
     * True when {@code host:port} has been explicitly approved as an internal
     * integration target (e.g. in production), regardless of environment.
     */
    public boolean isApprovedInternalTarget(String host, int port) {
        if (host == null) {
            return false;
        }
        return approvedInternalTargets.contains(host.toLowerCase(Locale.ROOT) + ":" + port);
    }
}
