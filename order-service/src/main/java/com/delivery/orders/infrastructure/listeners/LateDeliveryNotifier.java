package com.delivery.orders.infrastructure.listeners;

import com.delivery.orders.domain.event.OrderEventListener;
import com.delivery.orders.domain.event.OrderStatusChangedEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Observer #3: "optional notification" — warns when a delivery exceeds its type's time limit. */
public class LateDeliveryNotifier implements OrderEventListener {

    private static final Logger log = LoggerFactory.getLogger(LateDeliveryNotifier.class);

    @Override
    public void onStatusChanged(OrderStatusChangedEvent event) {
        if ("DELIVERED".equals(event.toStatus()) && event.late()) {
            log.warn("Late delivery: {} order {} took {} min (limit {} min)", event.orderType(),
                    event.simulationOrderId(), event.minute() - event.createdAtMinute(), event.maxDeliveryMinutes());
        }
    }
}
