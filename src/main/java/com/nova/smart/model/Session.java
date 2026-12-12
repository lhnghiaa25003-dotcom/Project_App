package com.nova.smart.model;

/** Authenticated identity; services recheck account status and role on every request. */
public record Session(long userId, String username, String fullName, String role) {}
