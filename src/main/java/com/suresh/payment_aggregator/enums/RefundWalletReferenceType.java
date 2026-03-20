package com.suresh.payment_aggregator.enums;

public enum RefundWalletReferenceType {
    REFUND_RESERVE_FUND,
    REFUND_DEBIT, 
    REFUND_REVERSAL, // refund fail hone par wapas wallet me
    RESERVE_RELEASE // wallet se merchant balance me transfer

}
