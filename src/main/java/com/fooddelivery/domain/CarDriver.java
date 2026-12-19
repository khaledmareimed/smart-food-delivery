package com.fooddelivery.domain;

/**
 * Cars can take large orders (10 items or more) and any distance.
 */
public class CarDriver extends Driver {

    /**
     * Creates an available car driver.
     *
     * @param id       unique identifier
     * @param name     display name
     * @param location where the driver is now
     * @param speedKmh average speed in km/h
     */
    public CarDriver(String id, String name, Location location, double speedKmh) {
        super(id, name, location, speedKmh);
    }

    @Override
    public String getType() {
        return "CAR";
    }

    @Override
    public boolean canDeliver(Order order) {
        return true;
    }
}
