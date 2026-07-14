package com.qunara.deviceagent.parser;

/**
 * Thrown when no registered parser recognises a device's output.
 *
 * <p>This is the deliberate opposite of the failure mode this project
 * exists to prevent: rather than returning {@code null} or an empty result
 * and letting a monitoring job record a "successful" run with no data, an
 * unrecognised format fails loudly and carries the raw output along so it
 * can be logged and a new adapter written.
 */
public class UnknownFormatException extends RuntimeException {

    private final String rawOutput;

    public UnknownFormatException(String rawOutput) {
        super("No registered parser matched the device output; "
                + "raw output preserved for review (" + preview(rawOutput) + ")");
        this.rawOutput = rawOutput == null ? "" : rawOutput;
    }

    /** The full unrecognised output, so it can be logged verbatim. */
    public String getRawOutput() {
        return rawOutput;
    }

    private static String preview(String raw) {
        if (raw == null || raw.isBlank()) {
            return "<empty>";
        }
        String firstLine = raw.strip().split("\\R", 2)[0];
        return firstLine.length() > 80 ? firstLine.substring(0, 80) + "…" : firstLine;
    }
}
