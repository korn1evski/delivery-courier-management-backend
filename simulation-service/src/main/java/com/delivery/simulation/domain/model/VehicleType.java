package com.delivery.simulation.domain.model;

/**
 * Transport options for couriers. Values are simulated, not real tariffs.
 * Costs are in MDL.
 */
public enum VehicleType {
    //        speed km/h, MDL per km, fixed fee MDL, max weight kg, max route km
    BICYCLE(15, 4.0, 15.0, 8.0, 8.0),
    SCOOTER(25, 6.0, 20.0, 20.0, 15.0),
    CAR(35, 10.0, 30.0, 50.0, 100.0);

    private final double speedKmh;
    private final double costPerKm;
    private final double fixedFee;
    private final double maxWeightKg;
    private final double maxRouteKm;

    VehicleType(double speedKmh, double costPerKm, double fixedFee, double maxWeightKg, double maxRouteKm) {
        this.speedKmh = speedKmh;
        this.costPerKm = costPerKm;
        this.fixedFee = fixedFee;
        this.maxWeightKg = maxWeightKg;
        this.maxRouteKm = maxRouteKm;
    }

    public double speedKmh() { return speedKmh; }
    public double costPerKm() { return costPerKm; }
    public double fixedFee() { return fixedFee; }
    public double maxWeightKg() { return maxWeightKg; }
    public double maxRouteKm() { return maxRouteKm; }

    /** Kilometres covered in one virtual minute. */
    public double kmPerMinute() { return speedKmh / 60.0; }
}
