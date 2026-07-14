package com.qunara.deviceagent.parser;

import com.qunara.deviceagent.model.AddressMode;
import com.qunara.deviceagent.model.CliFormat;
import com.qunara.deviceagent.model.InterfaceStatus;
import com.qunara.deviceagent.model.LinkState;
import com.qunara.deviceagent.model.ParsedDeviceStatus;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Parser for the newer "compact HA" layout (simulated firmware v2), one
 * {@code key=value} line per interface:
 *
 * <pre>
 * iface=wan1 link=up addr=41.72.10.2/30 mode=static
 * iface=lan1 link=up addr=10.10.0.1/24 mode=static
 * </pre>
 *
 * Fields are read into a per-line map, so key order can change between
 * versions without breaking parsing.
 */
public final class CompactHaFormatParser implements OutputParserStrategy {

    private static final Pattern KV = Pattern.compile("(\\w+)=(\\S+)");
    private static final Pattern SIGNATURE = Pattern.compile("(?m)^\\s*iface=\\S+");

    @Override
    public CliFormat format() {
        return CliFormat.COMPACT_HA_V2;
    }

    @Override
    public boolean supports(String rawBody) {
        return rawBody != null && SIGNATURE.matcher(rawBody).find();
    }

    @Override
    public ParsedDeviceStatus parse(String rawBody) {
        List<InterfaceStatus> interfaces = new ArrayList<>();

        for (String line : rawBody.split("\\R")) {
            if (line.isBlank() || !line.contains("iface=")) {
                continue;
            }
            Map<String, String> fields = new HashMap<>();
            Matcher m = KV.matcher(line);
            while (m.find()) {
                fields.put(m.group(1), m.group(2));
            }
            String name = fields.get("iface");
            String addr = fields.get("addr");
            if (name == null || addr == null) {
                continue;
            }
            interfaces.add(new InterfaceStatus(
                    name,
                    LinkState.from(fields.get("link")),
                    AddressMode.from(fields.get("mode")),
                    addr));
        }
        return new ParsedDeviceStatus(CliFormat.COMPACT_HA_V2, interfaces);
    }
}
