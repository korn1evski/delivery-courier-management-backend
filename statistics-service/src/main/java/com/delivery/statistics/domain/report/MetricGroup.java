package com.delivery.statistics.domain.report;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Composite node: a named group of leaves and/or other groups. */
public class MetricGroup implements ReportComponent {

    private final String name;
    private final List<ReportComponent> children = new ArrayList<>();

    public MetricGroup(String name) {
        this.name = name;
    }

    public MetricGroup add(ReportComponent child) {
        children.add(child);
        return this;
    }

    public MetricGroup metric(String name, double value, String unit) {
        return add(new MetricLeaf(name, value, unit));
    }

    public List<ReportComponent> children() {
        return List.copyOf(children);
    }

    @Override
    public String name() {
        return name;
    }

    @Override
    public Map<String, Object> toNode() {
        Map<String, Object> node = new LinkedHashMap<>();
        node.put("name", name);
        node.put("children", children.stream().map(ReportComponent::toNode).toList());
        return node;
    }

    @Override
    public List<String> render(int depth) {
        List<String> lines = new ArrayList<>();
        lines.add("  ".repeat(depth) + name);
        children.forEach(c -> lines.addAll(c.render(depth + 1)));
        return lines;
    }

    @Override
    public int metricCount() {
        return children.stream().mapToInt(ReportComponent::metricCount).sum();
    }
}
