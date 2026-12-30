package com.wepick.booking.security;

/** Identifiers come only from a verified JWT, never from the request body. */
public record AuthenticatedUser(long userId, String role) {
    public boolean isCustomer() { return "CUSTOMER".equals(role); }
}
