package com.delivery.simulation.domain.model;

/**
 * A courier in one simulation run. Mutable: position, availability and workload change every tick.
 * {@link #copy()} is used by the Prototype pattern in {@link Scenario}.
 */
public class Courier {

    private final String id;
    private final String name;
    private final VehicleType vehicle;
    private Point position;
    private CourierStatus status = CourierStatus.AVAILABLE;
    private String currentOrderId;
    private int completedDeliveries;
    private double totalKm;

    public Courier(String id, String name, VehicleType vehicle, Point position) {
        this.id = id;
        this.name = name;
        this.vehicle = vehicle;
        this.position = position;
    }

    /** Deep copy for independent runs. */
    public Courier copy() {
        Courier c = new Courier(id, name, vehicle, position);
        c.status = status;
        c.currentOrderId = currentOrderId;
        c.completedDeliveries = completedDeliveries;
        c.totalKm = totalKm;
        return c;
    }

    public void assign(String simOrderId) {
        if (status != CourierStatus.AVAILABLE) {
            throw new IllegalStateException("Courier " + id + " is already busy");
        }
        status = CourierStatus.BUSY;
        currentOrderId = simOrderId;
    }

    public void completeDelivery() {
        completedDeliveries++;
        release();
    }

    public void release() {
        status = CourierStatus.AVAILABLE;
        currentOrderId = null;
    }

    /**
     * Moves along the grid (x first, then y) by at most {@code maxCells}.
     *
     * @return the number of cells actually moved
     */
    public double moveTowards(Point target, double maxCells) {
        double remaining = maxCells;
        double x = position.x();
        double y = position.y();

        double dx = target.x() - x;
        double stepX = Math.min(Math.abs(dx), remaining);
        x += Math.signum(dx) * stepX;
        remaining -= stepX;

        double dy = target.y() - y;
        double stepY = Math.min(Math.abs(dy), remaining);
        y += Math.signum(dy) * stepY;
        remaining -= stepY;

        position = new Point(x, y);
        return maxCells - remaining;
    }

    public void addKm(double km) { totalKm += km; }

    public String getId() { return id; }
    public String getName() { return name; }
    public VehicleType getVehicle() { return vehicle; }
    public Point getPosition() { return position; }
    public CourierStatus getStatus() { return status; }
    public boolean isAvailable() { return status == CourierStatus.AVAILABLE; }
    public String getCurrentOrderId() { return currentOrderId; }
    public int getCompletedDeliveries() { return completedDeliveries; }
    public double getTotalKm() { return totalKm; }
}
