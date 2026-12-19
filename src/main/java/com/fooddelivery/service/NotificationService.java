package com.fooddelivery.service;

import java.util.List;

/**
 * Sends notifications to users. Mocked in the tests.
 */
public interface NotificationService {

    /**
     * Stores a message for a user.
     *
     * @param userId  who receives the message (customer or driver id)
     * @param message the text shown to the user
     */
    void send(String userId, String message);

    /**
     * Returns the messages sent to a user, oldest first.
     *
     * @param userId the user id
     * @return the user's messages, oldest first
     */
    List<String> getNotifications(String userId);
}
