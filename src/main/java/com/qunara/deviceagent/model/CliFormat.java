package com.qunara.deviceagent.model;

/**
 * Identifies which known CLI output format a response was parsed as.
 * Carried on {@link ParsedDeviceStatus} so callers/logs can see exactly
 * which adapter handled a given device — useful when diagnosing a fleet
 * spread across mixed firmware versions.
 */
public enum CliFormat {
    /** Older block layout: {@code == [ name ]} headers with an indented detail line. */
    BLOCK_V1,
    /** Newer compact HA layout: single {@code key=value} line per interface. */
    COMPACT_HA_V2
}
