package com.fooddelivery.domain;

/**
 * Motorcycles do medium distance trips (max 10 km), small orders.
 */
public class MotorcycleDriver extends Driver {

    /**
     * Creates an available motorcycle driver.
     *
     * @param id       unique identifier
     * @param name     display name
     * @param location where the driver is now
     * @param speedKmh average speed in km/h
     */
    public MotorcycleDriver(String id, String name, Location location, double speedKmh) {
        super(id, name, location, speedKmh);
    }

    @Override
    public String getType() {
        return "MOTORCYCLE";
    }

    @Override
    public double getMaxDistanceKm() {
        return 10;
    }

    @Override
    public boolean canDeliver(Order order) {
        if (order.getItemCount() >= 10) {
            return false;
        }
        return deliveryDistance(order) <= 10;
    }
}
