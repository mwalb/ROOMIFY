package org.com.util

/**
 * Returns the current local date-time as an ISO-8601 string (e.g. `2027-01-01T14:05:12`)
 * so optimistic chat bubbles and notifications immediately display an accurate local timestamp.
 */
expect fun currentLocalIsoTimestamp(): String
