package edu.uta.mavreserve.service;

/** A rule was broken (wrong role, room taken, bad input). The message is shown to the user. */
public class ServiceException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    public ServiceException(String message) {
        super(message);
    }
}
