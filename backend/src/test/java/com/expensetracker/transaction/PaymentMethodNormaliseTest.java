package com.expensetracker.transaction;

import com.expensetracker.account.AccountType;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PaymentMethodNormaliseTest {

    @Test
    void cardAccountIsAlwaysCardNeverCash() {
        assertEquals(PaymentMethod.CARD, TransactionService.normaliseMethod(AccountType.CREDIT_CARD, PaymentMethod.CASH));
        assertEquals(PaymentMethod.CARD, TransactionService.normaliseMethod(AccountType.CREDIT_CARD, null));
        // RuPay credit card on UPI stays UPI.
        assertEquals(PaymentMethod.UPI, TransactionService.normaliseMethod(AccountType.CREDIT_CARD, PaymentMethod.UPI));
    }

    @Test
    void cashAccountIsAlwaysCash() {
        assertEquals(PaymentMethod.CASH, TransactionService.normaliseMethod(AccountType.CASH, PaymentMethod.UPI));
    }

    @Test
    void bankAndWalletDefaultToUpiButKeepExplicitChoice() {
        assertEquals(PaymentMethod.UPI, TransactionService.normaliseMethod(AccountType.BANK, null));
        assertEquals(PaymentMethod.UPI, TransactionService.normaliseMethod(AccountType.WALLET, null));
        assertEquals(PaymentMethod.NEFT, TransactionService.normaliseMethod(AccountType.BANK, PaymentMethod.NEFT));
    }
}
