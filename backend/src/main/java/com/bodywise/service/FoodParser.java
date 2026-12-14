package com.bodywise.service;

import com.bodywise.domain.Food;
import com.bodywise.repo.FoodRepo;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Turns free text like "5 soaked almonds, 2 jowar roti, 100 g low fat curd" into foods and quantities.
 * Matching uses each food's name and aliases; unknown items come back unmatched so the user can define them.
 */
@Service
public class FoodParser {

    /** One parsed line. quantity is in the food's unit; food is null when not matched. */
    /** approximate = matched on some words only (e.g. "kuttu roti" → "Whole wheat roti"); worth a look. */
    public record Parsed(String raw, String query, Food food, double quantity, String note, boolean approximate) {
        public boolean matched() { return food != null; }
    }

    private static final Pattern SPLIT = Pattern.compile("\\s*(?:,|;|\\n|\\+|&|\\band\\b)\\s*", Pattern.CASE_INSENSITIVE);
    private static final String NUM = "(\\d+(?:\\.\\d+)?|\\d+/\\d+|½|¼|¾|(?:half|one|two|three|four|five|six|seven|eight|nine|ten)\\b)";
    private static final String UNIT = "(glass(?:es)?|cups?|bowls?|katori(?:s)?|plates?|pieces?|pcs?|nos?|tbsps?|tablespoons?|tsps?|teaspoons?|grams?|gms?|gm|g|ml|slices?|scoops?|servings?|handfuls?|packs?|packets?|pkts?)";
    private static final Pattern LEAD = Pattern.compile("^" + NUM + "\\s*(?:x\\s*)?(?:" + UNIT + "\\b\\.?)?\\s*(?:of\\s+)?(.*)$", Pattern.CASE_INSENSITIVE);
    private static final Pattern TRAIL = Pattern.compile("^(.*?)\\s*(?:x\\s*|\\(\\s*)" + NUM + "\\s*\\)?$", Pattern.CASE_INSENSITIVE);
    private static final Pattern JOINED = Pattern.compile("\\b(mac|macaroni|fish|hot|fruit|paul|cream|mason|hide)\\s+(?:and|&|n)\\s+(cheese|chips|crispy|nut|nuts|mike|onion|co|seek|sour)\\b", Pattern.CASE_INSENSITIVE);
    /** Names that the splitter, the quantity reader or the bracket removal would damage: digits, signs, "and", a leading "five" / "cup". */
    private static final Pattern FRAGILE = Pattern.compile("[^\\p{L}\\s]|\\band\\b|^" + NUM + "|^" + UNIT + "\\b", Pattern.CASE_INSENSITIVE);
    private static final Pattern M_AND_MS = Pattern.compile("\\bm\\s*(?:&|and|n)\\s*m['’]?s?\\b", Pattern.CASE_INSENSITIVE);
    private static final Pattern FOOTLONG = Pattern.compile("\\bfoot\\s?long\\b", Pattern.CASE_INSENSITIVE);
    /** Two-word dishes whose second word is otherwise dropped as a serving word ("burrito bowl" is not a burrito). */
    private static final Pattern KEEP_BOWL = Pattern.compile("\\b(burrito|mexican|poke)\\s+bowl\\b");
    private static final Pattern GRAMS_IN_UNIT = Pattern.compile("(\\d+(?:\\.\\d+)?)\\s*(?:g|ml)\\b", Pattern.CASE_INSENSITIVE);

    private static final Set<String> STOP = Set.of("of", "a", "an", "the", "ki", "ka", "ke", "some", "fresh", "homemade",
            "home", "made", "plain", "bowl", "glass", "cup", "piece", "katori", "serving", "small", "medium", "large");
    private static final Map<String, String> SPELLING = Map.ofEntries(
            Map.entry("sabji", "sabzi"), Map.entry("subzi", "sabzi"), Map.entry("subji", "sabzi"), Map.entry("sabzee", "sabzi"),
            Map.entry("chapatti", "chapati"), Map.entry("roties", "roti"), Map.entry("dhania", "dhaniya"),
            Map.entry("dahi", "curd"), Map.entry("yoghurt", "yogurt"), Map.entry("panner", "paneer"),
            Map.entry("lowfat", "low fat"), Map.entry("chai", "tea"), Map.entry("chaas", "buttermilk"),
            Map.entry("veg", "vegetable"), Map.entry("veggie", "vegetable"), Map.entry("veggies", "vegetable"),
            Map.entry("vegetables", "vegetable"), Map.entry("subzee", "sabzi"), Map.entry("aaloo", "aloo"),
            Map.entry("alu", "aloo"), Map.entry("panir", "paneer"), Map.entry("daal", "dal"), Map.entry("dhal", "dal"),
            Map.entry("chawal", "rice"), Map.entry("curd", "curd"), Map.entry("yogurt", "curd"), Map.entry("sprout", "sprouts"),
            Map.entry("parantha", "paratha"), Map.entry("paratha", "paratha"), Map.entry("idly", "idli"));

    private final FoodRepo foods;

    public FoodParser(FoodRepo foods) {
        this.foods = foods;
    }

    public List<Parsed> parse(Long userId, String text) {
        if (text == null || text.isBlank()) return List.of();
        List<Food> catalog = foods.visibleTo(userId);
        List<Parsed> out = new ArrayList<>();
        List<Known> known = new ArrayList<>();
        text = markKnownNames(text, catalog, userId, known);
        // dish names that contain "and" / "&" are one dish, not two
        text = JOINED.matcher(text).replaceAll("$1 n $2");
        text = M_AND_MS.matcher(text).replaceAll("mnms");
        for (String part : SPLIT.split(text)) {
            String raw = part.trim().replaceAll("^[-•*\\s]+", "");
            if (raw.isEmpty()) continue;
            out.add(parseOne(raw, catalog, userId, known));
        }
        return out;
    }

    /** A food name found word for word in the text, and how it was typed. */
    private record Known(String typed, Food food) {}

    private record Phrase(String text, Food food) {}

    private static String marker(int i) {
        return "\uE000" + i + "\uE001";
    }

    /**
     * Swaps fragile names typed in full ("Cadbury 5 Star", "Momos (veg, steamed)") for a marker, so the steps
     * below can't cut them at a comma or read their digits as a quantity. Autocomplete fills in names like these.
     */
    private static String markKnownNames(String text, List<Food> catalog, Long userId, List<Known> known) {
        List<Phrase> phrases = new ArrayList<>();
        for (Food f : catalog) {
            if (FRAGILE.matcher(f.name).find()) phrases.add(new Phrase(f.name.trim(), f));
            if (f.aliases == null) continue;
            for (String a : f.aliases.split(",")) {
                if (!a.isBlank() && FRAGILE.matcher(a.trim()).find()) phrases.add(new Phrase(a.trim(), f));
            }
        }
        // longest first; the user's own food wins when two have the same name
        phrases.sort(Comparator.comparingInt((Phrase p) -> -p.text().length())
                .thenComparing(p -> userId != null && userId.equals(p.food().userId) ? 0 : 1));

        StringBuilder out = new StringBuilder();
        int i = 0;
        while (i < text.length()) {
            Phrase hit = null;
            if (i == 0 || !Character.isLetterOrDigit(text.charAt(i - 1))) {
                for (Phrase p : phrases) {
                    int end = i + p.text().length();
                    if (text.regionMatches(true, i, p.text(), 0, p.text().length())
                            && (end == text.length() || !Character.isLetterOrDigit(text.charAt(end)))) {
                        hit = p;
                        break;
                    }
                }
            }
            if (hit == null) {
                out.append(text.charAt(i++));
            } else {
                int end = i + hit.text().length();
                out.append(marker(known.size()));
                known.add(new Known(text.substring(i, end), hit.food()));
                i = end;
            }
        }
        return out.toString();
    }

    private static String unmark(String s, List<Known> known) {
        for (int i = 0; i < known.size(); i++) s = s.replace(marker(i), known.get(i).typed());
        return s;
    }

    private Parsed parseOne(String marked, List<Food> catalog, Long userId, List<Known> known) {
        String raw = marked;
        double number = 1;
        String unitWord = null;
        String name = raw;

        Matcher lead = LEAD.matcher(raw);
        if (lead.matches() && !lead.group(3).isBlank()) {
            number = toNumber(lead.group(1));
            unitWord = lead.group(2);
            name = lead.group(3);
        } else {
            Matcher trail = TRAIL.matcher(raw);
            if (trail.matches() && !trail.group(1).isBlank()) {
                number = toNumber(trail.group(2));
                name = trail.group(1);
            }
        }
        raw = unmark(raw, known);
        Food exact = null;
        for (int i = 0; i < known.size(); i++) if (name.trim().equals(marker(i))) exact = known.get(i).food();
        name = unmark(name, known);
        if (exact == null) name = name.replaceAll("\\(.*?\\)", " ").trim();
        // Subway: a footlong is two 6 inch subs
        Matcher foot = FOOTLONG.matcher(name);
        if (foot.find()) {
            number *= 2;
            name = foot.replaceAll(" ").trim();
        }

        Food best = exact;
        double bestScore = exact != null ? 1 : 0;
        String q = normalize(name);
        if (exact == null) for (Food f : catalog) {
            double s = score(q, f);
            // Prefer the user's own food when scores tie.
            if (s > bestScore || (s == bestScore && s > 0 && f.userId != null && userId.equals(f.userId))) {
                bestScore = s;
                best = f;
            }
        }
        if (best == null || bestScore < 0.5) {
            // Half-typed words: "cori" → Coriander seed water. Shown as a closest match (≈), not exact.
            Food partial = prefixMatch(q, catalog);
            if (partial != null) {
                best = partial;
                bestScore = 0.6;
            }
        }
        if (best == null || bestScore < 0.5) return new Parsed(raw, cleanName(name), null, number, null, false);

        double qty = number;
        String note = null;
        if (unitWord != null && isWeight(unitWord)) {
            Matcher g = GRAMS_IN_UNIT.matcher(best.unit);
            if (g.find()) {
                qty = number / Double.parseDouble(g.group(1));
            } else {
                qty = 1;
                note = "Couldn't convert " + fmt(number) + " " + unitWord + " to " + best.unit + "; used 1";
            }
        }
        qty = Math.round(qty * 100) / 100.0;
        if (qty <= 0) qty = 1;
        return new Parsed(raw, cleanName(name), best, qty, note, bestScore < 0.95);
    }

    /**
     * Every typed word (3+ letters for a single word) is the start of a word in the food's name or
     * aliases. Picks the shortest such name, so "cori" prefers "Coriander seed water" over longer ones.
     */
    private static Food prefixMatch(String q, List<Food> catalog) {
        String[] qt = q.split(" ");
        if (q.isBlank() || (qt.length == 1 && qt[0].length() < 3)) return null;
        Food best = null;
        int bestLen = Integer.MAX_VALUE;
        for (Food f : catalog) {
            List<String> names = new ArrayList<>();
            names.add(normalize(f.name));
            if (f.aliases != null) for (String a : f.aliases.split(",")) if (!a.isBlank()) names.add(normalize(a));
            for (String n : names) {
                String[] nt = n.split(" ");
                boolean all = true;
                for (String w : qt) {
                    boolean hit = false;
                    for (String t : nt) if (t.startsWith(w)) { hit = true; break; }
                    if (!hit) { all = false; break; }
                }
                if (all && n.length() < bestLen) {
                    bestLen = n.length();
                    best = f;
                }
            }
        }
        return best;
    }

    private static double score(String q, Food f) {
        double best = nameScore(q, normalize(f.name));
        if (f.aliases != null) {
            for (String a : f.aliases.split(",")) {
                if (!a.isBlank()) best = Math.max(best, nameScore(q, normalize(a)));
            }
        }
        return best;
    }

    /**
     * Words that describe how food is cooked or served rather than what it is. Sharing only these
     * is not a match ("roasted vegetables" must not become "vegetable upma").
     */
    private static final Set<String> GENERIC = Set.of("vegetable", "mixed", "mix", "roasted", "steamed", "boiled",
            "fried", "grilled", "sauteed", "baked", "masala", "curry", "sabzi", "fry", "dry", "gravy", "spicy", "sweet",
            "salted", "light", "low", "fat", "soaked", "cooked", "raw", "hot", "cold", "warm", "water", "green", "red",
            "white", "brown", "whole", "tadka", "stuffed", "chaat", "salad", "bowl");

    /** 1.0 exact; otherwise token overlap, rewarding when all of the food's words appear in the text. */
    private static double nameScore(String q, String n) {
        if (q.isEmpty() || n.isEmpty()) return 0;
        if (q.equals(n)) return 1.0;
        Set<String> qt = new LinkedHashSet<>(List.of(q.split(" ")));
        Set<String> nt = new LinkedHashSet<>(List.of(n.split(" ")));
        Set<String> common = new HashSet<>(qt);
        common.retainAll(nt);
        if (common.isEmpty()) return 0;
        if (common.stream().allMatch(GENERIC::contains)) return 0;
        double coverFood = (double) common.size() / nt.size();
        double coverQuery = (double) common.size() / qt.size();
        double s = 0.55 * coverFood + 0.45 * coverQuery;
        if (coverFood == 1.0 && coverQuery == 1.0) s = 0.98; // same words, different order
        return s;
    }

    static String normalize(String s) {
        // apostrophes join the word: "lay's" = "lays", "haldiram's" = "haldirams"
        String x = s.toLowerCase(Locale.ROOT).replaceAll("['’]", "")
                // numbers that are part of a name, not a quantity
                .replaceAll("\\b65\\b", " sixtyfive ").replaceAll("\\b90\\b", " ninety ")
                .replaceAll("[^a-z\\s]", " ").replaceAll("\\s+", " ").trim();
        x = KEEP_BOWL.matcher(x).replaceAll("$1bowl");
        StringBuilder sb = new StringBuilder();
        for (String t : x.split(" ")) {
            if (t.isEmpty()) continue;
            t = SPELLING.getOrDefault(t, t);
            for (String part : t.split(" ")) {
                if (STOP.contains(part)) continue;
                sb.append(singular(part)).append(' ');
            }
        }
        return sb.toString().trim();
    }

    private static String singular(String t) {
        if (t.length() > 4 && t.endsWith("ies")) return t.substring(0, t.length() - 3) + "y";
        if (t.length() > 4 && t.endsWith("oes")) return t.substring(0, t.length() - 2);
        if (t.length() > 3 && t.endsWith("s") && !t.endsWith("ss")) return t.substring(0, t.length() - 1);
        return t;
    }

    private static boolean isWeight(String unit) {
        String u = unit.toLowerCase(Locale.ROOT);
        return u.equals("g") || u.startsWith("gm") || u.startsWith("gram") || u.equals("ml");
    }

    private static double toNumber(String s) {
        return switch (s.toLowerCase(Locale.ROOT)) {
            case "½", "half" -> 0.5;
            case "¼" -> 0.25;
            case "¾" -> 0.75;
            case "one" -> 1; case "two" -> 2; case "three" -> 3; case "four" -> 4; case "five" -> 5;
            case "six" -> 6; case "seven" -> 7; case "eight" -> 8; case "nine" -> 9; case "ten" -> 10;
            default -> {
                if (s.contains("/")) {
                    String[] p = s.split("/");
                    double d = Double.parseDouble(p[1]);
                    yield d == 0 ? 1 : Double.parseDouble(p[0]) / d;
                }
                yield Double.parseDouble(s);
            }
        };
    }

    private static String cleanName(String name) {
        String n = name.replaceAll("\\s+", " ").trim();
        return n.isEmpty() ? n : Character.toUpperCase(n.charAt(0)) + n.substring(1);
    }

    private static String fmt(double d) {
        return d == Math.rint(d) ? String.valueOf((long) d) : String.valueOf(d);
    }
}
