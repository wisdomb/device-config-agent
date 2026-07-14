package com.qunara.deviceagent.model;

import java.util.Objects;

/**
 * One parsed interface row. Immutable value object with structural
 * equality so that two different CLI formats describing the same device
 * state produce {@code equal} results — this is what lets the test suite
 * assert format-independence.
 *
 * @param name    interface name, e.g. {@code wan1}
 * @param link    normalised link state
 * @param mode    normalised address mode
 * @param address address in {@code ip/prefix} form as reported, e.g. {@code 10.10.0.1/24}
 */
public record InterfaceStatus(String name, LinkState link, AddressMode mode, String address) {

    public InterfaceStatus {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(link, "link");
        Objects.requireNonNull(mode, "mode");
        Objects.requireNonNull(address, "address");
    }
}
