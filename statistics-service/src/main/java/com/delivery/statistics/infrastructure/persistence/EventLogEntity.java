package com.delivery.statistics.infrastructure.persistence;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;

@Entity
@Table(name = "event_log", indexes = @Index(name = "idx_events_run", columnList = "runId"))
public class EventLogEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;
    public String orderId;
    public String runId;
    public String comparisonId;
    public String strategy;
    public String simulationOrderId;
    public String orderType;
    public String fromStatus;
    public String toStatus;
    public int minute;
    public int createdAtMinute;
    public String courierId;
    public Double deliveryCostMdl;
    public double customerPriceMdl;
    public int maxDeliveryMinutes;
    public boolean late;
}
