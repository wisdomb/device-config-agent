package com.qunara.deviceagent.support;

/**
 * Fabricated, vendor-neutral CLI captures for two simulated firmware
 * versions. Both describe the identical device state (same three
 * interfaces, same addresses), differing only in prompt style and output
 * layout — so any parser producing different results for the two is wrong.
 *
 * <p>These are invented for the project, not copied from any real device.
 */
public final class SampleSessions {

    private SampleSessions() {
    }

    public static final String COMMAND = "get interface status";

    /** Firmware v1: block layout, plain single-node prompt {@code core-fw-01 # }. */
    public static final String BLOCK_V1_SESSION = """
            core-fw-01 # get interface status
            == [ wan1 ]
                state: up      mode: static   addr: 41.72.10.2/30
            == [ lan1 ]
                state: up      mode: static   addr: 10.10.0.1/24
            == [ dmz1 ]
                state: down    mode: dhcp     addr: 0.0.0.0/0
            core-fw-01 #
            """;

    /** Firmware v2: compact layout, HA prompt with role suffix {@code core-fw-01 (primary) # }. */
    public static final String COMPACT_HA_V2_SESSION = """
            core-fw-01 (primary) # get interface status
            iface=wan1 link=up addr=41.72.10.2/30 mode=static
            iface=lan1 link=up addr=10.10.0.1/24 mode=static
            iface=dmz1 link=down addr=0.0.0.0/0 mode=dhcp
            core-fw-01 (primary) #
            """;

    /** An unrecognised layout, to prove the loud-failure path. */
    public static final String UNKNOWN_SESSION = """
            core-fw-01 # get interface status
            <xml><interface id="wan1" up="true"/></xml>
            core-fw-01 #
            """;
}
