package com.clinicwaiting;

public enum WaitTimeStatus {
    /** There is a waiting time for today. */
    AVAILABLE,
    /** The clinic is open, but staff have not saved a time today. */
    NO_DATA,
    /** The clinic is closed now. */
    CLOSED
}
