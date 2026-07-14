package com.qunara.deviceagent.parser;

import com.qunara.deviceagent.model.CliFormat;
import com.qunara.deviceagent.model.ParsedDeviceStatus;

/**
 * A pluggable parser for one known CLI output format.
 *
 * <p>Adding support for a new firmware format means writing a new
 * implementation and registering it with the {@link ParserFactory} — no
 * existing parser or the factory itself needs to change. That is the whole
 * defensive design: format drift is handled by extension, not by editing
 * a growing pile of {@code if} branches in one place.
 */
public interface OutputParserStrategy {

    /** Which format this strategy handles (for tagging results and logs). */
    CliFormat format();

    /**
     * Cheap check of whether this strategy recognises the given body, based
     * on a structural signature rather than exact content.
     */
    boolean supports(String rawBody);

    /**
     * Parse a prompt-stripped command body into structured status.
     * Callers should only invoke this when {@link #supports(String)} is true.
     */
    ParsedDeviceStatus parse(String rawBody);
}
