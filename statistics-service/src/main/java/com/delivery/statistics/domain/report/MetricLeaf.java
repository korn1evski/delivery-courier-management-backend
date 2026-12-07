package com.delivery.statistics.domain.report;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Composite leaf: one named value. */
public record MetricLeaf(String name, double value, String unit) implements ReportComponent {

    public MetricLeaf {
        value = Math.round(value * 100.0) / 100.0;
    }

    @Override
    public Map<String, Object> toNode() {
        Map<String, Object> node = new LinkedHashMap<>();
        node.put("name", name);
        node.put("value", value);
        node.put("unit", unit);
        return node;
    }

    @Override
    public List<String> render(int depth) {
        String formatted = value == Math.rint(value) ? String.valueOf((long) value) : String.valueOf(value);
        return List.of("  ".repeat(depth) + name + ": " + formatted + (unit.isEmpty() ? "" : " " + unit));
    }

    @Override
    public int metricCount() {
        return 1;
    }
}
