package com.qunara.deviceagent.model;

/**
 * Physical/administrative link state of an interface, normalised across
 * whatever textual token a given firmware format happens to use ("up",
 * "UP", "up(1)", etc.). Unknown tokens map to {@link #UNKNOWN} rather than
 * being silently dropped or guessed.
 */
public enum LinkState {
    UP,
    DOWN,
    UNKNOWN;

    public static LinkState from(String token) {
        if (token == null) {
            return UNKNOWN;
        }
        return switch (token.trim().toLowerCase()) {
            case "up", "connected", "1" -> UP;
            case "down", "disconnected", "0" -> DOWN;
            default -> UNKNOWN;
        };
    }
}
