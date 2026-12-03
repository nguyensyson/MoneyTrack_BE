package com.money.moneytrack_be.enums;

/** Where the layout shown to a user comes from. */
public enum DashboardSource {
    /** Saved by the user. */
    CUSTOM,
    /** The admin's default template. */
    DEFAULT,
    /** Built-in layout, used when there is no default template. */
    FALLBACK
}
