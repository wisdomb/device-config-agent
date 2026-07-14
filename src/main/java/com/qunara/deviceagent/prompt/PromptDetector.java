package com.qunara.deviceagent.prompt;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Decides "is the device ready for the next command?" and strips prompt
 * chrome from captured output.
 *
 * <p>The whole point of this class is that it does <em>not</em> match an
 * exact literal prompt string. Network firmware routinely changes how the
 * prompt renders between versions — a hostname change, an HA role suffix
 * appearing in cluster mode ({@code fw-01 (primary) #}), a mode indicator —
 * and a parser keyed on {@code "fw-01 # "} breaks silently the day that
 * happens. Here the prompt is described by a tolerant pattern instead:
 * a leading token, an optional parenthesised state/role, and a terminator
 * of {@code # $ >}.
 *
 * <p>The class is deliberately free of any SSH/transport dependency so the
 * read-loop logic can be unit-tested against captured buffers without a
 * live session.
 */
public final class PromptDetector {

    /** Whole trailing line is a prompt → the device finished and is waiting. */
    private static final Pattern DEFAULT_READY =
            Pattern.compile("^\\S+(?:\\s+\\([^)]*\\))?\\s*[#$>]\\s*$");

    /** Line <em>begins</em> with a prompt (possibly followed by an echoed command). */
    private static final Pattern DEFAULT_PREFIX =
            Pattern.compile("^\\S+(?:\\s+\\([^)]*\\))?\\s*[#$>]");

    private final Pattern ready;
    private final Pattern prefix;

    public PromptDetector() {
        this(DEFAULT_READY, DEFAULT_PREFIX);
    }

    /**
     * @param ready  matches a line that is <em>entirely</em> a prompt
     * @param prefix matches a line that <em>starts with</em> a prompt
     */
    public PromptDetector(Pattern ready, Pattern prefix) {
        this.ready = ready;
        this.prefix = prefix;
    }

    /**
     * True when the last non-blank line of the buffer looks like a prompt,
     * i.e. the command has finished and control returned to the CLI. A read
     * loop calls this after each chunk to know when to stop reading.
     */
    public boolean isReady(String terminalBuffer) {
        String last = lastNonBlankLine(terminalBuffer);
        return last != null && ready.matcher(last).matches();
    }

    /**
     * Removes the echoed command line (leading prompt) and the trailing
     * prompt line, returning just the command body. Leaves everything in
     * between untouched. If neither is present the text is returned trimmed.
     */
    public String stripPrompt(String raw) {
        if (raw == null) {
            return "";
        }
        List<String> lines = new ArrayList<>(List.of(raw.split("\\R", -1)));

        while (!lines.isEmpty() && lines.get(lines.size() - 1).isBlank()) {
            lines.remove(lines.size() - 1);
        }
        while (!lines.isEmpty() && lines.get(0).isBlank()) {
            lines.remove(0);
        }
        if (!lines.isEmpty() && startsWithPrompt(lines.get(lines.size() - 1))) {
            lines.remove(lines.size() - 1);
        }
        if (!lines.isEmpty() && startsWithPrompt(lines.get(0))) {
            lines.remove(0);
        }
        return String.join("\n", lines).strip();
    }

    private boolean startsWithPrompt(String line) {
        return prefix.matcher(line).find();
    }

    private static String lastNonBlankLine(String buffer) {
        if (buffer == null) {
            return null;
        }
        String[] lines = buffer.split("\\R", -1);
        for (int i = lines.length - 1; i >= 0; i--) {
            if (!lines[i].isBlank()) {
                return lines[i];
            }
        }
        return null;
    }
}
