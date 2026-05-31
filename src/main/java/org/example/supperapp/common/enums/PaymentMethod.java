package org.example.supperapp.common.enums;

/**
 * Payment method shared across order and payment modules.
 * Placed in common to avoid cross-module enum dependency.
 */
public enum PaymentMethod {
    VNPAY,
    MOMO,
    ZALOPAY,
    WALLET,
    COD
}
