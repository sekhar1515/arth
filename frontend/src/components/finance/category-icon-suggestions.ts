/**
 * Suggests catchy icon + colour styles for a category name as the user types.
 * Pure and dependency-free so it can be unit tested and reused by the new and
 * edit category dialogs. Matching is keyword based (normalised, singularised,
 * multi-word phrases first) with an Indian household vocabulary: sabzi, kirana,
 * chai, pooja, maid, recharge, OTT and friends.
 */

export interface CategoryStyleSuggestion {
  icon: string;
  color: string;
  label: string;
}

interface Rule {
  keywords: string[];
  styles: CategoryStyleSuggestion[];
}

const s = (icon: string, color: string, label: string): CategoryStyleSuggestion => ({ icon, color, label });

const RULES: Rule[] = [
  { keywords: ["vegetable", "sabzi", "sabji", "veggie", "greens"], styles: [s("carrot", "#16A34A", "Carrot green"), s("salad", "#65A30D", "Fresh salad"), s("sprout", "#059669", "Sprout"), s("leaf", "#15803D", "Leafy green")] },
  { keywords: ["fruit", "fruits"], styles: [s("apple", "#DC2626", "Apple red"), s("cherry", "#E11D48", "Cherry"), s("banana", "#EAB308", "Banana yellow"), s("grape", "#7C3AED", "Grape purple")] },
  { keywords: ["banana"], styles: [s("banana", "#EAB308", "Banana yellow"), s("apple", "#DC2626", "Apple red")] },
  { keywords: ["mango", "alphonso"], styles: [s("citrus", "#F59E0B", "Mango gold"), s("banana", "#EAB308", "Banana yellow")] },
  { keywords: ["citrus", "orange", "lemon", "lime", "mosambi"], styles: [s("citrus", "#F97316", "Citrus orange"), s("apple", "#DC2626", "Apple red")] },
  { keywords: ["grocery", "groceries", "kirana", "supermarket", "provisions", "ration"], styles: [s("shopping-basket", "#0F766E", "Basket teal"), s("store", "#B45309", "Kirana amber"), s("wheat", "#CA8A04", "Grain gold"), s("milk", "#0284C7", "Milk blue")] },
  { keywords: ["milk", "dairy", "curd", "paneer", "cheese", "butter", "ghee"], styles: [s("milk", "#0284C7", "Milk blue"), s("egg", "#F59E0B", "Egg yolk")] },
  { keywords: ["egg", "eggs"], styles: [s("egg", "#F59E0B", "Egg yolk"), s("drumstick", "#B45309", "Drumstick")] },
  { keywords: ["meat", "chicken", "mutton", "non veg", "nonveg"], styles: [s("drumstick", "#B91C1C", "Chicken red"), s("beef", "#991B1B", "Meat maroon")] },
  { keywords: ["fish", "seafood", "prawn", "crab"], styles: [s("fish", "#0891B2", "Fish cyan"), s("droplets", "#0284C7", "Water blue")] },
  { keywords: ["chai", "tea", "coffee", "cafe", "cappuccino", "latte"], styles: [s("coffee", "#92400E", "Chai brown"), s("croissant", "#D97706", "Bakery amber"), s("cookie", "#B45309", "Cookie")] },
  { keywords: ["biryani", "rice", "meal", "thali", "lunch", "dinner", "food", "restaurant", "eating out", "dining", "zomato", "swiggy"], styles: [s("utensils", "#EA580C", "Food orange"), s("soup", "#DC2626", "Hot soup"), s("pizza", "#E11D48", "Pizza pink"), s("sandwich", "#F59E0B", "Sandwich")] },
  { keywords: ["pizza", "burger", "fast food", "junk"], styles: [s("pizza", "#E11D48", "Pizza pink"), s("sandwich", "#F59E0B", "Sandwich"), s("popcorn", "#EAB308", "Popcorn")] },
  { keywords: ["sweet", "mithai", "dessert", "cake", "bakery", "ice cream", "chocolate", "candy"], styles: [s("cake-slice", "#DB2777", "Cake pink"), s("ice-cream-cone", "#F472B6", "Ice cream"), s("candy", "#A855F7", "Candy purple"), s("cookie", "#B45309", "Cookie")] },
  { keywords: ["snack", "namkeen", "biscuit", "chips", "popcorn"], styles: [s("popcorn", "#EAB308", "Popcorn"), s("cookie", "#D97706", "Cookie"), s("candy", "#DB2777", "Candy")] },
  { keywords: ["bread", "atta", "flour", "wheat", "roti"], styles: [s("wheat", "#CA8A04", "Wheat gold"), s("croissant", "#D97706", "Croissant")] },
  { keywords: ["beer", "wine", "alcohol", "bar", "liquor", "party drink"], styles: [s("beer", "#D97706", "Beer amber"), s("wine", "#881337", "Wine")] },
  { keywords: ["pooja", "puja", "temple", "mandir", "god", "festival", "diwali", "religious"], styles: [s("temple", "#EA580C", "Temple saffron"), s("flame", "#F97316", "Diya flame"), s("flower-2", "#DB2777", "Flower"), s("sparkles", "#EAB308", "Sparkles")] },
  { keywords: ["flower", "plant", "garden", "gardening"], styles: [s("flower-2", "#DB2777", "Flower pink"), s("sprout", "#16A34A", "Sprout"), s("leaf", "#059669", "Leaf")] },
  { keywords: ["maid", "house help", "cook", "cleaning", "housekeeping", "bai"], styles: [s("sparkles", "#0EA5E9", "Clean sparkle"), s("home", "#0F766E", "Home teal"), s("users", "#7C3AED", "Helper")] },
  { keywords: ["driver", "cab", "taxi", "uber", "ola", "auto", "rickshaw"], styles: [s("car", "#2563EB", "Car blue"), s("fuel", "#DC2626", "Fuel red")] },
  { keywords: ["petrol", "diesel", "fuel", "gas station"], styles: [s("fuel", "#DC2626", "Fuel red"), s("flame", "#EA580C", "Flame")] },
  { keywords: ["car", "vehicle", "bike service", "garage", "mechanic", "repair"], styles: [s("car", "#2563EB", "Car blue"), s("wrench", "#475569", "Wrench"), s("bike", "#059669", "Bike")] },
  { keywords: ["bike", "bicycle", "cycle", "scooter", "motorcycle"], styles: [s("bike", "#059669", "Bike green"), s("fuel", "#DC2626", "Fuel")] },
  { keywords: ["bus", "metro", "train", "travel pass", "transport", "commute"], styles: [s("bus", "#F59E0B", "Bus yellow"), s("train-front", "#2563EB", "Train blue"), s("car", "#0F766E", "Car teal")] },
  { keywords: ["flight", "travel", "trip", "holiday", "vacation", "tour"], styles: [s("plane", "#0284C7", "Plane blue"), s("camera", "#7C3AED", "Camera"), s("backpack", "#EA580C", "Backpack")] },
  { keywords: ["hotel", "stay", "accommodation", "airbnb", "lodge"], styles: [s("bed-double", "#6366F1", "Hotel indigo"), s("building", "#0F766E", "Building")] },
  { keywords: ["rent", "house rent", "maintenance", "society", "apartment"], styles: [s("home", "#0F766E", "Home teal"), s("building", "#2563EB", "Building blue"), s("wallet", "#B45309", "Wallet")] },
  { keywords: ["electricity", "power", "light bill", "eb bill"], styles: [s("zap", "#EAB308", "Power yellow"), s("flame", "#F97316", "Flame")] },
  { keywords: ["water", "water bill", "tanker"], styles: [s("droplets", "#0284C7", "Water blue"), s("leaf", "#059669", "Leaf")] },
  { keywords: ["gas", "lpg", "cylinder", "cooking gas"], styles: [s("flame", "#EA580C", "Gas flame"), s("fuel", "#DC2626", "Fuel")] },
  { keywords: ["recharge", "mobile", "phone", "sim", "jio", "airtel", "prepaid", "postpaid"], styles: [s("smartphone", "#2563EB", "Phone blue"), s("wifi", "#0891B2", "Wi-Fi cyan"), s("zap", "#EAB308", "Recharge zap")] },
  { keywords: ["wifi", "broadband", "internet", "fiber", "fibre"], styles: [s("wifi", "#0891B2", "Wi-Fi cyan"), s("laptop", "#475569", "Laptop")] },
  { keywords: ["ott", "netflix", "prime video", "hotstar", "subscription", "streaming", "spotify"], styles: [s("tv", "#7C3AED", "TV purple"), s("clapperboard", "#DB2777", "Cinema pink"), s("music", "#059669", "Music"), s("repeat", "#2563EB", "Subscription")] },
  { keywords: ["movie", "cinema", "film", "theatre", "theater"], styles: [s("clapperboard", "#DB2777", "Cinema pink"), s("popcorn", "#EAB308", "Popcorn"), s("tv", "#7C3AED", "TV")] },
  { keywords: ["music", "concert", "guitar", "piano"], styles: [s("music", "#059669", "Music green"), s("headphones", "#7C3AED", "Headphones")] },
  { keywords: ["game", "gaming", "playstation", "xbox", "steam"], styles: [s("gamepad-2", "#7C3AED", "Gamepad purple"), s("trophy", "#EAB308", "Trophy")] },
  { keywords: ["gym", "fitness", "workout", "yoga", "exercise", "protein", "sport"], styles: [s("dumbbell", "#DC2626", "Gym red"), s("trophy", "#EAB308", "Trophy gold"), s("heart-pulse", "#E11D48", "Heart"), s("bike", "#059669", "Bike")] },
  { keywords: ["salon", "haircut", "spa", "beauty", "parlour", "parlor", "grooming", "makeup", "cosmetic"], styles: [s("scissors", "#DB2777", "Salon pink"), s("sparkles", "#A855F7", "Glow purple"), s("gem", "#0891B2", "Gem")] },
  { keywords: ["cloth", "clothing", "fashion", "shirt", "dress", "shoe", "shopping"], styles: [s("shirt", "#DB2777", "Shirt pink"), s("shopping-bag", "#7C3AED", "Shopping purple"), s("gem", "#0891B2", "Gem"), s("watch", "#475569", "Watch")] },
  { keywords: ["watch", "jewellery", "jewelry", "gold", "diamond", "accessories"], styles: [s("watch", "#B45309", "Watch gold"), s("gem", "#0891B2", "Gem cyan"), s("sparkles", "#EAB308", "Sparkles")] },
  { keywords: ["kid", "kids", "baby", "child", "children", "toy", "diaper"], styles: [s("baby", "#F472B6", "Baby pink"), s("backpack", "#F59E0B", "School bag"), s("candy", "#A855F7", "Candy")] },
  { keywords: ["school", "college", "education", "tuition", "course", "book", "study", "exam", "fees"], styles: [s("graduation-cap", "#2563EB", "Graduation blue"), s("book-open", "#B45309", "Book"), s("backpack", "#EA580C", "Backpack")] },
  { keywords: ["pet", "dog", "cat", "vet", "puppy"], styles: [s("paw-print", "#D97706", "Paw amber"), s("dog", "#92400E", "Dog"), s("cat", "#7C3AED", "Cat purple")] },
  { keywords: ["medicine", "medical", "pharmacy", "doctor", "hospital", "health", "clinic", "dental", "dentist"], styles: [s("pill", "#E11D48", "Pill pink"), s("heart-pulse", "#DC2626", "Heart red"), s("glasses", "#0891B2", "Glasses")] },
  { keywords: ["glasses", "spectacle", "eye", "optical"], styles: [s("glasses", "#0891B2", "Glasses cyan"), s("pill", "#E11D48", "Pill")] },
  { keywords: ["insurance", "premium", "policy"], styles: [s("shield", "#2563EB", "Shield blue"), s("heart-pulse", "#E11D48", "Heart"), s("car", "#475569", "Car")] },
  { keywords: ["emi", "loan", "mortgage", "credit card bill", "card bill"], styles: [s("wallet", "#B45309", "Wallet"), s("receipt", "#475569", "Receipt"), s("landmark", "#0F766E", "Bank")] },
  { keywords: ["sip", "mutual fund", "investment", "stock", "share", "ppf", "fd", "deposit", "saving"], styles: [s("trending-up", "#16A34A", "Growth green"), s("piggy-bank", "#DB2777", "Piggy pink"), s("coins", "#CA8A04", "Coins gold"), s("indian-rupee", "#0F766E", "Rupee teal")] },
  { keywords: ["salary", "income", "bonus", "freelance", "business income"], styles: [s("briefcase", "#0F766E", "Briefcase teal"), s("indian-rupee", "#16A34A", "Rupee green"), s("wallet", "#B45309", "Wallet"), s("coins", "#CA8A04", "Coins")] },
  { keywords: ["gift", "birthday", "wedding", "anniversary", "celebration"], styles: [s("gift", "#DB2777", "Gift pink"), s("cake-slice", "#A855F7", "Cake"), s("sparkles", "#EAB308", "Sparkles")] },
  { keywords: ["charity", "donation", "donate", "helping"], styles: [s("hand-heart", "#E11D48", "Hand heart"), s("users", "#7C3AED", "People")] },
  { keywords: ["family", "parents", "mom", "dad", "mother", "father", "relatives"], styles: [s("users", "#7C3AED", "Family purple"), s("home", "#0F766E", "Home"), s("hand-heart", "#E11D48", "Care")] },
  { keywords: ["laptop", "computer", "software", "gadget", "electronics", "headphone", "camera"], styles: [s("laptop", "#475569", "Laptop slate"), s("headphones", "#7C3AED", "Headphones"), s("camera", "#0891B2", "Camera"), s("smartphone", "#2563EB", "Phone")] },
  { keywords: ["tax", "gst", "income tax", "ca fees", "accountant"], styles: [s("receipt", "#475569", "Receipt"), s("landmark", "#B45309", "Landmark"), s("percent", "#DC2626", "Percent")] },
  { keywords: ["bill", "utility", "utilities", "charges"], styles: [s("receipt", "#2563EB", "Bill blue"), s("zap", "#EAB308", "Zap"), s("droplets", "#0284C7", "Water")] },
  { keywords: ["art", "hobby", "painting", "craft", "drawing"], styles: [s("palette", "#DB2777", "Palette pink"), s("camera", "#7C3AED", "Camera"), s("music", "#059669", "Music")] },
  { keywords: ["discount", "offer", "cashback", "coupon", "sale"], styles: [s("badge-percent", "#16A34A", "Offer green"), s("percent", "#E11D48", "Percent"), s("shopping-bag", "#7C3AED", "Bag")] },
  { keywords: ["office", "work", "business", "coworking"], styles: [s("briefcase", "#0F766E", "Briefcase"), s("laptop", "#475569", "Laptop"), s("coffee", "#92400E", "Coffee")] },
  { keywords: ["furniture", "appliance", "fridge", "washing machine", "ac", "home decor"], styles: [s("home", "#B45309", "Home amber"), s("bed-double", "#6366F1", "Bed"), s("lamp", "#EAB308", "Lamp")] },
  { keywords: ["vegan", "organic", "healthy food", "salad"], styles: [s("vegan", "#16A34A", "Vegan green"), s("salad", "#65A30D", "Salad"), s("sprout", "#059669", "Sprout")] },
];

const GENERIC: CategoryStyleSuggestion[] = [
  s("sparkles", "#A855F7", "Sparkles purple"),
  s("star", "#EAB308", "Star gold"),
  s("heart", "#E11D48", "Heart pink"),
  s("tag", "#0F766E", "Tag teal"),
];

function normalise(value: string): string {
  return ` ${value.toLowerCase().replace(/&/g, " and ").replace(/[^a-z0-9]+/g, " ").trim()} `;
}

function singular(word: string): string {
  if (word.endsWith("ies") && word.length > 3) return `${word.slice(0, -3)}y`;
  if (word.endsWith("es") && word.length > 3) return word.slice(0, -2);
  if (word.endsWith("s") && word.length > 2) return word.slice(0, -1);
  return word;
}

function tokens(value: string): string[] {
  return normalise(value).trim().split(/\s+/).filter(Boolean).map(singular);
}

/**
 * Ranked catchy styles for a category name. Always returns at least one
 * colourful option; unknown names get generic sparkles/star/heart/tag rather
 * than a lone grey tag.
 */
export function suggestCategoryStyles(name: string, limit = 4): CategoryStyleSuggestion[] {
  const words = tokens(name);
  if (words.length === 0) return GENERIC.slice(0, limit);
  const phrase = ` ${words.join(" ")} `;

  const scored = RULES.map((rule) => {
    let score = 0;
    for (const keyword of rule.keywords) {
      const kw = tokens(keyword).join(" ");
      if (phrase.includes(` ${kw} `)) {
        // Earlier words describe the category ("Maid salary" is about the maid,
        // "Pet care" about the pet), so they outrank later qualifiers.
        const atStart = phrase.startsWith(` ${kw} `) ? 8 : 0;
        score = Math.max(score, kw.length + (kw.includes(" ") ? 10 : 0) + atStart);
      } else if (kw.length >= 5 && words.some((w) => w.length >= 5 && (w.startsWith(kw) || kw.startsWith(w)))) {
        score = Math.max(score, kw.length - 2);
      }
    }
    return { rule, score };
  }).filter((x) => x.score > 0).sort((a, b) => b.score - a.score);

  const out: CategoryStyleSuggestion[] = [];
  const seen = new Set<string>();
  for (const { rule } of scored) {
    for (const style of rule.styles) {
      const key = `${style.icon}:${style.color}`;
      if (!seen.has(key)) { seen.add(key); out.push(style); }
      if (out.length >= limit) return out;
    }
  }
  for (const style of GENERIC) {
    if (out.length >= limit) break;
    if (!seen.has(`${style.icon}:${style.color}`)) out.push(style);
  }
  return out;
}

/**
 * Known everyday items -> the category they already belong to, mirroring the
 * backend keyword/note dictionaries. Typing "milk" should not mean creating a
 * Milk category or hunting through the picker: Arth knows it is Groceries.
 */
export interface KnownCategory {
  /** The word/phrase that matched, e.g. "milk". */
  item: string;
  /** Default category path, e.g. "Groceries" or "Groceries > Vegetables". */
  path: string;
}

const KNOWN_ITEMS: { keywords: string[]; path: string }[] = [
  { keywords: ["sabzi", "sabji", "vegetable", "vegetables", "veggies", "tomato", "onion", "potato", "aloo"], path: "Groceries > Vegetables" },
  { keywords: ["fruit", "fruits", "banana", "mango", "apple", "grapes", "papaya", "coconut"], path: "Groceries > Fruits" },
  { keywords: ["milk", "doodh", "curd", "paneer", "ghee", "dairy", "amul", "mother dairy", "country delight", "eggs", "egg", "atta", "rice", "dal", "kirana", "groceries", "grocery", "provisions", "ration", "chicken", "mutton", "fish", "meat", "licious", "blinkit", "zepto", "bigbasket", "dmart", "instamart"], path: "Groceries" },
  { keywords: ["petrol", "diesel", "fuel", "cng"], path: "Fuel" },
  { keywords: ["haircut", "salon", "spa", "parlour", "parlor", "grooming", "shampoo", "soap", "nykaa"], path: "Personal Care" },
  { keywords: ["gym", "yoga", "fitness", "cultfit", "cult fit"], path: "Hobbies" },
  { keywords: ["chai", "coffee", "cafe", "bakery", "cake"], path: "Food & Dining > Cafes" },
  { keywords: ["swiggy", "zomato", "food delivery"], path: "Food & Dining > Food Delivery" },
  { keywords: ["biryani", "lunch", "dinner", "breakfast", "restaurant", "mithai", "sweets", "haldiram"], path: "Food & Dining > Restaurants" },
  { keywords: ["medicine", "medicines", "dawai", "pharmacy", "chemist", "tablets"], path: "Medical > Pharmacy" },
  { keywords: ["doctor", "hospital", "clinic", "dentist", "lab test", "blood test", "thyrocare"], path: "Medical > Doctor & Hospital" },
  { keywords: ["recharge", "mobile bill", "phone bill", "dth", "jio", "airtel"], path: "Bills & Utilities > Mobile Recharge" },
  { keywords: ["electricity", "electric bill", "current bill", "bijli", "bescom"], path: "Bills & Utilities > Electricity" },
  { keywords: ["wifi", "wi fi", "broadband", "internet", "fiber", "fibre"], path: "Bills & Utilities > Internet" },
  { keywords: ["water bill", "water can", "bisleri"], path: "Bills & Utilities > Water" },
  { keywords: ["gas cylinder", "lpg", "cylinder", "indane"], path: "Bills & Utilities > Gas" },
  { keywords: ["rent", "house rent", "kiraya", "nobroker"], path: "Rent" },
  { keywords: ["maid", "cook", "house help", "driver salary", "bai"], path: "Household Help" },
  { keywords: ["movie", "movies", "cinema", "bookmyshow", "pvr", "inox"], path: "Entertainment > Movies & Events" },
  { keywords: ["flight", "flights", "indigo", "air india"], path: "Travel > Flights" },
  { keywords: ["hotel", "hotels", "oyo", "airbnb"], path: "Travel > Hotels" },
  { keywords: ["train ticket", "irctc"], path: "Travel > Trains" },
  { keywords: ["cab", "taxi", "uber", "ola", "rapido", "auto rickshaw"], path: "Transportation > Cab & Auto" },
  { keywords: ["metro", "bus", "bus pass"], path: "Transportation > Public Transport" },
  { keywords: ["parking", "toll", "fastag"], path: "Transportation > Parking & Tolls" },
  { keywords: ["clothes", "clothing", "shirt", "jeans", "shoes", "saree", "myntra", "ajio"], path: "Shopping > Clothing" },
  { keywords: ["laptop", "headphones", "electronics", "charger", "croma"], path: "Shopping > Electronics" },
  { keywords: ["amazon", "flipkart", "meesho", "online shopping"], path: "Shopping > Online Shopping" },
  { keywords: ["netflix", "spotify", "hotstar", "subscription", "chatgpt", "claude", "icloud", "google one", "github"], path: "Subscriptions" },
  { keywords: ["school", "college", "tuition", "course", "books", "fees", "udemy", "coursera"], path: "Education" },
  { keywords: ["insurance", "premium", "policy", "lic"], path: "Insurance" },
  { keywords: ["sip", "mutual fund", "groww"], path: "Investments > SIP & Mutual Funds" },
  { keywords: ["stocks", "shares", "zerodha", "demat"], path: "Investments > Stocks" },
  { keywords: ["emi", "loan", "home loan", "car loan"], path: "EMI & Loans" },
  { keywords: ["income tax", "advance tax", "property tax", "tax"], path: "Tax Payments" },
  { keywords: ["gift", "birthday", "shagun", "wedding gift"], path: "Gifts" },
  { keywords: ["pooja", "puja", "temple", "mandir", "prasadam", "hundi"], path: "Temple & Pooja" },
  { keywords: ["donation", "donate", "charity"], path: "Donations" },
  { keywords: ["salary", "payroll"], path: "Salary" },
];

/** Longest known phrase in the text wins ("mother dairy" beats "dairy"). Null when Arth doesn't know it. */
export function knownCategoryFor(text: string): KnownCategory | null {
  const words = tokens(text);
  if (words.length === 0) return null;
  const phrase = ` ${words.join(" ")} `;
  let best: KnownCategory | null = null;
  for (const rule of KNOWN_ITEMS) {
    for (const keyword of rule.keywords) {
      const kw = tokens(keyword).join(" ");
      if (phrase.includes(` ${kw} `) && (best === null || kw.length > best.item.length)) {
        best = { item: kw, path: rule.path };
      }
    }
  }
  return best;
}
