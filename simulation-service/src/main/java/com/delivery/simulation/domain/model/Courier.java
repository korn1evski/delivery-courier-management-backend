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
     * Moves along the streets towards {@code target} by at most {@code maxCells}.
     * Couriers are always on a street: at an intersection, on a horizontal street (y is a whole
     * number) or on a vertical street (x is a whole number). They never cut across a block.
     *
     * @return the number of cells actually moved
     */
    public double moveTowards(Point target, double maxCells) {
        double remaining = maxCells;
        while (remaining > 1e-9 && !position.sameAs(target)) {
            Point next = nextWaypoint(position, target);
            double distance = position.manhattanCells(next);
            double step = Math.min(distance, remaining);
            double ratio = distance == 0 ? 1 : step / distance;
            position = new Point(position.x() + (next.x() - position.x()) * ratio,
                    position.y() + (next.y() - position.y()) * ratio);
            remaining -= step;
        }
        return maxCells - remaining;
    }

    /**
     * Next corner on the street route from {@code p} to {@code t}: horizontal first when possible,
     * otherwise first to the nearest intersection in the direction of the target.
     */
    static Point nextWaypoint(Point p, Point t) {
        boolean pxStreet = isWhole(p.x());
        boolean pyStreet = isWhole(p.y());
        // Same street: go straight there.
        if ((pyStreet && same(p.y(), t.y())) || (pxStreet && same(p.x(), t.x()))) {
            return t;
        }
        if (!pyStreet) {
            // On a vertical street between intersections: reach a horizontal street first.
            return new Point(p.x(), toward(p.y(), t.y()));
        }
        if (!pxStreet) {
            // On a horizontal street between intersections.
            return new Point(isWhole(t.x()) ? t.x() : toward(p.x(), t.x()), p.y());
        }
        // At an intersection: along x first (towards a vertical street of the target), then y.
        return isWhole(t.x()) ? new Point(t.x(), p.y()) : new Point(p.x(), t.y());
    }

    private static boolean isWhole(double v) {
        return Math.abs(v - Math.rint(v)) < 1e-9;
    }

    private static boolean same(double a, double b) {
        return Math.abs(a - b) < 1e-9;
    }

    private static double toward(double from, double to) {
        return to > from ? Math.ceil(from) : Math.floor(from);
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
