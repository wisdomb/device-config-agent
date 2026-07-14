package com.qunara.deviceagent.model;

/**
 * How an interface obtains its address. Normalised across format variants;
 * unrecognised tokens map to {@link #UNKNOWN}.
 */
public enum AddressMode {
    STATIC,
    DHCP,
    UNKNOWN;

    public static AddressMode from(String token) {
        if (token == null) {
            return UNKNOWN;
        }
        return switch (token.trim().toLowerCase()) {
            case "static", "manual" -> STATIC;
            case "dhcp", "dynamic" -> DHCP;
            default -> UNKNOWN;
        };
    }
}
