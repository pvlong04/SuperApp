package org.example.supperapp.module.order.enums;

/**
 * @deprecated Use {@link org.example.supperapp.common.enums.PaymentMethod} instead.
 * This was moved to common.enums to avoid cross-module dependency
 * from the payment module importing order module enums.
 */
@Deprecated
public enum PaymentMethod {
    VNPAY,
    MOMO,
    ZALOPAY,
    WALLET,
    COD
}
