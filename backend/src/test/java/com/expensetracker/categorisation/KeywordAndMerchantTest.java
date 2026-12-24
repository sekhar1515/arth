package com.expensetracker.categorisation;

import com.expensetracker.merchant.MerchantNormaliser;
import com.expensetracker.transaction.Direction;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class KeywordAndMerchantTest {

    @Test
    void merchantAliasesCollapseLegalNames() {
        assertEquals("Swiggy", MerchantNormaliser.normalise("BUNDL TECHNOLOGIES PVT LTD").displayName());
        assertEquals("Swiggy", MerchantNormaliser.normalise("swiggy@icici").displayName());
        assertEquals("Swiggy", MerchantNormaliser.normalise("SWIGGY*ORDER 12345678").displayName());
        assertEquals("swiggy", MerchantNormaliser.normalise("SWIGGY").key());
        assertEquals("Ola", MerchantNormaliser.normalise("ANI TECHNOLOGIES PVT LTD").displayName());
    }

    @Test
    void unknownMerchantIsTitleCasedWithoutNoise() {
        var n = MerchantNormaliser.normalise("SHARMA GENERAL STORES PVT LTD");
        assertEquals("Sharma General Stores", n.displayName());
        assertEquals("sharmageneralstores", n.key());
    }

    @Test
    void personNameKept() {
        assertEquals("Rahul Kumar", MerchantNormaliser.normalise("RAHUL KUMAR").displayName());
    }

    @Test
    void swiggyIsFoodDeliveryButInstamartIsGroceries() {
        var food = KeywordDictionary.lookup("Swiggy", "UPI-SWIGGY-ORDER", Direction.DEBIT).orElseThrow();
        assertEquals("Food & Dining > Food Delivery", food.categoryPath());
        var groceries = KeywordDictionary.lookup("Swiggy", "SWIGGY INSTAMART ORDER", Direction.DEBIT).orElseThrow();
        assertEquals("Groceries", groceries.categoryPath());
    }

    @Test
    void salaryOnlyMatchesCredits() {
        assertEquals("Salary", KeywordDictionary.lookup("Acme", "NEFT SALARY NOV", Direction.CREDIT).orElseThrow().categoryPath());
        assertTrue(KeywordDictionary.lookup("Acme", "NEFT SALARY NOV", Direction.DEBIT).isEmpty());
    }

    @Test
    void creditCardBillPaymentIsATransferHint() {
        var m = KeywordDictionary.lookup(null, "BILLDESK CC PAYMENT HDFC CREDIT CARD", Direction.DEBIT).orElseThrow();
        assertEquals(KeywordDictionary.Hint.CREDIT_CARD_PAYMENT, m.hint());
    }

    @Test
    void wordBoundariesRespected() {
        // "OLA" must not match inside "COLA"
        assertTrue(KeywordDictionary.lookup("Coca Cola Store", "POS COCA COLA", Direction.DEBIT)
                .map(m -> !m.categoryPath().startsWith("Transportation")).orElse(true));
    }

    @Test
    void dictionaryCoversEverydayIndianSpending() {
        assertTrue(KeywordDictionary.entryCount() >= 300, "dictionary should stay broad: " + KeywordDictionary.entryCount());
        assertEquals("Groceries", KeywordDictionary.lookup("Amul", "UPI/AMUL PARLOUR", Direction.DEBIT).orElseThrow().categoryPath());
        assertEquals("Groceries", KeywordDictionary.lookup(null, "paid for milk", Direction.DEBIT).orElseThrow().categoryPath());
        assertEquals("Groceries > Vegetables", KeywordDictionary.lookup(null, "sabzi wala", Direction.DEBIT).orElseThrow().categoryPath());
        assertEquals("Groceries > Fruits", KeywordDictionary.lookup(null, "fruits", Direction.DEBIT).orElseThrow().categoryPath());
        assertEquals("Groceries", KeywordDictionary.lookup("Country Delight", "", Direction.DEBIT).orElseThrow().categoryPath());
        assertEquals("Groceries", KeywordDictionary.lookup("Licious", "", Direction.DEBIT).orElseThrow().categoryPath());
        assertEquals("Fuel", KeywordDictionary.lookup(null, "petrol", Direction.DEBIT).orElseThrow().categoryPath());
        assertEquals("Personal Care", KeywordDictionary.lookup(null, "haircut", Direction.DEBIT).orElseThrow().categoryPath());
        assertEquals("Subscriptions", KeywordDictionary.lookup("ChatGPT", "OPENAI CHATGPT SUBSCRIPTION", Direction.DEBIT).orElseThrow().categoryPath());
        assertEquals("Rent", KeywordDictionary.lookup("NoBroker", "", Direction.DEBIT).orElseThrow().categoryPath());
        assertEquals("Medical > Doctor & Hospital", KeywordDictionary.lookup("Thyrocare", "", Direction.DEBIT).orElseThrow().categoryPath());
        // brands are strong enough to auto-file; generic words only suggest
        assertEquals(0.80, KeywordDictionary.lookup("Amul", "", Direction.DEBIT).orElseThrow().confidence(), 0.001);
        assertEquals(0.65, KeywordDictionary.lookup(null, "milk", Direction.DEBIT).orElseThrow().confidence(), 0.001);
    }

    @Test
    void longestKeywordWinsRegardlessOfOrder() {
        assertEquals("Groceries", KeywordDictionary.lookup("Amazon", "AMAZON FRESH ORDER", Direction.DEBIT).orElseThrow().categoryPath());
        assertEquals("Shopping > Online Shopping", KeywordDictionary.lookup("Amazon", "AMAZON ORDER", Direction.DEBIT).orElseThrow().categoryPath());
        assertEquals("Groceries", KeywordDictionary.lookup("Swiggy", "SWIGGY INSTAMART", Direction.DEBIT).orElseThrow().categoryPath());
        assertEquals("Bills & Utilities > Internet", KeywordDictionary.lookup("Airtel", "AIRTEL XSTREAM FIBER", Direction.DEBIT).orElseThrow().categoryPath());
    }

    @Test
    void trulyUnknownStaysUnknown() {
        assertTrue(KeywordDictionary.lookup("Qwerty Zxcv", "UPI/QWERTY ZXCV/123456", Direction.DEBIT).isEmpty());
        assertTrue(KeywordDictionary.lookup("Rahul Kumar", "UPI/RAHUL KUMAR", Direction.DEBIT).isEmpty());
    }

    @Test
    void normaliserStripsBankNoiseSoMerchantsMatch() {
        assertEquals("Amul", MerchantNormaliser.normalise("UPI/DR/431212345678/AMUL PARLOUR/HDFC/amul@okhdfc").displayName());
        assertEquals("Swiggy Instamart", MerchantNormaliser.normalise("POS SWIGGY INSTAMART BANGALORE").displayName());
        assertEquals("Sharma General Stores", MerchantNormaliser.normalise("NEFT-SHARMA GENERAL STORES PVT LTD-HYDERABAD").displayName());
        assertEquals(MerchantNormaliser.normalise("AMUL").key(), MerchantNormaliser.normalise("UPI AMUL 9876543210").key());
    }
}
