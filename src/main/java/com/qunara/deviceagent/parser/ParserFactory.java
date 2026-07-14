package com.qunara.deviceagent.parser;

import java.util.List;

/**
 * Selects the right {@link OutputParserStrategy} for a given command body.
 *
 * <p>The factory holds an ordered list of registered strategies and returns
 * the first whose signature matches. Supporting a new firmware format is a
 * matter of adding a strategy to this list — nothing here is rewritten. If
 * nothing matches, it throws {@link UnknownFormatException} rather than
 * guessing.
 */
public final class ParserFactory {

    private final List<OutputParserStrategy> strategies;

    public ParserFactory(List<OutputParserStrategy> strategies) {
        if (strategies == null || strategies.isEmpty()) {
            throw new IllegalArgumentException("at least one parser strategy is required");
        }
        this.strategies = List.copyOf(strategies);
    }

    /** Factory pre-wired with the formats known at build time. */
    public static ParserFactory withDefaults() {
        return new ParserFactory(List.of(
                new BlockFormatParser(),
                new CompactHaFormatParser()));
    }

    /**
     * @throws UnknownFormatException if no registered strategy recognises the body
     */
    public OutputParserStrategy select(String rawBody) {
        for (OutputParserStrategy strategy : strategies) {
            if (strategy.supports(rawBody)) {
                return strategy;
            }
        }
        throw new UnknownFormatException(rawBody);
    }
}
