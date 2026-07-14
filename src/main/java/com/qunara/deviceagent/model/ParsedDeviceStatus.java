package com.qunara.deviceagent.model;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Structured result of parsing a device's interface-status output.
 *
 * @param sourceFormat which known format the raw output matched
 * @param interfaces   parsed interface rows, in the order the device reported them
 */
public record ParsedDeviceStatus(CliFormat sourceFormat, List<InterfaceStatus> interfaces) {

    public ParsedDeviceStatus {
        Objects.requireNonNull(sourceFormat, "sourceFormat");
        interfaces = List.copyOf(Objects.requireNonNull(interfaces, "interfaces"));
    }

    public Optional<InterfaceStatus> find(String interfaceName) {
        return interfaces.stream().filter(i -> i.name().equals(interfaceName)).findFirst();
    }

    /** Interfaces whose link is currently down — the row an alerting job cares about. */
    public List<InterfaceStatus> down() {
        return interfaces.stream().filter(i -> i.link() == LinkState.DOWN).toList();
    }
}
