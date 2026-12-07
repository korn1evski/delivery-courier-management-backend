package com.delivery.statistics.infrastructure.persistence;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;

@Entity
@Table(name = "order_facts", indexes = {
        @Index(name = "idx_facts_run", columnList = "runId"),
        @Index(name = "idx_facts_comparison", columnList = "comparisonId")})
public class OrderFactEntity {

    @Id
    public String orderId;
    public String runId;
    public String comparisonId;
    public String strategy;
    public String simulationOrderId;
    public String orderType;
    public String status;
    public int createdAtMinute;
    public Integer deliveredAtMinute;
    public String courierId;
    public Double deliveryCostMdl;
    public double customerPriceMdl;
    public boolean late;
}
