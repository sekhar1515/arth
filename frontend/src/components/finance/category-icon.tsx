import {
  Apple, Backpack, Baby, BadgePercent, Banana, BedDouble, Beer, Beef, Bike, BookOpen, Briefcase, Bus, CakeSlice, Camera, Candy,
  Carrot, Cat, Cherry, Citrus, Building, Car, CircleHelp, CirclePlus, Clapperboard, Coffee, Coins, Cookie, Croissant, Dog,
  Droplets, Drumstick, Dumbbell, Egg, FileText, Fish, Flame, Flower2, Fuel, Gamepad2, Gem, Gift, Glasses, GraduationCap, Grape,
  HandHeart, Headphones, Heart, HeartPulse, Home, IceCreamCone, IndianRupee, Lamp, Landmark, Laptop, Leaf, Milk, Music,
  Palette, PawPrint, Percent, PiggyBank, Pill, Pizza, Plane, Popcorn, Receipt, Repeat, Salad, Sandwich, Scissors, Shield,
  Shirt, ShoppingBag, ShoppingBasket, Smartphone, Soup, Sparkles, Sprout, Star, Store, Tag, TrainFront, TrendingUp, Trophy,
  Tv, Users, Utensils, Vegan, Wallet, Watch, Wheat, Wifi, Wine, Wrench, Zap, type LucideIcon,
} from "lucide-react";
import type * as React from "react";
import { cn } from "@/lib/utils";

/** Temple (mandir) with a shikhara tower and flag, drawn in the same style as the other icons. */
export function TempleIcon({ className, ...props }: React.SVGProps<SVGSVGElement>) {
  return (
    <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth={2} strokeLinecap="round" strokeLinejoin="round"
      className={cn("lucide", className)} width={24} height={24} aria-hidden {...props}>
      <path d="M12 4V1.5l3 1-3 1" />
      <path d="M8 13c0-3.5 1.6-6 4-9 2.4 3 4 5.5 4 9" />
      <path d="M9.2 9.5h5.6" />
      <path d="M6 21v-8h12v8" />
      <path d="M10 21v-3a2 2 0 0 1 4 0v3" />
      <path d="M3 21h18" />
    </svg>
  );
}

const ICONS: Record<string, LucideIcon | typeof TempleIcon> = {
  home: Home, "shopping-basket": ShoppingBasket, zap: Zap, car: Car, fuel: Fuel, "heart-pulse": HeartPulse, shield: Shield,
  "graduation-cap": GraduationCap, utensils: Utensils, "shopping-bag": ShoppingBag, clapperboard: Clapperboard, repeat: Repeat,
  plane: Plane, sparkles: Sparkles, palette: Palette, landmark: Landmark, "trending-up": TrendingUp, receipt: Receipt,
  "file-text": FileText, users: Users, gift: Gift, "hand-heart": HandHeart, "circle-help": CircleHelp, briefcase: Briefcase,
  laptop: Laptop, store: Store, building: Building, percent: Percent, coins: Coins, "badge-percent": BadgePercent,
  "circle-plus": CirclePlus, tag: Tag, temple: TempleIcon, carrot: Carrot, apple: Apple,
  banana: Banana, cherry: Cherry, citrus: Citrus, grape: Grape, milk: Milk, egg: Egg, fish: Fish, beef: Beef, pizza: Pizza,
  coffee: Coffee, beer: Beer, wine: Wine, "cake-slice": CakeSlice, "ice-cream-cone": IceCreamCone, sandwich: Sandwich,
  salad: Salad, soup: Soup, wheat: Wheat, croissant: Croissant, cookie: Cookie, candy: Candy, drumstick: Drumstick,
  popcorn: Popcorn, vegan: Vegan, sprout: Sprout, "paw-print": PawPrint, dog: Dog, cat: Cat, baby: Baby, shirt: Shirt,
  watch: Watch, gem: Gem, dumbbell: Dumbbell, bike: Bike, bus: Bus, "train-front": TrainFront, "bed-double": BedDouble,
  wifi: Wifi, smartphone: Smartphone, tv: Tv, music: Music, "book-open": BookOpen, scissors: Scissors, wrench: Wrench,
  leaf: Leaf, "flower-2": Flower2, droplets: Droplets, flame: Flame, camera: Camera, "gamepad-2": Gamepad2,
  headphones: Headphones, trophy: Trophy, pill: Pill, glasses: Glasses, backpack: Backpack, wallet: Wallet,
  "piggy-bank": PiggyBank, "indian-rupee": IndianRupee, lamp: Lamp, star: Star, heart: Heart,
};

export function CategoryIcon({ icon, color, className, size = "md" }: { icon?: string | null; color?: string | null; className?: string; size?: "sm" | "md" }) {
  const Icon = (icon && ICONS[icon]) || Tag;
  return (
    <span
      className={cn("inline-grid shrink-0 place-items-center rounded-xl", size === "sm" ? "size-7 [&_svg]:size-3.5" : "size-9 [&_svg]:size-4", className)}
      style={{ backgroundColor: (color ?? "#64748B") + "22", color: color ?? "#64748B" }}
      aria-hidden
    >
      <Icon />
    </span>
  );
}

export const CATEGORY_ICON_NAMES = Object.keys(ICONS);
