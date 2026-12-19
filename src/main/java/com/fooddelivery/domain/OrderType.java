package com.fooddelivery.domain;

import com.fooddelivery.exception.InvalidOrderException;

/**
 * The type of an order (US5.1, US5.2).
 * <ul>
 *     <li>{@link #STANDARD}: normal delivery.</li>
 *     <li>{@link #EXPRESS}: faster delivery, adds a fixed amount to the delivery fee.</li>
 *     <li>{@link #SCHEDULED}: delivered at a chosen time in the future.</li>
 * </ul>
 * Replaces the plain strings "STANDARD", "EXPRESS" and "SCHEDULED" that were
 * compared in several places (Primitive Obsession).
 *
 * @author khaledmareimed
 * @author zainsiksik
 */
public enum OrderType {
    /** Normal delivery. */
    STANDARD,
    /** Faster delivery for an extra fee. */
    EXPRESS,
    /** Delivery at a chosen time in the future. */
    SCHEDULED;

    /**
     * Converts the text used by the screens and the database to an order type.
     *
     * @param text the type name; {@code null} means {@link #STANDARD}
     * @return the matching order type
     * @throws InvalidOrderException if the text is not a known order type
     */
    public static OrderType fromText(String text) {
        if (text == null) {
            return STANDARD;
        }
        for (OrderType type : values()) {
            if (type.name().equals(text)) {
                return type;
            }
        }
        throw new InvalidOrderException("Unknown order type: " + text);
    }
}
