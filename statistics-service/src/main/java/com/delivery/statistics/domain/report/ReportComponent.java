package com.delivery.statistics.domain.report;

import java.util.List;
import java.util.Map;

/**
 * COMPOSITE pattern (component).
 *
 * <p>Problem: a report mixes single values (average delivery time) with groups of values
 * (all cost metrics), and groups can contain groups (comparison → run → cost → ...). Code that
 * renders or exports a report should not need to know how deep the tree is or which node is which.
 *
 * <p>Solution: single metrics ({@link MetricLeaf}) and groups ({@link MetricGroup}) share this
 * interface, so a whole report is treated exactly like a single metric.
 */
public interface ReportComponent {

    String name();

    /** Tree shape for JSON: leaves have value/unit, groups have children. */
    Map<String, Object> toNode();

    /** Plain-text rendering, indented by depth (used for logs and the written report). */
    List<String> render(int depth);

    /** Number of metrics (leaves) under this node. */
    int metricCount();
}
