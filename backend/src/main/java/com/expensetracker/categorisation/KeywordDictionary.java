package com.expensetracker.categorisation;

import com.expensetracker.transaction.Direction;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Built-in, India-specific merchant/keyword knowledge. This is the lowest-precedence suggestion source:
 * the user's own rules and history always win. Category paths use "Parent" or "Parent > Child" and refer to
 * {@link com.expensetracker.category.DefaultCategories} names.
 */
public final class KeywordDictionary {

    public enum Hint { CATEGORY, CREDIT_CARD_PAYMENT, SELF_TRANSFER, LENT_OR_REPAID }

    public record Match(Hint hint, String categoryPath, double confidence, String keyword) {
    }

    private record Entry(String keyword, String path, Direction direction, double confidence) {
    }

    private static final double STRONG = 0.80;
    private static final double MEDIUM = 0.65;

    private static final List<Entry> ENTRIES = List.of(
            e("SWIGGY INSTAMART", "Groceries"), e("INSTAMART", "Groceries"),
            e("SWIGGY", "Food & Dining > Food Delivery"), e("ZOMATO", "Food & Dining > Food Delivery"),
            e("EATSURE", "Food & Dining > Food Delivery"), e("DOMINOS", "Food & Dining > Food Delivery"),
            e("STARBUCKS", "Food & Dining > Cafes"), e("CHAAYOS", "Food & Dining > Cafes"), e("CAFE COFFEE DAY", "Food & Dining > Cafes"),
            e("MCDONALDS", "Food & Dining > Restaurants"), e("KFC", "Food & Dining > Restaurants"), e("RESTAURANT", "Food & Dining > Restaurants", MEDIUM),
            e("BLINKIT", "Groceries"), e("ZEPTO", "Groceries"), e("BIGBASKET", "Groceries"), e("DMART", "Groceries"),
            e("JIOMART", "Groceries"), e("MORE RETAIL", "Groceries"), e("RATNADEEP", "Groceries"), e("KIRANA", "Groceries", MEDIUM),
            e("AMAZON", "Shopping > Online Shopping", MEDIUM), e("FLIPKART", "Shopping > Online Shopping"),
            e("MEESHO", "Shopping > Online Shopping"), e("MYNTRA", "Shopping > Clothing"), e("AJIO", "Shopping > Clothing"),
            e("CROMA", "Shopping > Electronics"), e("RELIANCE DIGITAL", "Shopping > Electronics"),
            e("UBER", "Transportation > Cab & Auto"), e("OLA", "Transportation > Cab & Auto"), e("RAPIDO", "Transportation > Cab & Auto"),
            e("NAMMA YATRI", "Transportation > Cab & Auto"), e("METRO", "Transportation > Public Transport", MEDIUM),
            e("FASTAG", "Transportation > Parking & Tolls"), e("PARKING", "Transportation > Parking & Tolls"),
            e("INDIAN OIL", "Fuel"), e("BHARAT PETROLEUM", "Fuel"), e("HP PETROL", "Fuel"), e("IOCL", "Fuel"),
            e("BPCL", "Fuel"), e("HPCL", "Fuel"), e("SHELL", "Fuel", MEDIUM), e("PETROL", "Fuel"), e("FUEL", "Fuel", MEDIUM),
            e("ELECTRICITY", "Bills & Utilities > Electricity"), e("BESCOM", "Bills & Utilities > Electricity"),
            e("TSSPDCL", "Bills & Utilities > Electricity"), e("TANGEDCO", "Bills & Utilities > Electricity"),
            e("MSEDCL", "Bills & Utilities > Electricity"), e("TATA POWER", "Bills & Utilities > Electricity"),
            e("ADANI ELECTRICITY", "Bills & Utilities > Electricity"), e("WATER", "Bills & Utilities > Water", MEDIUM),
            e("ACT FIBERNET", "Bills & Utilities > Internet"), e("BROADBAND", "Bills & Utilities > Internet"),
            e("JIOFIBER", "Bills & Utilities > Internet"), e("AIRTEL XSTREAM", "Bills & Utilities > Internet"),
            e("JIO", "Bills & Utilities > Mobile Recharge", MEDIUM), e("AIRTEL", "Bills & Utilities > Mobile Recharge", MEDIUM),
            e("VODAFONE", "Bills & Utilities > Mobile Recharge"), e("RECHARGE", "Bills & Utilities > Mobile Recharge", MEDIUM),
            e("INDANE", "Bills & Utilities > Gas"), e("BHARATGAS", "Bills & Utilities > Gas"), e("MAHANAGAR GAS", "Bills & Utilities > Gas"),
            e("NETFLIX", "Subscriptions"), e("SPOTIFY", "Subscriptions"), e("JIOHOTSTAR", "Subscriptions"),
            e("YOUTUBE PREMIUM", "Subscriptions"), e("PRIME VIDEO", "Subscriptions"), e("APPLE COM BILL", "Subscriptions"),
            e("GOOGLE PLAY", "Subscriptions", MEDIUM), e("SONYLIV", "Subscriptions"), e("ZEE5", "Subscriptions"),
            e("BOOKMYSHOW", "Entertainment > Movies & Events"), e("PVR", "Entertainment > Movies & Events"),
            e("INOX", "Entertainment > Movies & Events"), e("DISTRICT", "Entertainment > Movies & Events", MEDIUM),
            e("IRCTC", "Travel > Trains"), e("INDIGO", "Travel > Flights"), e("AIR INDIA", "Travel > Flights"),
            e("AKASA", "Travel > Flights"), e("MAKEMYTRIP", "Travel"), e("GOIBIBO", "Travel"), e("CLEARTRIP", "Travel"),
            e("OYO", "Travel > Hotels"), e("AIRBNB", "Travel > Hotels"), e("REDBUS", "Travel"),
            e("APOLLO PHARMACY", "Medical > Pharmacy"), e("PHARMEASY", "Medical > Pharmacy"), e("NETMEDS", "Medical > Pharmacy"),
            e("TATA 1MG", "Medical > Pharmacy"), e("MEDPLUS", "Medical > Pharmacy"), e("PHARMACY", "Medical > Pharmacy"),
            e("HOSPITAL", "Medical > Doctor & Hospital"), e("CLINIC", "Medical > Doctor & Hospital"), e("DIAGNOSTIC", "Medical > Doctor & Hospital"),
            e("LIC", "Insurance", MEDIUM), e("INSURANCE", "Insurance"), e("POLICYBAZAAR", "Insurance"),
            e("SCHOOL", "Education", MEDIUM), e("COLLEGE", "Education", MEDIUM), e("UDEMY", "Education"), e("COURSERA", "Education"),
            e("URBAN COMPANY", "Personal Care"), e("SALON", "Personal Care"), e("NYKAA", "Personal Care"),
            e("EMI", "EMI & Loans", MEDIUM), e("LOAN", "EMI & Loans", MEDIUM), e("BAJAJ FINANCE", "EMI & Loans"),
            e("ZERODHA", "Investments > Stocks"), e("GROWW", "Investments > SIP & Mutual Funds"),
            e("SIP", "Investments > SIP & Mutual Funds", MEDIUM), e("MUTUAL FUND", "Investments > SIP & Mutual Funds"),
            e("BSE STAR MF", "Investments > SIP & Mutual Funds"), e("CAMS", "Investments > SIP & Mutual Funds", MEDIUM),
            e("CHARGES", "Bank Charges", MEDIUM), e("SMS CHG", "Bank Charges"), e("ANNUAL FEE", "Bank Charges"), e("GST", "Bank Charges", 0.5),
            e("INCOME TAX", "Tax Payments"), e("TIN NSDL", "Tax Payments"), e("ADVANCE TAX", "Tax Payments"),
            e("DONATION", "Donations"), e("CHARITY", "Donations"),
            e("TEMPLE", "Temple & Pooja", MEDIUM), e("MANDIR", "Temple & Pooja", MEDIUM), e("DEVASTHANAM", "Temple & Pooja"),
            e("DEVASTHANAMS", "Temple & Pooja"), e("TTD", "Temple & Pooja", MEDIUM), e("TIRUMALA", "Temple & Pooja"),
            e("SHIRDI", "Temple & Pooja", MEDIUM), e("SAI SANSTHAN", "Temple & Pooja"), e("ISKCON", "Temple & Pooja"),
            e("POOJA SAMAGRI", "Temple & Pooja"), e("PUJA SAMAGRI", "Temple & Pooja"),

            // ---- dairy, eggs, meat, bakery, sweets (generic items people pay a person/shop for) ----
            e("AMUL", "Groceries"), e("MOTHER DAIRY", "Groceries"), e("NANDINI", "Groceries"), e("MILKY MIST", "Groceries"),
            e("COUNTRY DELIGHT", "Groceries"), e("SUPR DAILY", "Groceries"), e("SUPRDAILY", "Groceries"), e("HERITAGE FOODS", "Groceries"),
            e("VIJAYA DAIRY", "Groceries"), e("AAROKYA", "Groceries"), e("DODLA DAIRY", "Groceries"), e("HATSUN", "Groceries"),
            e("MILK", "Groceries", MEDIUM), e("DOODH", "Groceries", MEDIUM), e("CURD", "Groceries", MEDIUM),
            e("PANEER", "Groceries", MEDIUM), e("GHEE", "Groceries", MEDIUM), e("DAIRY", "Groceries", MEDIUM),
            e("LICIOUS", "Groceries"), e("FRESHTOHOME", "Groceries"), e("FRESH TO HOME", "Groceries"), e("TENDER CUTS", "Groceries"),
            e("TENDERCUTS", "Groceries"), e("EGGS", "Groceries", MEDIUM), e("EGG", "Groceries", MEDIUM),
            e("CHICKEN", "Groceries", MEDIUM), e("MUTTON", "Groceries", MEDIUM), e("FISH", "Groceries", MEDIUM),
            e("MEAT", "Groceries", MEDIUM), e("PRAWNS", "Groceries", MEDIUM),
            e("SABZI", "Groceries > Vegetables", MEDIUM), e("SABJI", "Groceries > Vegetables", MEDIUM),
            e("VEGETABLES", "Groceries > Vegetables", MEDIUM), e("VEGETABLE", "Groceries > Vegetables", MEDIUM),
            e("VEGGIES", "Groceries > Vegetables", MEDIUM), e("FRUITS", "Groceries > Fruits", MEDIUM),
            e("FRUIT", "Groceries > Fruits", MEDIUM), e("BANANA", "Groceries > Fruits", MEDIUM),
            e("MANGO", "Groceries > Fruits", MEDIUM), e("COCONUT", "Groceries > Fruits", MEDIUM),
            e("ATTA", "Groceries", MEDIUM), e("RICE", "Groceries", MEDIUM), e("DAL", "Groceries", MEDIUM),
            e("PROVISIONS", "Groceries", MEDIUM), e("GROCERIES", "Groceries", MEDIUM), e("GROCERY", "Groceries", MEDIUM),
            e("HALDIRAM", "Food & Dining > Restaurants"), e("HALDIRAMS", "Food & Dining > Restaurants"),
            e("KARACHI BAKERY", "Food & Dining > Cafes"), e("BAKERY", "Food & Dining > Cafes", MEDIUM),
            e("MITHAI", "Food & Dining > Restaurants", MEDIUM), e("SWEETS", "Food & Dining > Restaurants", MEDIUM),
            e("BIRYANI", "Food & Dining > Restaurants", MEDIUM), e("PARADISE BIRYANI", "Food & Dining > Restaurants"),
            e("BAWARCHI", "Food & Dining > Restaurants"), e("MEHFIL", "Food & Dining > Restaurants"),
            e("PIZZA HUT", "Food & Dining > Food Delivery"), e("BURGER KING", "Food & Dining > Restaurants"),
            e("SUBWAY", "Food & Dining > Restaurants"), e("BEHROUZ", "Food & Dining > Food Delivery"),
            e("FAASOS", "Food & Dining > Food Delivery"), e("BOX8", "Food & Dining > Food Delivery"),
            e("CHAI POINT", "Food & Dining > Cafes"), e("CHAI SUTTA BAR", "Food & Dining > Cafes"),
            e("THIRD WAVE COFFEE", "Food & Dining > Cafes"), e("BLUE TOKAI", "Food & Dining > Cafes"),
            e("SLEEPY OWL", "Food & Dining > Cafes"), e("CHAI", "Food & Dining > Cafes", MEDIUM),
            e("COFFEE", "Food & Dining > Cafes", MEDIUM), e("CAFE", "Food & Dining > Cafes", MEDIUM),
            // ---- grocery / retail chains ----
            e("RELIANCE FRESH", "Groceries"), e("RELIANCE SMART", "Groceries"), e("SMART BAZAAR", "Groceries"),
            e("SPENCERS", "Groceries"), e("NATURES BASKET", "Groceries"), e("STAR BAZAAR", "Groceries"),
            e("VIJETHA", "Groceries"), e("Q MART", "Groceries"), e("HERITAGE FRESH", "Groceries"),
            e("FRESH MART", "Groceries", MEDIUM), e("SUPERMARKET", "Groceries", MEDIUM),
            e("GENERAL STORES", "Groceries", MEDIUM), e("GENERAL STORE", "Groceries", MEDIUM),
            e("AMAZON FRESH", "Groceries"), e("BBNOW", "Groceries"), e("BB NOW", "Groceries"),
            e("FLIPKART MINUTES", "Groceries"), e("DUNZO", "Groceries"), e("PORTER", "Transportation"),
            // ---- shopping / fashion / electronics ----
            e("AMAZON IN", "Shopping > Online Shopping"), e("TATA CLIQ", "Shopping > Online Shopping"),
            e("SNAPDEAL", "Shopping > Online Shopping"), e("NYKAA FASHION", "Shopping > Clothing"),
            e("ZARA", "Shopping > Clothing"), e("H AND M", "Shopping > Clothing"), e("UNIQLO", "Shopping > Clothing"),
            e("WESTSIDE", "Shopping > Clothing"), e("MAX FASHION", "Shopping > Clothing"), e("PANTALOONS", "Shopping > Clothing"),
            e("TRENDS", "Shopping > Clothing", MEDIUM), e("SHOPPERS STOP", "Shopping > Clothing"),
            e("LIFESTYLE", "Shopping > Clothing", MEDIUM), e("DECATHLON", "Shopping > Clothing"),
            e("BATA", "Shopping > Clothing"), e("CLOTHES", "Shopping > Clothing", MEDIUM),
            e("SHOES", "Shopping > Clothing", MEDIUM), e("VIJAY SALES", "Shopping > Electronics"),
            e("POORVIKA", "Shopping > Electronics"), e("SANGEETHA", "Shopping > Electronics"),
            e("APPLE STORE", "Shopping > Electronics"), e("SAMSUNG", "Shopping > Electronics", MEDIUM),
            e("IKEA", "Shopping"), e("PEPPERFRY", "Shopping"), e("URBAN LADDER", "Shopping"),
            e("FIRSTCRY", "Shopping"), e("MAMAEARTH", "Personal Care"), e("MINIMALIST", "Personal Care"),
            e("THE MAN COMPANY", "Personal Care"), e("BEARDO", "Personal Care"), e("WOW SKIN", "Personal Care"),
            e("SHAMPOO", "Personal Care", MEDIUM), e("SOAP", "Personal Care", MEDIUM),
            // ---- transport / fuel ----
            e("INDIAN RAILWAYS", "Travel > Trains"), e("REDBUS", "Travel"), e("ABHIBUS", "Travel"),
            e("BMTC", "Transportation > Public Transport"), e("TSRTC", "Transportation > Public Transport"),
            e("APSRTC", "Transportation > Public Transport"), e("KSRTC", "Transportation > Public Transport"),
            e("DELHI METRO", "Transportation > Public Transport"), e("DMRC", "Transportation > Public Transport"),
            e("HYDERABAD METRO", "Transportation > Public Transport"), e("BUS PASS", "Transportation > Public Transport"),
            e("BUS", "Transportation > Public Transport", MEDIUM), e("CAB", "Transportation > Cab & Auto", MEDIUM),
            e("AUTO RICKSHAW", "Transportation > Cab & Auto", MEDIUM), e("DIESEL", "Fuel", MEDIUM),
            e("CNG", "Fuel", MEDIUM), e("NAYARA", "Fuel"), e("ESSAR PETROL", "Fuel"),
            e("TOLL", "Transportation > Parking & Tolls", MEDIUM), e("NHAI", "Transportation > Parking & Tolls"),
            // ---- utilities / telecom ----
            e("APCPDCL", "Bills & Utilities > Electricity"), e("APEPDCL", "Bills & Utilities > Electricity"),
            e("TGSPDCL", "Bills & Utilities > Electricity"), e("WBSEDCL", "Bills & Utilities > Electricity"),
            e("KSEB", "Bills & Utilities > Electricity"), e("TORRENT POWER", "Bills & Utilities > Electricity"),
            e("BSES", "Bills & Utilities > Electricity"), e("ELECTRIC BILL", "Bills & Utilities > Electricity", MEDIUM),
            e("WATER BILL", "Bills & Utilities > Water", MEDIUM), e("HMWSSB", "Bills & Utilities > Water"),
            e("BWSSB", "Bills & Utilities > Water"), e("BISLERI", "Bills & Utilities > Water", MEDIUM),
            e("HATHWAY", "Bills & Utilities > Internet"),
            e("YOU BROADBAND", "Bills & Utilities > Internet"), e("EXCITEL", "Bills & Utilities > Internet"),
            e("BSNL", "Bills & Utilities > Mobile Recharge"), e("VI", "Bills & Utilities > Mobile Recharge", MEDIUM),
            e("MOBILE RECHARGE", "Bills & Utilities > Mobile Recharge", MEDIUM),
            e("DTH", "Bills & Utilities > Mobile Recharge", MEDIUM), e("TATA PLAY", "Bills & Utilities > Mobile Recharge"),
            e("DISH TV", "Bills & Utilities > Mobile Recharge"), e("SUN DIRECT", "Bills & Utilities > Mobile Recharge"),
            e("HP GAS", "Bills & Utilities > Gas"), e("GAS CYLINDER", "Bills & Utilities > Gas", MEDIUM),
            e("LPG", "Bills & Utilities > Gas", MEDIUM), e("ADANI GAS", "Bills & Utilities > Gas"),
            e("SOCIETY MAINTENANCE", "Bills & Utilities", MEDIUM), e("MAINTENANCE", "Bills & Utilities", MEDIUM),
            e("NOBROKER", "Rent"), e("NESTAWAY", "Rent"), e("HOUSE RENT", "Rent", MEDIUM), e("RENT", "Rent", MEDIUM),
            e("MAID", "Household Help", MEDIUM), e("HOUSE HELP", "Household Help", MEDIUM),
            e("COOK", "Household Help", MEDIUM), e("DRIVER SALARY", "Household Help", MEDIUM),
            // ---- health ----
            e("THYROCARE", "Medical > Doctor & Hospital"), e("DR LAL PATHLABS", "Medical > Doctor & Hospital"),
            e("LAL PATHLABS", "Medical > Doctor & Hospital"), e("VIJAYA DIAGNOSTIC", "Medical > Doctor & Hospital"),
            e("METROPOLIS", "Medical > Doctor & Hospital"), e("SRL DIAGNOSTICS", "Medical > Doctor & Hospital"),
            e("APOLLO HOSPITALS", "Medical > Doctor & Hospital"), e("FORTIS", "Medical > Doctor & Hospital"),
            e("MAX HEALTHCARE", "Medical > Doctor & Hospital"), e("MANIPAL HOSPITAL", "Medical > Doctor & Hospital"),
            e("PRACTO", "Medical > Doctor & Hospital"), e("DENTIST", "Medical > Doctor & Hospital", MEDIUM),
            e("MEDICINE", "Medical > Pharmacy", MEDIUM), e("MEDICINES", "Medical > Pharmacy", MEDIUM),
            e("DAWAI", "Medical > Pharmacy", MEDIUM), e("CHEMIST", "Medical > Pharmacy", MEDIUM),
            e("WELLNESS FOREVER", "Medical > Pharmacy"), e("TRUSTED TABLETS", "Medical > Pharmacy"),
            // ---- insurance / education / fitness / salon ----
            e("HDFC ERGO", "Insurance"), e("ICICI LOMBARD", "Insurance"), e("STAR HEALTH", "Insurance"),
            e("NIVA BUPA", "Insurance"), e("MAX LIFE", "Insurance"), e("HDFC LIFE", "Insurance"),
            e("SBI LIFE", "Insurance"), e("ACKO", "Insurance"), e("DIGIT INSURANCE", "Insurance"),
            e("PREMIUM", "Insurance", MEDIUM),
            e("BYJUS", "Education"), e("UNACADEMY", "Education"), e("VEDANTU", "Education"),
            e("PHYSICS WALLAH", "Education"), e("SCALER", "Education"), e("UPGRAD", "Education"),
            e("TUITION", "Education", MEDIUM), e("SCHOOL FEES", "Education", MEDIUM),
            e("COLLEGE FEES", "Education", MEDIUM), e("BOOKS", "Education", MEDIUM),
            e("CULTFIT", "Hobbies"), e("CULT FIT", "Hobbies"), e("CUREFIT", "Hobbies"),
            e("GOLDS GYM", "Hobbies"), e("ANYTIME FITNESS", "Hobbies"), e("GYM", "Hobbies", MEDIUM),
            e("YOGA", "Hobbies", MEDIUM), e("HAIRCUT", "Personal Care", MEDIUM),
            e("LAKME SALON", "Personal Care"), e("NATURALS SALON", "Personal Care"),
            e("GREEN TRENDS", "Personal Care"), e("SPA", "Personal Care", MEDIUM),
            // ---- travel ----
            e("VISTARA", "Travel > Flights"), e("SPICEJET", "Travel > Flights"), e("GO FIRST", "Travel > Flights"),
            e("EMIRATES", "Travel > Flights"), e("QATAR AIRWAYS", "Travel > Flights"),
            e("FLIGHT", "Travel > Flights", MEDIUM), e("HOTEL", "Travel > Hotels", MEDIUM),
            e("TREEBO", "Travel > Hotels"), e("FABHOTELS", "Travel > Hotels"), e("TAJ HOTELS", "Travel > Hotels"),
            e("IXIGO", "Travel"), e("EASEMYTRIP", "Travel"), e("YATRA", "Travel"),
            // ---- subscriptions / entertainment ----
            e("CHATGPT", "Subscriptions"), e("OPENAI", "Subscriptions"), e("CLAUDE", "Subscriptions"),
            e("ANTHROPIC", "Subscriptions"), e("GITHUB", "Subscriptions"), e("ICLOUD", "Subscriptions"),
            e("GOOGLE ONE", "Subscriptions"), e("GOOGLE STORAGE", "Subscriptions"), e("MICROSOFT", "Subscriptions", MEDIUM),
            e("ADOBE", "Subscriptions"), e("NOTION", "Subscriptions"), e("DISNEY HOTSTAR", "Subscriptions"),
            e("AMAZON PRIME", "Subscriptions"), e("PRIME MEMBERSHIP", "Subscriptions"),
            e("AUDIBLE", "Subscriptions"), e("KINDLE", "Subscriptions", MEDIUM),
            e("CINEPOLIS", "Entertainment > Movies & Events"), e("MOVIE", "Entertainment > Movies & Events", MEDIUM),
            e("CINEMA", "Entertainment > Movies & Events", MEDIUM),
            // ---- money: investments, loans, charges, tax ----
            e("UPSTOX", "Investments > Stocks"), e("ANGEL ONE", "Investments > Stocks"),
            e("DHAN", "Investments > Stocks"), e("KITE", "Investments > Stocks", MEDIUM),
            e("KUVERA", "Investments > SIP & Mutual Funds"), e("COIN BY ZERODHA", "Investments > SIP & Mutual Funds"),
            e("MF CENTRAL", "Investments > SIP & Mutual Funds"), e("KFINTECH", "Investments > SIP & Mutual Funds"),
            e("PPF", "Investments > Deposits & Schemes", MEDIUM), e("NPS", "Investments > Deposits & Schemes", MEDIUM),
            e("FIXED DEPOSIT", "Investments > Deposits & Schemes", MEDIUM),
            e("HOME LOAN", "EMI & Loans", MEDIUM), e("CAR LOAN", "EMI & Loans", MEDIUM),
            e("PERSONAL LOAN", "EMI & Loans", MEDIUM), e("HDFC LOANS", "EMI & Loans"),
            e("TATA CAPITAL", "EMI & Loans"), e("FULLERTON", "EMI & Loans"), e("HOME CREDIT", "EMI & Loans"),
            e("LATE FEE", "Bank Charges", MEDIUM), e("PENALTY", "Bank Charges", MEDIUM),
            e("PROPERTY TAX", "Tax Payments", MEDIUM), e("ROAD TAX", "Tax Payments", MEDIUM),
            e("CHALLAN", "Tax Payments", MEDIUM),
            // ---- temple / donations / gifts / family ----
            e("POOJA", "Temple & Pooja", MEDIUM), e("PUJA", "Temple & Pooja", MEDIUM),
            e("PRASADAM", "Temple & Pooja", MEDIUM), e("HUNDI", "Temple & Pooja", MEDIUM),
            e("GURUDWARA", "Donations", MEDIUM), e("CHURCH", "Donations", MEDIUM),
            e("PM CARES", "Donations"), e("AKSHAYA PATRA", "Donations"),
            e("BIRTHDAY", "Gifts", MEDIUM), e("GIFT", "Gifts", MEDIUM), e("SHAGUN", "Gifts", MEDIUM),
            e("POCKET MONEY", "Family Expenses", MEDIUM),
            // income
            c("SALARY", "Salary", 0.90), c("SAL CREDIT", "Salary", 0.90), c("PAYROLL", "Salary", 0.85),
            c("INTEREST", "Interest", 0.85), c("INT PD", "Interest", 0.85), c("INT CREDIT", "Interest", 0.85),
            c("DIVIDEND", "Dividends", 0.85), c("CASHBACK", "Cashback & Rewards", 0.85), c("REWARD", "Cashback & Rewards", 0.7),
            c("RENT RECEIVED", "Rental Income", 0.8)
    );

    private static final List<String> CARD_PAYMENT = List.of(
            "CREDIT CARD", "CC PAYMENT", "CARD PAYMENT", "CRED CLUB", "BILLDESK CC", "AUTOPAY CC", "CC BILL");
    private static final List<String> SELF_TRANSFER = List.of("SELF TRANSFER", "OWN ACCOUNT", "TO SELF", "SELF A/C", " SELF ");

    /** Number of built-in keyword entries (for tests and diagnostics). */
    public static int entryCount() {
        return ENTRIES.size();
    }

    private KeywordDictionary() {
    }

    private static Entry e(String k, String path) {
        return new Entry(k, path, Direction.DEBIT, STRONG);
    }

    private static Entry e(String k, String path, double conf) {
        return new Entry(k, path, Direction.DEBIT, conf);
    }

    private static Entry c(String k, String path, double conf) {
        return new Entry(k, path, Direction.CREDIT, conf);
    }

    public static Optional<Match> lookup(String merchantName, String description, Direction direction) {
        String haystack = " " + ((merchantName == null ? "" : merchantName) + " " + (description == null ? "" : description))
                .toUpperCase(Locale.ROOT).replaceAll("[^A-Z0-9 ]", " ").replaceAll("\\s+", " ") + " ";
        if (direction == Direction.DEBIT) {
            for (String k : CARD_PAYMENT) {
                if (haystack.contains(" " + k + " ")) return Optional.of(new Match(Hint.CREDIT_CARD_PAYMENT, null, 0.85, k));
            }
        }
        for (String k : SELF_TRANSFER) {
            String needle = k.startsWith(" ") ? k : " " + k + " ";
            if (haystack.contains(needle)) return Optional.of(new Match(Hint.SELF_TRANSFER, null, 0.75, k.trim()));
        }
        // Longest keyword wins, so "SWIGGY INSTAMART" beats "SWIGGY" and "AMAZON FRESH"
        // beats "AMAZON" regardless of declaration order; ties go to higher confidence.
        Entry best = null;
        for (Entry entry : ENTRIES) {
            if (entry.direction() != direction) continue;
            if (!haystack.contains(" " + entry.keyword() + " ")) continue;
            if (best == null || entry.keyword().length() > best.keyword().length()
                    || (entry.keyword().length() == best.keyword().length() && entry.confidence() > best.confidence())) {
                best = entry;
            }
        }
        if (best != null) {
            return Optional.of(new Match(Hint.CATEGORY, best.path(), best.confidence(), best.keyword()));
        }
        return Optional.empty();
    }
}
