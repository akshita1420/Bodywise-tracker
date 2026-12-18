package com.bodywise.service;

import com.bodywise.domain.FlashCard;
import com.bodywise.domain.Food;
import com.bodywise.domain.MealType;
import com.bodywise.repo.FlashCardRepo;
import com.bodywise.repo.FoodRepo;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import static com.bodywise.domain.MealType.*;

/**
 * Built-in Indian food catalog: approximate values for ONE unit, with alternate names used when
 * parsing typed meals. Built-in rows are refreshed from this list on every start.
 * Anything missing can be added as "my food" from the app.
 */
@Component
public class SeedData implements ApplicationRunner {

    private final FoodRepo foods;
    private final FlashCardRepo cards;
    private final CardService cardService;
    private final com.bodywise.repo.UserRepo users;
    private final com.bodywise.repo.DailyLogRepo logs;
    private final java.time.Clock clock;
    private final org.springframework.jdbc.core.JdbcTemplate jdbc;

    public SeedData(FoodRepo foods, FlashCardRepo cards, CardService cardService,
                    com.bodywise.repo.UserRepo users, com.bodywise.repo.DailyLogRepo logs, java.time.Clock clock,
                    org.springframework.jdbc.core.JdbcTemplate jdbc) {
        this.foods = foods;
        this.cards = cards;
        this.cardService = cardService;
        this.users = users;
        this.logs = logs;
        this.clock = clock;
        this.jdbc = jdbc;
    }

    record F(String name, String unit, double kcal, double protein, double carbs, double fat, double fiber, String aliases) {}

    private static F f(String name, String unit, double kcal, double p, double c, double fat, double fi, String aliases) {
        return new F(name, unit, kcal, p, c, fat, fi, aliases);
    }

    static final List<F> CATALOG = List.of(
        //  name                          unit                     kcal   prot  carb   fat  fiber  aliases
        // --- morning drinks, seeds & nuts
        f("Coriander seed water",       "glass",                   1.4,  0.1,  0.2,  0.0,  0.1, "dhaniya water, dhania water, coriander water, dhaniya seed water"),
        f("Jeera water",                "glass",                   5,    0.1,  1.0,  0.1,  0.1, "cumin water, jeera pani"),
        f("Methi water",                "glass",                   4,    0.3,  0.6,  0.1,  0.3, "fenugreek water, methi seed water"),
        f("Ajwain water",               "glass",                   3,    0.1,  0.5,  0.1,  0.2, "carom water"),
        f("Saunf water",                "glass",                   4,    0.1,  0.8,  0.1,  0.4, "fennel water, fennel tea, saunf tea"),
        f("Warm lemon water",           "glass",                  10,    0.1,  3.0,  0.0,  0.1, "lemon water, nimbu pani, nimbu water"),
        f("Warm water",                 "glass",                   0,    0,    0,    0,    0,   "water, hot water"),
        f("Chia seed water",            "glass (1 tbsp seeds)",   58,    2.0,  5.0,  3.7,  4.1, "chia water, chia seeds water"),
        f("Sabja water",                "glass (1 tsp seeds)",    20,    0.8,  1.5,  1.2,  1.5, "basil seed water, sabja seeds water, tukmaria water"),
        f("Soaked almonds",             "piece",                   8,    0.3,  0.3,  0.6,  0.15,"almond, almonds, badam, soaked badam"),
        f("Soaked walnuts",             "piece",                  28,    0.6,  0.6,  2.6,  0.3, "walnut, walnuts, akhrot, soaked walnut"),
        f("Soaked raisins",             "10 pieces",              30,    0.3,  8.0,  0.0,  0.4, "raisins, kishmish, munakka"),
        f("Cashews",                    "piece",                   9,    0.3,  0.5,  0.7,  0.05,"cashew, kaju"),
        f("Pistachios",                 "10 pieces",              40,    1.5,  2.0,  3.2,  0.8, "pista"),
        f("Pumpkin seeds",              "tbsp (9 g)",             50,    2.7,  1.0,  4.3,  0.5, "pumpkin seed"),
        f("Sunflower seeds",            "tbsp (9 g)",             52,    1.9,  1.8,  4.6,  0.8, "sunflower seed"),
        f("Chia seeds",                 "tbsp (12 g)",            58,    2.0,  5.0,  3.7,  4.1, "chia"),
        f("Flaxseeds",                  "tbsp (10 g)",            53,    1.8,  2.9,  4.2,  2.7, "alsi, flax seeds, flaxseed"),
        // --- tea, coffee, milk
        f("Green tea",                  "cup",                     2,    0,    0,    0,    0,   ""),
        f("Spearmint tea",              "cup",                     2,    0,    0.4,  0,    0,   "mint tea, pudina tea, spearmint"),
        f("Chamomile tea",              "cup",                     2,    0,    0.4,  0,    0,   "chamomile"),
        f("Herbal tea",                 "cup",                     2,    0,    0.4,  0,    0,   "lemongrass tea, ginger tea, kadha"),
        f("Black tea",                  "cup",                     2,    0,    0.5,  0,    0,   "black chai"),
        f("Black coffee",               "cup",                     5,    0.3,  0,    0,    0,   "americano"),
        f("Tea with milk",              "cup",                    70,    2.0,  9.0,  2.5,  0,   "tea, milk tea, masala tea, adrak tea"),
        f("Coffee with milk",           "cup",                    80,    3.0,  9.0,  3.0,  0,   "coffee, filter coffee"),
        f("Toned milk",                 "glass (200 ml)",        120,    6.4,  9.4,  6.0,  0,   "milk"),
        f("Skimmed milk",               "glass (200 ml)",         70,    7.0, 10.0,  0.2,  0,   "skim milk, double toned milk"),
        f("Full cream milk",            "glass (200 ml)",        150,    6.4,  9.6,  9.6,  0,   "whole milk"),
        f("Haldi milk",                 "cup (200 ml)",          125,    6.4, 10.0,  6.0,  0.3, "turmeric milk, haldi doodh, golden milk"),
        f("Buttermilk",                 "glass",                  40,    2.5,  3.5,  1.5,  0,   "chaas, chhach, masala chaas"),
        f("Sweet lassi",                "glass",                 160,    5.0, 25.0,  4.5,  0,   "lassi"),
        f("Coconut water",              "glass",                  45,    1.7,  9.0,  0.5,  2.6, "nariyal pani, tender coconut"),
        f("Whey protein",               "scoop (30 g)",          120,   24.0,  3.0,  1.5,  0,   "whey, protein shake, protein powder"),
        // --- breakfast
        f("Paneer masala oats",         "bowl (200 g)",          280,   15.0, 30.0, 10.0,  4.5, "paneer oats, masala oats with paneer"),
        f("Masala oats",                "bowl (200 g)",          200,    6.0, 32.0,  5.0,  4.5, "vegetable oats, savoury oats"),
        f("Oats porridge",              "bowl (250 g)",          250,   11.0, 38.0,  6.0,  4.0, "oats with milk, oatmeal, porridge"),
        f("Oats (dry)",                 "40 g",                  150,    5.3, 27.0,  2.6,  4.0, "rolled oats, oats"),
        f("Overnight oats",             "jar (250 g)",           290,   12.0, 42.0,  8.0,  6.0, ""),
        f("Muesli",                     "40 g",                  150,    4.0, 27.0,  3.0,  4.0, "granola"),
        f("Daliya",                     "bowl (200 g)",          180,    6.0, 33.0,  2.5,  5.0, "dalia, broken wheat, lapsi"),
        f("Mixed sprouts",              "bowl (100 g)",          110,    8.0, 18.0,  1.0,  5.0, "sprouts, mix sprouts, sprout salad, sprouts chaat, mixed sprout"),
        f("Moong sprouts",              "100 g",                  30,    3.0,  6.0,  0.2,  1.8, "green moong sprouts"),
        f("Moong dal chilla",           "piece",                 120,    7.0, 15.0,  3.5,  3.0, "moong chilla, moong cheela, chilla"),
        f("Besan chilla",               "piece",                 130,    6.0, 15.0,  5.0,  3.0, "besan cheela, gram flour chilla"),
        f("Oats chilla",                "piece",                 110,    5.0, 14.0,  4.0,  2.5, "oats cheela"),
        f("Poha",                       "bowl (150 g)",          250,    5.0, 45.0,  6.0,  2.0, "kanda poha, aval, avalakki, avalakki upkari"),
        f("Upma",                       "bowl (150 g)",          220,    5.0, 32.0,  8.0,  3.0, "rava upma, suji upma, vegetable upma, uppittu"),
        f("Idli",                       "piece",                  58,    2.0, 12.0,  0.2,  0.6, "idly"),
        f("Plain dosa",                 "piece",                 133,    3.0, 22.0,  3.7,  1.0, "dosa, sada dosa"),
        f("Masala dosa",                "piece",                 300,    6.0, 40.0, 12.0,  3.0, ""),
        f("Ragi dosa",                  "piece",                 120,    3.0, 22.0,  2.5,  3.0, "nachni dosa"),
        f("Ragi masala dosa",           "piece",                 250,    5.0, 38.0,  9.0,  5.0, "ragi masal dosa, ragi masale dose, ragi masala dose, nachni masala dosa, ragi masale dosa"),
        f("Uttapam",                    "piece",                 180,    5.0, 30.0,  4.0,  2.5, "uthappam"),
        f("Sambar",                     "bowl (150 g)",          130,    6.0, 18.0,  4.0,  5.0, "sambhar, huli, udupi sambar"),
        f("Coconut chutney",            "tbsp (15 g)",            35,    0.4,  1.5,  3.0,  0.8, "nariyal chutney"),
        f("Dhokla",                     "piece (30 g)",           50,    2.0,  8.0,  1.2,  0.6, "khaman, khaman dhokla"),
        f("Methi thepla",               "piece",                 120,    3.0, 16.0,  5.0,  2.0, "thepla"),
        f("Aloo paratha",               "piece",                 250,    5.0, 35.0, 10.0,  3.5, "potato paratha"),
        f("Paneer paratha",             "piece",                 280,   11.0, 32.0, 12.0,  3.5, ""),
        f("Plain paratha",              "piece",                 180,    4.0, 25.0,  7.0,  3.0, "paratha, lachha paratha"),
        f("Veg sandwich",               "piece",                 180,    7.0, 28.0,  4.0,  4.0, "vegetable sandwich, sandwich"),
        f("Paneer sandwich",            "piece",                 260,   13.0, 28.0, 10.0,  4.0, ""),
        f("Multigrain bread",           "slice",                  70,    3.5, 12.0,  1.0,  2.0, "bread, brown bread, whole wheat bread"),
        f("Peanut butter",              "tbsp (16 g)",            95,    4.0,  3.0,  8.0,  1.0, ""),
        f("Boiled egg",                 "piece",                  78,    6.3,  0.6,  5.3,  0,   "egg, eggs, anda"),
        f("Egg white",                  "piece",                  17,    3.6,  0.2,  0.1,  0,   "egg whites"),
        f("Omelette",                   "2 eggs",                190,   13.0,  1.5, 15.0,  0.3, "omelet, masala omelette"),
        f("Egg bhurji",                 "2 eggs",                210,   13.0,  4.0, 16.0,  0.8, "anda bhurji, scrambled eggs"),
        // --- curd & dairy
        f("Low fat curd",               "100 g",                  60,    3.5,  4.7,  3.0,  0,   "curd, low fat dahi, yogurt, plain curd"),
        f("Greek yogurt",               "100 g",                  60,   10.0,  3.6,  0.4,  0,   "hung curd"),
        f("Raita",                      "bowl (100 g)",           70,    3.5,  6.0,  3.5,  0.6, "cucumber raita, boondi raita, lauki raita"),
        f("Paneer",                     "100 g",                 265,   18.0,  1.2, 20.8,  0,   "cottage cheese"),
        f("Low fat paneer",             "100 g",                 160,   20.0,  3.0,  8.0,  0,   "low fat cottage cheese"),
        f("Tofu",                       "100 g",                  76,    8.0,  1.9,  4.8,  0.3, "soya paneer"),
        // --- fruit
        f("Seasonal fruit",             "serving (150 g)",        75,    1.0, 18.0,  0.3,  3.0, "any seasonal fruit, fruit, fruits, fruit bowl, mixed fruit"),
        f("Apple",                      "medium",                 95,    0.5, 25.0,  0.3,  4.4, "seb"),
        f("Banana",                     "medium",                105,    1.3, 27.0,  0.4,  3.1, "kela"),
        f("Orange",                     "medium",                 62,    1.2, 15.4,  0.2,  3.1, "santra, kinnow"),
        f("Guava",                      "medium",                 37,    1.4,  8.0,  0.5,  3.0, "amrood"),
        f("Papaya",                     "cup (150 g)",            65,    0.7, 16.0,  0.4,  2.5, "papita"),
        f("Pomegranate",                "cup (90 g)",             75,    1.5, 17.0,  1.0,  3.6, "anar"),
        f("Watermelon",                 "cup (150 g)",            45,    0.9, 11.0,  0.2,  0.6, "tarbooz"),
        f("Muskmelon",                  "cup (150 g)",            55,    1.3, 13.0,  0.3,  1.4, "kharbooja, cantaloupe"),
        f("Pear",                       "medium",                100,    0.6, 27.0,  0.2,  5.5, "nashpati"),
        f("Mango",                      "cup (150 g)",           100,    1.4, 25.0,  0.6,  2.6, "aam"),
        f("Grapes",                     "cup (150 g)",           104,    1.0, 27.0,  0.2,  1.4, "angoor"),
        f("Kiwi",                       "piece",                  42,    0.8, 10.0,  0.4,  2.1, ""),
        // --- rotis & rice
        f("Whole wheat roti",           "piece",                 100,    3.0, 18.0,  2.0,  2.5, "roti, chapati, phulka, wheat roti, atta roti"),
        f("Jowar roti",                 "piece",                 110,    3.5, 22.0,  1.0,  3.0, "jowar bhakri, jowar rotla, sorghum roti"),
        f("Bajra roti",                 "piece",                 120,    3.5, 22.0,  2.0,  3.0, "bajra bhakri, bajra rotla, millet roti"),
        f("Ragi roti",                  "piece",                 100,    2.5, 20.0,  1.0,  3.0, "nachni roti, ragi bhakri, ragi rotti"),
        f("Multigrain roti",            "piece",                 105,    3.5, 19.0,  2.0,  3.5, "multigrain chapati"),
        f("Missi roti",                 "piece",                 130,    5.0, 20.0,  3.5,  3.5, "besan roti"),
        f("White rice",                 "cup (150 g)",           195,    4.0, 42.0,  0.4,  0.6, "rice, steamed rice, chawal"),
        f("Brown rice",                 "cup (150 g)",           165,    3.8, 34.0,  1.3,  2.7, ""),
        f("Jeera rice",                 "cup (150 g)",           220,    4.0, 40.0,  5.0,  1.0, ""),
        f("Veg pulao",                  "cup (150 g)",           230,    5.0, 38.0,  6.0,  2.5, "pulao, vegetable pulao"),
        f("Curd rice",                  "cup (150 g)",           220,    6.0, 32.0,  7.0,  1.0, "dahi chawal"),
        f("Veg biryani",                "cup (150 g)",           290,    6.0, 42.0, 10.0,  3.0, "biryani"),
        f("Khichdi",                    "bowl (200 g)",          240,    9.0, 40.0,  5.0,  4.0, "moong dal khichdi"),
        f("Quinoa",                     "cup (150 g)",           180,    6.6, 32.0,  2.9,  4.2, "cooked quinoa"),
        // --- dals & curries
        f("Dal",                        "bowl (150 g)",          150,    9.0, 22.0,  3.0,  4.0, "dal tadka, yellow dal, toor dal, arhar dal"),
        f("Dal makhani",                "bowl (150 g)",          280,   10.0, 25.0, 15.0,  6.0, ""),
        f("Rajma",                      "bowl (150 g)",          200,   12.0, 30.0,  4.0,  9.0, "rajma curry, kidney beans"),
        f("Chole",                      "bowl (150 g)",          220,   11.0, 30.0,  6.0,  9.0, "chana masala, chickpea curry, chhole"),
        f("Kadhi",                      "bowl (150 g)",          150,    6.0, 12.0,  8.0,  1.0, "kadhi pakora"),
        f("Rasam",                      "bowl (150 g)",           60,    2.0, 10.0,  1.5,  1.5, "saaru, tili saaru, tomato saaru"),
        f("Soya chunk curry",           "bowl (150 g)",          180,   16.0, 12.0,  7.0,  5.0, "soya curry, soyabean curry, nutrela curry"),
        f("Soya chunks (dry)",          "30 g",                  104,   15.6,  9.9,  0.2,  3.9, "soya chunks, nutrela"),
        // --- sabzi
        f("Lauki sabzi",                "bowl (150 g)",           90,    2.0,  9.0,  5.0,  3.0, "lauki, bottle gourd sabzi, ghiya sabzi, doodhi sabzi"),
        f("Tori sabzi",                 "bowl (150 g)",           85,    2.0,  8.0,  5.0,  3.0, "turai sabzi, ridge gourd sabzi"),
        f("Bhindi sabzi",               "bowl (150 g)",          130,    3.0, 12.0,  8.0,  4.5, "bhindi, okra, bhindi masala"),
        f("Cabbage sabzi",              "bowl (150 g)",           90,    2.0, 10.0,  5.0,  3.0, "patta gobi sabzi"),
        f("Aloo gobi",                  "bowl (150 g)",          150,    3.5, 16.0,  8.0,  4.0, "gobi aloo"),
        f("Gobi sabzi",                 "bowl (150 g)",          110,    3.0, 10.0,  6.5,  3.5, "cauliflower sabzi"),
        f("Baingan bharta",             "bowl (150 g)",          120,    3.0, 12.0,  7.0,  5.0, "baingan, brinjal sabzi"),
        f("Palak sabzi",                "bowl (150 g)",           90,    4.0,  7.0,  5.0,  3.5, "palak, spinach sabzi"),
        f("Mixed veg sabzi",            "bowl (150 g)",          120,    3.0, 12.0,  7.0,  4.0, "mix veg, mixed vegetables, sabzi"),
        f("Palak paneer",               "bowl (150 g)",          250,   12.0,  8.0, 19.0,  3.0, ""),
        f("Matar paneer",               "bowl (150 g)",          260,   12.0, 15.0, 17.0,  4.0, "mutter paneer"),
        f("Paneer bhurji",              "100 g",                 220,   15.0,  6.0, 15.0,  1.0, ""),
        f("Paneer tikka",               "100 g",                 230,   18.0,  6.0, 15.0,  1.0, ""),
        f("Low fat paneer wrap",        "piece",                 300,   20.0, 32.0,  9.0,  5.0, "paneer wrap, paneer roll, paneer kathi roll"),
        f("Veg wrap",                   "piece",                 250,    7.0, 38.0,  7.0,  5.0, "wrap, veg roll"),
        // --- salads & sides
        f("Salad",                      "bowl (150 g)",           35,    1.5,  7.0,  0.3,  2.5, "green salad, kachumber, kachumber salad, veg salad"),
        f("Cucumber",                   "bowl (150 g)",           25,    1.0,  5.0,  0.2,  1.0, "kheera, cucumber salad"),
        f("Dhaniya chutney",            "tbsp (15 g)",             8,    0.4,  1.0,  0.3,  0.6, "coriander chutney, green chutney, hari chutney, pudina chutney, mint chutney"),
        f("Roasted papad",              "piece",                  35,    2.5,  6.0,  0.2,  1.4, "papad"),
        // --- non-veg
        f("Chicken breast",             "100 g",                 165,   31.0,  0,    3.6,  0,   "grilled chicken, boiled chicken, chicken"),
        f("Chicken curry",              "bowl (150 g)",          250,   25.0,  6.0, 14.0,  1.0, ""),
        f("Fish curry",                 "bowl (150 g)",          220,   22.0,  6.0, 12.0,  1.0, ""),
        f("Grilled fish",               "100 g",                 140,   24.0,  0,    4.5,  0,   "fish, fish tikka"),
        f("Egg curry",                  "2 eggs",                260,   14.0,  8.0, 19.0,  1.5, "anda curry"),
        // --- snacks
        f("Roasted chana",              "30 g",                  110,    6.5, 17.0,  1.8,  5.0, "bhuna chana, roasted gram, chana"),
        f("Roasted makhana",            "25 g",                   90,    2.4, 19.0,  0.3,  3.6, "makhana, fox nuts, phool makhana"),
        f("Puffed rice",                "20 g",                   80,    1.4, 18.0,  0.2,  0.4, "murmura, kurmura, bhel"),
        f("Roasted peanuts",            "30 g",                  170,    7.5,  5.0, 14.0,  2.5, "peanuts, moongphali"),
        f("Khakhra",                    "piece",                  60,    1.8,  9.0,  2.0,  1.5, ""),
        f("Boiled corn",                "cup",                   130,    4.5, 27.0,  1.8,  3.5, "corn, sweet corn, bhutta"),
        f("Digestive biscuit",          "piece",                  70,    1.0, 10.0,  3.0,  0.6, "biscuit, marie biscuit"),
        f("Dark chocolate",             "10 g",                   55,    0.8,  4.6,  4.0,  1.0, "chocolate"),
        // --- eating out
        f("Samosa",                     "piece",                 260,    4.0, 30.0, 14.0,  2.5, ""),
        f("Pakora",                     "100 g",                 300,    7.0, 25.0, 19.0,  3.0, "pakoda, bhajiya, bhaji"),
        f("Pav bhaji",                  "plate",                 400,   10.0, 55.0, 16.0,  6.0, ""),
        f("Chole bhature",              "plate",                 550,   14.0, 65.0, 26.0,  8.0, ""),
        f("Pizza slice",                "slice",                 285,   12.0, 36.0, 10.0,  2.5, "pizza"),
        f("Burger",                     "piece",                 350,   12.0, 40.0, 15.0,  3.0, "veg burger"),
        f("Gulab jamun",                "piece",                 150,    2.0, 22.0,  6.0,  0.3, ""),
        // --- fats
        f("Ghee",                       "tsp (5 g)",              45,    0,    0,    5.0,  0,   "desi ghee"),
        f("Oil",                        "tsp (5 ml)",             40,    0,    0,    4.5,  0,   "olive oil, cooking oil, mustard oil"),
        f("Butter",                     "tsp (5 g)",              36,    0,    0,    4.1,  0,   "makhan"),

        // --- vegetables, soups & salads
        f("Roasted vegetables",         "bowl (150 g)",           95,    3.0, 13.0,  4.0,  4.5, "roast vegetables, oven roasted vegetables, roasted veggies"),
        f("Steamed vegetables",         "bowl (150 g)",           55,    3.0, 10.0,  0.4,  4.5, "steam vegetables, steamed veggies"),
        f("Boiled vegetables",          "bowl (150 g)",           55,    3.0, 10.0,  0.4,  4.5, "boiled veggies"),
        f("Grilled vegetables",         "bowl (150 g)",           90,    3.0, 12.0,  4.0,  4.5, "grilled veggies, bbq vegetables"),
        f("Stir fried vegetables",      "bowl (150 g)",          110,    3.5, 12.0,  6.0,  4.0, "stir fry vegetables, stir fry, sauteed vegetables"),
        f("Steamed broccoli",           "cup (90 g)",             31,    2.5,  6.0,  0.3,  2.4, ""),
        f("Sauteed mushrooms",          "bowl (100 g)",           70,    3.5,  4.0,  4.5,  1.5, "mushroom sabzi"),
        f("Sauteed spinach",            "bowl (100 g)",           60,    3.0,  4.0,  3.5,  2.5, "palak stir fry"),
        f("Carrot sticks",              "cup (100 g)",            41,    0.9, 10.0,  0.2,  2.8, "carrot stick"),
        f("Beetroot salad",             "bowl (100 g)",           50,    1.6, 10.0,  0.3,  2.8, "beet salad"),
        f("Corn salad",                 "bowl (150 g)",          150,    5.0, 28.0,  3.0,  4.0, "sweet corn salad, corn chaat"),
        f("Chickpea salad",             "bowl (150 g)",          200,   10.0, 28.0,  5.0,  8.0, "chana salad, kabuli chana salad"),
        f("Paneer salad",               "bowl (150 g)",          220,   15.0,  8.0, 14.0,  2.5, "paneer tikka salad"),
        f("Fruit chaat",                "bowl (150 g)",           90,    1.2, 22.0,  0.4,  3.2, "fruit salad"),
        f("Vegetable soup",             "bowl (250 ml)",          80,    3.0, 12.0,  2.0,  3.0, "veg soup, mixed vegetable soup, clear soup"),
        f("Tomato soup",                "bowl (250 ml)",          90,    2.0, 15.0,  2.5,  2.0, "tamatar soup"),
        f("Sweet corn soup",            "bowl (250 ml)",         130,    3.5, 22.0,  3.0,  2.0, "corn soup"),
        f("Moong dal soup",             "bowl (250 ml)",         110,    7.0, 16.0,  1.5,  3.0, "dal soup, lentil soup"),
        f("Chicken soup",               "bowl (250 ml)",         110,   12.0,  6.0,  4.0,  1.0, "chicken clear soup"),
        f("Hummus",                     "tbsp (15 g)",            25,    1.2,  2.1,  1.4,  0.9, ""),
        // --- more sabzi & curries
        f("Aloo sabzi",                 "bowl (150 g)",          180,    3.0, 25.0,  8.0,  3.0, "aloo, potato sabzi, aloo bhaji"),
        f("Jeera aloo",                 "bowl (150 g)",          190,    3.0, 26.0,  8.5,  3.0, ""),
        f("Aloo matar",                 "bowl (150 g)",          170,    5.0, 22.0,  7.0,  5.0, "aloo mutter, matar aloo"),
        f("Beans sabzi",                "bowl (150 g)",           95,    2.5, 10.0,  5.0,  4.0, "french beans sabzi, beans poriyal"),
        f("Karela sabzi",               "bowl (150 g)",          110,    2.5, 10.0,  7.0,  4.0, "bitter gourd sabzi, karela"),
        f("Tinda sabzi",                "bowl (150 g)",           85,    1.8,  8.0,  5.0,  2.5, "tinda"),
        f("Arbi sabzi",                 "bowl (150 g)",          180,    2.5, 26.0,  7.0,  5.0, "arbi, colocasia"),
        f("Capsicum sabzi",             "bowl (150 g)",          100,    2.0, 10.0,  6.0,  3.0, "shimla mirch sabzi"),
        f("Methi sabzi",                "bowl (150 g)",           95,    4.0,  8.0,  5.5,  4.5, "methi, fenugreek sabzi"),
        f("Mushroom matar",             "bowl (150 g)",          150,    7.0, 14.0,  7.5,  5.0, ""),
        f("Kadai paneer",               "bowl (150 g)",          290,   14.0, 10.0, 22.0,  3.0, "kadhai paneer"),
        f("Paneer butter masala",       "bowl (150 g)",          350,   13.0, 12.0, 28.0,  2.0, "butter paneer, shahi paneer, paneer makhani"),
        f("Malai kofta",                "bowl (150 g)",          380,    9.0, 22.0, 28.0,  3.0, "kofta"),
        f("Dum aloo",                   "bowl (150 g)",          220,    3.5, 24.0, 12.0,  3.0, ""),
        f("Chana dal",                  "bowl (150 g)",          180,   10.0, 26.0,  4.0,  6.0, "chana daal, bengal gram dal"),
        f("Moong dal",                  "bowl (150 g)",          140,    9.0, 20.0,  2.5,  4.0, "yellow moong dal, moong daal"),
        f("Masoor dal",                 "bowl (150 g)",          150,   10.0, 21.0,  3.0,  5.0, "red lentil dal"),
        f("Urad dal",                   "bowl (150 g)",          190,   11.0, 24.0,  6.0,  5.0, "kali dal, maa ki dal"),
        f("Avial",                      "bowl (150 g)",          160,    3.0, 12.0, 11.0,  4.0, "aviyal"),
        f("Thoran",                     "bowl (100 g)",          110,    2.5,  8.0,  7.5,  3.5, "poriyal, cabbage thoran"),
        f("Kootu",                      "bowl (150 g)",          150,    6.0, 18.0,  6.0,  5.0, ""),
        f("Sprouts curry",              "bowl (150 g)",          160,   10.0, 20.0,  4.5,  6.0, "usal, misal (no farsan)"),
        // --- more breakfast & south indian
        f("Pongal",                     "bowl (150 g)",          250,    7.0, 35.0,  9.0,  2.5, "ven pongal, khara pongal"),
        f("Appam",                      "piece",                 120,    2.0, 22.0,  2.5,  1.0, ""),
        f("Medu vada",                  "piece",                 135,    4.5, 14.0,  7.0,  2.0, "vada, urad vada"),
        f("Pesarattu",                  "piece",                 140,    7.0, 20.0,  3.5,  3.5, "moong dosa, green gram dosa"),
        f("Rava idli",                  "piece",                  80,    2.5, 12.0,  2.5,  0.8, "suji idli"),
        f("Sabudana khichdi",           "bowl (150 g)",          300,    3.5, 50.0, 10.0,  1.5, "sago khichdi"),
        f("Sabudana vada",              "piece",                 130,    1.5, 18.0,  6.0,  0.8, ""),
        f("Thalipeeth",                 "piece",                 170,    5.0, 24.0,  6.0,  4.0, ""),
        f("Gobi paratha",               "piece",                 230,    5.0, 32.0,  9.0,  4.0, "cauliflower paratha"),
        f("Methi paratha",              "piece",                 190,    5.0, 26.0,  7.5,  3.5, ""),
        f("Kuttu roti",                 "piece",                 110,    3.5, 20.0,  2.0,  3.0, "kuttu ki roti, buckwheat roti, kuttu chapati"),
        f("Kuttu puri",                 "piece",                 120,    2.5, 14.0,  6.0,  2.0, "kuttu ki puri, buckwheat puri"),
        f("Singhara roti",              "piece",                 110,    2.0, 21.0,  2.0,  2.5, "singhare ki roti, water chestnut roti"),
        f("Puri",                       "piece",                 100,    2.0, 12.0,  5.0,  1.0, "poori"),
        f("Avocado toast",              "slice",                 190,    5.0, 18.0, 11.0,  6.0, ""),
        f("Egg sandwich",               "piece",                 280,   15.0, 26.0, 12.0,  3.5, ""),
        f("Peanut butter toast",        "slice",                 165,    7.5, 15.0,  9.0,  3.0, "pb toast"),
        // --- breads & rice
        f("Naan",                       "piece",                 260,    8.0, 45.0,  5.0,  2.0, "plain naan"),
        f("Butter naan",                "piece",                 320,    8.0, 45.0, 11.0,  2.0, ""),
        f("Tandoori roti",              "piece",                 120,    4.0, 24.0,  1.0,  3.0, "tandoor roti"),
        f("Rumali roti",                "piece",                 120,    3.5, 22.0,  2.0,  1.0, ""),
        f("Kulcha",                     "piece",                 250,    7.0, 40.0,  7.0,  2.0, "amritsari kulcha"),
        f("Pav",                        "piece",                 120,    4.0, 22.0,  2.0,  1.0, "bun, ladi pav"),
        f("Lemon rice",                 "cup (150 g)",           230,    4.0, 40.0,  6.0,  1.5, "chitranna"),
        f("Fried rice",                 "cup (150 g)",           240,    5.0, 38.0,  7.5,  1.5, "veg fried rice"),
        f("Sambar rice",                "cup (200 g)",           260,    7.0, 45.0,  5.0,  4.0, "sambar sadam"),
        // --- non-veg
        f("Butter chicken",             "bowl (150 g)",          330,   24.0,  8.0, 22.0,  1.0, "murgh makhani"),
        f("Tandoori chicken",           "piece (leg)",           260,   28.0,  4.0, 14.0,  0.5, ""),
        f("Chicken tikka",              "100 g",                 180,   26.0,  4.0,  7.0,  0.5, ""),
        f("Chicken biryani",            "cup (200 g)",           360,   18.0, 45.0, 12.0,  2.0, ""),
        f("Mutton curry",               "bowl (150 g)",          320,   24.0,  6.0, 22.0,  1.0, "goat curry, rogan josh"),
        f("Keema",                      "bowl (150 g)",          300,   22.0,  8.0, 20.0,  2.0, "keema matar, mince"),
        f("Prawn curry",                "bowl (150 g)",          200,   20.0,  6.0, 10.0,  1.0, "shrimp curry, jhinga"),
        f("Fish fry",                   "piece (100 g)",         220,   20.0,  6.0, 13.0,  0.5, "fried fish"),
        // --- snacks & street food
        f("Plain popcorn",              "cup (8 g)",              31,    1.0,  6.2,  0.4,  1.2, "popcorn"),
        f("Trail mix",                  "30 g",                  150,    4.0, 13.0, 10.0,  2.0, "mixed nuts, dry fruit mix"),
        f("Protein bar",                "bar (60 g)",            220,   20.0, 22.0,  7.0,  5.0, ""),
        f("Granola bar",                "bar (35 g)",            140,    3.0, 22.0,  5.0,  2.0, ""),
        f("Rusk",                       "piece",                  40,    1.0,  7.0,  1.0,  0.3, "toast rusk"),
        f("Namkeen",                    "30 g",                  160,    4.0, 14.0, 10.0,  2.0, "mixture"),
        f("Banana chips",               "30 g",                  155,    0.7, 17.0, 10.0,  2.0, ""),
        f("Kachori",                    "piece",                 280,    5.0, 30.0, 16.0,  2.5, ""),
        f("Vada pav",                   "piece",                 300,    6.0, 40.0, 13.0,  3.0, ""),
        f("Pani puri",                  "6 pieces",              180,    3.5, 28.0,  6.0,  3.0, "golgappa, puchka"),
        f("Bhel puri",                  "plate (150 g)",         250,    6.0, 40.0,  8.0,  4.0, "bhelpuri"),
        f("Sev puri",                   "plate (6 pcs)",         300,    5.0, 35.0, 16.0,  3.0, ""),
        f("Misal pav",                  "plate",                 480,   16.0, 60.0, 19.0, 10.0, ""),
        f("Khandvi",                    "piece (25 g)",           40,    1.8,  4.0,  1.8,  0.5, ""),
        f("Momos (veg, steamed)",       "piece",                  40,    1.0,  6.0,  1.2,  0.5, "momos, momo, dumplings"),
        f("Maggi noodles",              "pack (70 g)",           310,    7.0, 44.0, 12.0,  2.0, "maggi, instant noodles"),
        f("French fries",               "medium (115 g)",        365,    4.0, 48.0, 17.0,  4.0, "fries"),
        // --- sweets
        f("Kheer",                      "bowl (150 g)",          230,    6.0, 34.0,  8.0,  0.3, "rice kheer, payasam"),
        f("Suji halwa",                 "bowl (100 g)",          320,    4.0, 45.0, 14.0,  1.0, "sheera, halwa"),
        f("Gajar halwa",                "bowl (100 g)",          280,    5.0, 36.0, 13.0,  2.5, "carrot halwa"),
        f("Rasgulla",                   "piece",                 125,    3.0, 26.0,  1.0,  0,   "rasagola"),
        f("Besan ladoo",                "piece",                 180,    3.5, 20.0, 10.0,  1.0, "ladoo, laddu"),
        f("Jalebi",                     "piece (30 g)",          150,    0.8, 25.0,  5.5,  0.2, ""),
        f("Kaju barfi",                 "piece",                  70,    1.5,  8.0,  3.5,  0.2, "barfi, kaju katli"),
        f("Shrikhand",                  "bowl (100 g)",          250,    6.0, 38.0,  8.0,  0,   ""),
        f("Ice cream",                  "scoop (65 g)",          140,    2.5, 16.0,  7.0,  0.5, "icecream"),
        f("Honey",                      "tsp (7 g)",              21,    0,    5.8,  0,    0,   "shahad"),
        f("Jaggery",                    "piece (10 g)",           38,    0,    9.8,  0,    0,   "gud, gur"),
        f("Sugar",                      "tsp (4 g)",              16,    0,    4.0,  0,    0,   "cheeni"),
        // --- drinks
        f("Banana smoothie",            "glass (300 ml)",        240,    9.0, 40.0,  5.0,  3.0, "banana shake, smoothie"),
        f("Cold coffee",                "glass (300 ml)",        190,    7.0, 26.0,  6.5,  0,   ""),
        f("Shikanji",                   "glass",                  60,    0,   15.0,  0,    0.2, "lemonade, nimbu shikanji"),
        f("Orange juice",               "glass (250 ml)",        110,    1.7, 26.0,  0.5,  0.5, "juice"),
        f("ABC juice",                  "glass (250 ml)",        120,    2.0, 27.0,  0.5,  2.0, "apple beetroot carrot juice"),
        f("Sugarcane juice",            "glass (250 ml)",        180,    0,   45.0,  0,    0,   "ganne ka ras"),
        f("Jaljeera",                   "glass",                  25,    0.2,  6.0,  0,    0.3, ""),
        f("Aam panna",                  "glass",                  90,    0.3, 22.0,  0.2,  0.5, ""),
        f("Sattu drink",                "glass (2 tbsp sattu)",  120,    7.0, 18.0,  2.0,  4.0, "sattu"),
        f("Soy milk",                   "glass (200 ml)",         90,    6.5,  8.0,  3.5,  1.0, ""),
        f("Almond milk",                "glass (200 ml)",         35,    1.0,  1.5,  2.5,  0.5, ""),
        f("Cola",                       "can (330 ml)",          140,    0,   35.0,  0,    0,   "coke, pepsi, soda, soft drink"),
        // --- fruit & dry fruit
        f("Pineapple",                  "cup (150 g)",            75,    0.8, 20.0,  0.2,  2.1, "ananas"),
        f("Strawberries",               "cup (150 g)",            48,    1.0, 11.5,  0.5,  3.0, "strawberry"),
        f("Chikoo",                     "medium",                 95,    0.5, 23.0,  1.2,  6.0, "sapota, chiku"),
        f("Custard apple",              "medium",                120,    2.5, 30.0,  0.4,  5.5, "sitaphal, sharifa"),
        f("Jamun",                      "cup (100 g)",            60,    0.7, 14.0,  0.2,  0.6, ""),
        f("Lychee",                     "10 pieces",              66,    0.8, 16.5,  0.4,  1.3, "litchi"),
        f("Plum",                       "medium",                 30,    0.5,  7.5,  0.2,  0.9, "aloo bukhara"),
        f("Dates",                      "piece",                  23,    0.2,  6.0,  0,    0.6, "khajur"),
        f("Dried figs",                 "piece",                  21,    0.3,  5.0,  0.1,  0.8, "anjeer, figs"),
        f("Dried apricots",             "piece",                  17,    0.2,  4.0,  0,    0.5, "khubani, apricot"),
        // --- protein extras
        f("Boiled chickpeas",           "bowl (100 g)",          165,    9.0, 27.0,  2.6,  7.6, "kabuli chana, chickpeas, chole boiled, boiled kabuli chana, white chana, safed chana, boiled white chana"),
        f("Boiled rajma",               "bowl (100 g)",          127,    8.7, 23.0,  0.5,  6.4, "kidney beans boiled"),
        f("Boiled kala chana"         , "bowl (100 g)"        ,  150,   8.5,  24.0,   2.4,  7.0, "boiled chana, kala chana, black chana, black chickpeas, boiled black chana, ubla chana, chana boiled, boiled kale chane"),
        f("Kala chana chaat"          , "bowl (150 g)"        ,  230,  11.0,  35.0,   5.0, 10.0, "chana chaat, boiled chana chaat, black chana chaat, chana chat"),
        f("Kala chana curry"          , "bowl (150 g)"        ,  210,  10.0,  28.0,   6.5,  9.0, "black chana curry, kale chane, kala chana masala, kala chana sabzi"),
        f("Chana sundal"              , "bowl (100 g)"        ,  180,   8.5,  25.0,   5.0,  7.5, "sundal, kadalai sundal, chickpea sundal, usli, kadle usli, chana usli"),
        f("Ghugni"                    , "bowl (150 g)"        ,  220,  10.0,  32.0,   6.0,  8.0, "ghugni chaat, yellow peas curry, matar chaat, ragda, white peas curry"),
        f("Sprouted kala chana"       , "bowl (100 g)"        ,  135,   8.0,  22.0,   2.0,  6.0, "kala chana sprouts, chana sprouts, black chana sprouts, sprouted chana"),
        f("Matki sprouts"             , "bowl (100 g)"        ,  110,   8.0,  19.0,   0.5,  5.0, "moth bean sprouts, matki, sprouted matki, mataki, matki usal"),
        f("Boiled green moong"        , "bowl (100 g)"        ,  105,   7.0,  19.0,   0.4,  7.6, "boiled moong, whole moong boiled, green gram boiled, boiled green gram, hesaru kalu, boiled whole moong"),
        f("Boiled lobia"              , "bowl (100 g)"        ,  116,   7.7,  21.0,   0.5,  6.5, "lobia, black eyed peas, chawli, alasande, boiled chawli, boiled black eyed peas"),
        f("Boiled horse gram"         , "bowl (100 g)"        ,  125,   8.0,  22.0,   0.5,  5.0, "horse gram, kulthi, hurali, kollu, boiled hurali, boiled kulthi"),
        f("Boiled masoor (whole)"     , "bowl (100 g)"        ,  116,   9.0,  20.0,   0.4,  8.0, "boiled masoor, whole masoor boiled, boiled lentils, sabut masoor"),
        f("Boiled soybeans"           , "bowl (100 g)"        ,  173,  16.6,  10.0,   9.0,  6.0, "soybeans, boiled soya beans, boiled soyabean, soya beans boiled"),
        f("Boiled peanuts"            , "50 g"                ,  160,   6.8,  10.5,  11.0,  4.4, "ubla moongphali, boiled groundnut, boiled groundnuts, boiled shenga, boiled kadlekai, boiled peanut"),
        f("Cheese slice",               "slice (20 g)",           60,    3.5,  1.0,  4.6,  0,   "cheese"),
        f("Mozzarella",                 "30 g",                   85,    6.3,  0.7,  6.3,  0,   ""),
        // --- condiments
        f("Pickle",                     "tsp (10 g)",             25,    0.1,  0.5,  2.5,  0.2, "achaar, achar"),
        f("Tomato ketchup",             "tbsp (15 g)",            17,    0.2,  4.0,  0,    0.1, "ketchup, sauce"),
        f("Mayonnaise",                 "tbsp (15 g)",            95,    0.1,  0.1, 10.0,  0,   "mayo"),
        f("Peanut chutney",             "tbsp (15 g)",            60,    2.5,  2.0,  5.0,  0.8, "groundnut chutney, shengdana chutney"),
        f("Imli chutney",               "tbsp (15 g)",            40,    0.1, 10.0,  0,    0.3, "tamarind chutney, saunth"),

        // --- sweets & desserts (logged from the habits "sugar" column, or any meal)
        f("Chocolate brownie",          "piece (60 g)",          250,    3.0, 33.0, 12.0,  1.5, "brownie, brownies, walnut brownie, fudge brownie"),
        f("Chocolate chip cookie",      "piece (25 g)",          120,    1.4, 16.0,  6.0,  0.6, "cookie, cookies, choco chip cookie"),
        f("Butter cookie",              "piece (10 g)",           50,    0.6,  6.5,  2.5,  0.2, "butter biscuit, nankhatai"),
        f("Cream biscuit",              "piece (12 g)",           60,    0.6,  8.5,  2.6,  0.2, "bourbon, oreo, cream biscuits"),
        f("Chocolate cake",             "slice (80 g)",          320,    4.0, 42.0, 16.0,  1.8, "cake, cake slice, birthday cake, black forest"),
        f("Cheesecake",                 "slice (100 g)",         320,    5.5, 26.0, 22.0,  0.4, ""),
        f("Cupcake",                    "piece",                 240,    2.5, 35.0, 10.0,  0.5, "cup cake"),
        f("Muffin",                     "piece",                 340,    5.0, 50.0, 14.0,  1.5, "chocolate muffin, blueberry muffin"),
        f("Pastry",                     "piece",                 280,    3.5, 35.0, 14.0,  0.6, "cream pastry, pineapple pastry"),
        f("Donut",                      "piece",                 260,    3.5, 31.0, 14.0,  1.0, "doughnut, glazed donut"),
        f("Waffle with syrup",          "piece",                 300,    6.0, 45.0, 11.0,  1.0, "waffle, waffles"),
        f("Pancakes with syrup",        "2 pancakes",            350,    7.0, 60.0,  9.0,  1.5, "pancake, pancakes"),
        f("Milk chocolate",             "bar (40 g)",            215,    3.0, 24.0, 12.0,  1.0, "chocolate bar"),
        f("Tiramisu",                   "piece (100 g)",         280,    5.0, 28.0, 16.0,  0.3, ""),
        f("Chocolate milkshake",        "glass (300 ml)",        330,    9.0, 50.0, 10.0,  1.0, "milkshake, shake, oreo shake"),
        f("Candy",                      "piece (5 g)",            20,    0,    5.0,  0,    0,   "toffee, eclairs, lollipop, gummy, gummies"),
        f("Rasmalai",                   "piece",                 190,    6.0, 24.0,  7.5,  0,   "ras malai"),
        f("Kulfi",                      "stick (70 g)",          200,    4.5, 22.0, 10.0,  0,   "malai kulfi"),
        f("Motichoor ladoo",            "piece",                 175,    2.5, 24.0,  8.0,  0.5, "boondi ladoo"),
        f("Peda",                       "piece",                 110,    2.5, 16.0,  4.0,  0,   "doodh peda, mathura peda"),
        f("Sandesh",                    "piece",                  90,    3.0, 12.0,  3.5,  0,   "sondesh"),
        f("Mysore pak",                 "piece",                 190,    1.5, 18.0, 12.5,  0.5, ""),
        f("Soan papdi",                 "piece (25 g)",          120,    1.5, 16.0,  6.0,  0.4, "son papdi, soan papri"),
        f("Kalakand",                   "piece",                 150,    4.5, 17.0,  7.0,  0,   ""),
        f("Malpua",                     "piece",                 220,    3.5, 30.0, 10.0,  0.5, ""),
        f("Modak",                      "piece",                 130,    2.0, 20.0,  5.0,  1.0, "ukadiche modak"),
        f("Chikki",                     "piece (25 g)",          125,    3.5, 14.0,  6.5,  1.0, "peanut chikki, gajak"),
        f("Rabri",                      "bowl (100 g)",          250,    7.0, 30.0, 11.0,  0,   "rabdi"),
        f("Moong dal halwa",            "bowl (100 g)",          400,    7.0, 42.0, 22.0,  2.0, ""),
        f("Coconut ladoo",              "piece",                 120,    1.0, 13.0,  7.5,  1.5, "nariyal ladoo"),
        f("Sugar in tea",               "tsp (4 g)",              16,    0,    4.0,  0,    0,   "extra sugar, sugar in coffee"),
        f("Mithai (assorted)",          "piece",                 150,    2.5, 20.0,  7.0,  0.3, "mithai, sweet, indian sweet"),
        // --- baked vegetables
        f("Baked vegetables"                , "bowl (150 g)"      ,  110,   3.5,  13.0,   5.0,  4.5, "baked veggies, oven baked vegetables, baked veg"),
        f("Baked vegetables in white sauce" , "bowl (200 g)"      ,  250,   8.0,  20.0,  15.0,  3.0, "veg au gratin, baked veg with cheese, baked vegetables with cheese"),
        // --- single vegetables (raw unless noted), per 100 g
        f("Carrot"                          , "100 g"             ,   41,   0.9,   9.6,   0.2,  2.8, "carrots, gajar"),
        f("French beans"                    , "100 g"             ,   31,   1.8,   7.0,   0.2,  2.7, "beans, green beans"),
        f("Broccoli"                        , "100 g"             ,   34,   2.8,   6.6,   0.4,  2.6, ""),
        f("Cauliflower"                     , "100 g"             ,   25,   1.9,   5.0,   0.3,  2.0, "gobi, phool gobi"),
        f("Cabbage"                         , "100 g"             ,   25,   1.3,   5.8,   0.1,  2.5, "patta gobi"),
        f("Capsicum"                        , "100 g"             ,   24,   1.0,   5.5,   0.2,  1.8, "bell pepper, shimla mirch, red capsicum, yellow capsicum"),
        f("Zucchini"                        , "100 g"             ,   17,   1.2,   3.1,   0.3,  1.0, "courgette"),
        f("Mushrooms"                       , "100 g"             ,   22,   3.1,   3.3,   0.3,  1.0, "mushroom, button mushroom"),
        f("Spinach"                         , "100 g"             ,   23,   2.9,   3.6,   0.4,  2.2, "palak leaves, raw spinach"),
        f("Tomato"                          , "100 g"             ,   18,   0.9,   3.9,   0.2,  1.2, "tomatoes, tamatar"),
        f("Onion"                           , "100 g"             ,   40,   1.1,   9.3,   0.1,  1.7, "onions, pyaz, kanda"),
        f("Beetroot"                        , "100 g"             ,   43,   1.6,   9.6,   0.2,  2.8, "beet, chukandar"),
        f("Green peas"                      , "100 g"             ,   81,   5.4,  14.5,   0.4,  5.1, "peas, matar"),
        f("Boiled potato"                   , "100 g"             ,   87,   1.9,  20.0,   0.1,  1.8, "potato, aloo boiled, boiled aloo"),
        f("Sweet potato (boiled)"           , "100 g"             ,   76,   1.4,  17.7,   0.1,  2.5, "sweet potato, shakarkandi"),
        f("Pumpkin"                         , "100 g"             ,   26,   1.0,   6.5,   0.1,  0.5, "kaddu, red pumpkin"),
        f("Bottle gourd (raw)"              , "100 g"             ,   15,   0.6,   3.4,   0.0,  0.5, "raw lauki, sorekai"),
        f("Ridge gourd (raw)"               , "100 g"             ,   20,   1.2,   4.4,   0.2,  1.1, "raw tori, heerekai"),
        f("Bitter gourd (raw)"              , "100 g"             ,   17,   1.0,   3.7,   0.2,  2.8, "raw karela, hagalakai"),
        f("Okra (raw)"                      , "100 g"             ,   33,   1.9,   7.5,   0.2,  3.2, "raw bhindi, lady finger, bendekai"),
        f("Brinjal (raw)"                   , "100 g"             ,   25,   1.0,   5.9,   0.2,  3.0, "eggplant, raw baingan, badanekai"),
        f("Drumstick"                       , "100 g"             ,   37,   2.1,   8.5,   0.2,  3.2, "moringa, drumsticks, nugge kai"),
        f("Raw banana (cooked)"             , "100 g"             ,   90,   1.2,  22.0,   0.3,  2.5, "raw banana, plantain, kacha kela"),
        f("Radish"                          , "100 g"             ,   16,   0.7,   3.4,   0.1,  1.6, "mooli"),
        f("Lettuce"                         , "100 g"             ,   15,   1.4,   2.9,   0.2,  1.3, "iceberg, salad leaves"),
        f("Baby corn"                       , "100 g"             ,   26,   1.9,   5.0,   0.2,  2.3, ""),
        f("Avocado"                         , "100 g"             ,  160,   2.0,   8.5,  14.7,  6.7, "butter fruit"),
        // --- Bangalore & Karnataka
        f("Ragi mudde"                      , "ball (150 g)"      ,  250,   6.0,  52.0,   1.5,  6.0, "ragi ball, ragi kali"),
        f("Akki roti"                       , "piece"             ,  180,   3.5,  32.0,   4.5,  1.5, "akki rotti, rice roti"),
        f("Neer dosa"                       , "piece"             ,   70,   1.2,  14.0,   1.0,  0.3, "neer dose"),
        f("Set dosa"                        , "plate (3 pcs)"     ,  290,   6.0,  48.0,   8.0,  2.0, "set dose"),
        f("Benne dosa"                      , "piece"             ,  220,   4.0,  28.0,  10.0,  1.0, "davangere benne dosa, butter dosa, benne dose"),
        f("Mysore masala dosa"              , "piece"             ,  340,   7.0,  44.0,  15.0,  3.5, "mysore dosa"),
        f("Rava dosa"                       , "piece"             ,  190,   4.0,  26.0,   8.0,  1.0, "rava dose, onion rava dosa"),
        f("Thatte idli"                     , "piece"             ,  130,   4.0,  26.0,   1.0,  1.2, "plate idli, thatte idly"),
        f("Khara bath"                      , "bowl (150 g)"      ,  260,   5.0,  36.0,  10.0,  2.5, "khara bhath, khara bhaat"),
        f("Kesari bath"                     , "bowl (100 g)"      ,  300,   3.0,  45.0,  12.0,  0.5, "kesari bhath, rava kesari, kesari"),
        f("Chow chow bath"                  , "plate"             ,  560,   8.0,  80.0,  22.0,  3.0, "chow chow bhath"),
        f("Bisi bele bath"                  , "cup (200 g)"       ,  300,   9.0,  48.0,   8.0,  5.0, "bisibelebath, bisi bele bhath"),
        f("Vangi bath"                      , "cup (150 g)"       ,  260,   5.0,  40.0,   9.0,  3.5, "vangibath, brinjal rice"),
        f("Puliyogare"                      , "cup (150 g)"       ,  280,   5.0,  45.0,   9.0,  2.5, "tamarind rice, puliyodarai, puliogare"),
        f("Majjige huli"                    , "bowl (150 g)"      ,  150,   4.0,  10.0,  10.0,  1.5, "more kuzhambu, buttermilk curry"),
        f("Palya"                           , "bowl (150 g)"      ,  110,   3.0,  10.0,   7.0,  4.0, "beans palya, cabbage palya, carrot palya"),
        f("Kosambari"                       , "bowl (100 g)"      ,  100,   5.5,  14.0,   2.5,  4.0, "kosambari salad, moong dal kosambari, hesarubele kosambari"),
        f("Maddur vada"                     , "piece"             ,  150,   2.5,  16.0,   8.5,  1.0, "maddur vade"),
        f("Mangalore buns"                  , "piece"             ,  210,   3.5,  30.0,   8.5,  1.5, "mangalore bun, banana puri, banana buns"),
        f("Goli baje"                       , "4 pieces"          ,  220,   4.0,  25.0,  12.0,  1.0, "mangalore bajji, goli bajji, golibaje"),
        f("Mirchi bajji"                    , "piece"             ,  120,   2.0,  12.0,   7.0,  1.2, "menasinakayi bajji, chilli bajji"),
        f("Paddu"                           , "6 pieces"          ,  210,   5.0,  30.0,   7.0,  2.0, "guliyappa, appe, paniyaram, gunta ponganalu"),
        f("Churmuri"                        , "bowl (100 g)"      ,  200,   5.0,  35.0,   5.0,  3.0, "churumuri, kadlepuri"),
        f("Masala puri"                     , "plate"             ,  320,   8.0,  40.0,  14.0,  6.0, "masalpuri, masal puri"),
        f("Gobi manchurian"                 , "plate (150 g)"     ,  300,   5.0,  30.0,  18.0,  3.0, "gobi manchurian dry, cauliflower manchurian"),
        f("Nippattu"                        , "piece"             ,   60,   1.2,   6.0,   3.5,  0.6, "nippat, thattai"),
        f("Kodubale"                        , "5 pieces"          ,  150,   2.5,  18.0,   7.5,  1.0, ""),
        f("Holige"                          , "piece"             ,  230,   4.0,  38.0,   7.0,  2.0, "obbattu, puran poli, holige obbattu"),
        f("Chiroti"                         , "piece"             ,  180,   2.5,  22.0,   9.0,  0.5, ""),
        f("Kadubu"                          , "piece"             ,   90,   2.0,  15.0,   2.5,  1.0, "idli kadubu, modak kadubu"),
        f("Ragi malt"                       , "glass (250 ml)"    ,  160,   5.5,  28.0,   3.0,  2.5, "ragi java, ragi ambli, ragi porridge drink"),
        f("Badam milk"                      , "glass (250 ml)"    ,  220,   8.0,  28.0,   8.0,  1.0, "badam haal, almond milk drink"),
        f("South Indian meals"              , "plate"             ,  750,  20.0, 120.0,  20.0, 12.0, "meals, full meals, veg meals, udupi meals, thali meals"),
        f("Donne biryani"                   , "plate (250 g)"     ,  450,  22.0,  55.0,  16.0,  2.0, "donne biriyani, military hotel biryani"),
        f("Chicken ghee roast"              , "bowl (150 g)"      ,  400,  28.0,   8.0,  28.0,  1.5, "ghee roast, mangalore ghee roast"),
        f("Kori rotti"                      , "plate"             ,  550,  35.0,  55.0,  20.0,  3.0, "kori roti"),
        f("Mutton pepper fry"               , "bowl (150 g)"      ,  350,  26.0,   6.0,  25.0,  1.5, "pepper fry, mutton fry"),
        f("Mangalorean fish curry"          , "bowl (150 g)"      ,  230,  20.0,   6.0,  14.0,  1.5, "fish gassi, meen gassi, mangalore fish curry"),
        // --- KFC
        f("KFC Hot & Crispy chicken"        , "piece"             ,  290,  20.0,  10.0,  19.0,  0.5, "hot and crispy chicken, kfc chicken, fried chicken, kfc hot and crispy, kfc fried chicken, hot n crispy chicken, kfc hot n crispy"),
        f("KFC Original Recipe chicken"     , "piece"             ,  250,  22.0,   8.0,  15.0,  0.3, "original recipe chicken, kfc original recipe, kfc original"),
        f("KFC Zinger burger"               , "piece"             ,  450,  24.0,  45.0,  19.0,  2.0, "zinger, zinger burger, kfc zinger, chicken zinger"),
        f("KFC Veg Zinger"                  , "piece"             ,  430,  10.0,  55.0,  18.0,  3.0, "veg zinger, kfc veg zinger, veg zinger burger"),
        f("KFC Chicken Longer"              , "piece"             ,  330,  12.0,  38.0,  14.0,  1.5, "chicken longer, kfc chicken longer"),
        f("KFC Popcorn chicken"             , "regular (90 g)"    ,  285,  17.0,  17.0,  17.0,  0.5, "popcorn chicken, kfc popcorn, chicken popcorn"),
        f("KFC Hot wings"                   , "piece"             ,   85,   6.0,   3.0,   5.5,  0.1, "hot wings, kfc wings, chicken wings, wings"),
        f("KFC Chicken strips"              , "piece"             ,  130,  10.0,   7.0,   7.0,  0.2, "kfc strips, chicken strips, smoky red strips, chicken strip"),
        f("KFC Rice bowl"                   , "bowl"              ,  450,  18.0,  60.0,  15.0,  3.0, "rice bowlz, kfc rice bowl, kfc rice bowlz"),
        // --- McDonald's
        f("McAloo Tikki burger"             , "piece"             ,  340,   8.5,  50.0,  11.0,  4.0, "mcaloo tikki, mcaloo, aloo tikki burger"),
        f("McVeggie burger"                 , "piece"             ,  400,  10.0,  50.0,  17.0,  4.0, "mcveggie"),
        f("McChicken burger"                , "piece"             ,  420,  16.0,  45.0,  19.0,  2.0, "mcchicken"),
        f("McSpicy Paneer burger"           , "piece"             ,  650,  21.0,  55.0,  39.0,  3.0, "mcspicy paneer"),
        f("McSpicy Chicken burger"          , "piece"             ,  450,  20.0,  44.0,  21.0,  2.0, "mcspicy chicken, mcspicy"),
        f("Chicken Maharaja Mac"            , "piece"             ,  690,  33.0,  59.0,  36.0,  4.0, "maharaja mac, veg maharaja mac"),
        f("Chicken McNuggets"               , "piece"             ,   43,   2.5,   2.5,   2.5,  0.2, "mcnuggets, mcnugget, chicken nuggets, nuggets, chicken nugget"),
        f("McPuff"                          , "piece"             ,  280,   4.0,  30.0,  16.0,  1.5, "veg pizza mcpuff, mc puff"),
        f("McFlurry"                        , "regular"           ,  290,   6.0,  45.0,   9.0,  0.5, "oreo mcflurry, mc flurry"),
        f("Soft serve cone"                 , "piece"             ,  120,   3.0,  20.0,   3.0,  0.0, "softy, softie, soft serve, mcdonalds cone, ice cream cone"),
        // --- Burger King
        f("Veg Whopper"                     , "piece"             ,  560,  14.0,  65.0,  27.0,  5.0, "bk veg whopper"),
        f("Chicken Whopper"                 , "piece"             ,  620,  30.0,  52.0,  32.0,  3.0, "whopper, bk whopper, bk chicken whopper"),
        f("BK Crispy Veg burger"            , "piece"             ,  350,   8.0,  48.0,  14.0,  3.0, "bk crispy veg, crispy veg burger"),
        f("BK Crispy Chicken burger"        , "piece"             ,  400,  15.0,  42.0,  19.0,  2.0, "bk crispy chicken, crispy chicken burger"),
        // --- burgers & sandwiches (Truffles, Leon's, cafes)
        f("Chicken burger"                  , "piece"             ,  550,  28.0,  45.0,  28.0,  2.0, "grilled chicken burger, leon burger, leons burger, leon grill burger"),
        f("Cheeseburger"                    , "piece"             ,  700,  35.0,  45.0,  42.0,  2.0, "cheese burger, truffles burger, all american burger, smash burger, beef burger"),
        f("Club sandwich"                   , "piece"             ,  550,  25.0,  45.0,  28.0,  3.0, "chicken club sandwich, veg club sandwich"),
        f("Grilled cheese sandwich"         , "piece"             ,  400,  15.0,  35.0,  22.0,  2.0, "grilled cheese, cheese sandwich, cheese toast"),
        // --- pizza (Domino's, Pizza Hut, wood-fired)
        f("Margherita pizza"                , "slice (medium)"    ,  190,   7.0,  25.0,   7.0,  1.2, "margherita, dominos margherita, cheese pizza"),
        f("Farmhouse pizza"                 , "slice (medium)"    ,  210,   7.5,  26.0,   8.5,  1.8, "farmhouse, dominos farmhouse, veg pizza, veggie pizza"),
        f("Peppy Paneer pizza"              , "slice (medium)"    ,  230,   9.0,  26.0,  10.0,  1.5, "peppy paneer, paneer pizza"),
        f("Chicken pizza"                   , "slice (medium)"    ,  250,  12.0,  25.0,  11.0,  1.2, "chicken dominator, pepperoni pizza, bbq chicken pizza, chicken tikka pizza"),
        f("Pan pizza"                       , "slice (medium)"    ,  260,  10.0,  28.0,  12.0,  1.5, "pizza hut pizza, pizza hut pan pizza"),
        f("Wood fired pizza"                , "slice"             ,  170,   7.0,  22.0,   6.0,  1.2, "neapolitan pizza, brick oven pizza, brik oven pizza, sourdough pizza, thin crust pizza, thin crust"),
        f("Garlic breadsticks"              , "piece"             ,   70,   2.0,  10.0,   2.5,  0.5, "breadsticks, dominos garlic bread, garlic bread stick"),
        f("Stuffed garlic bread"            , "piece"             ,  120,   4.0,  14.0,   5.0,  0.6, "cheesy garlic bread, stuffed garlic bread dominos"),
        f("Garlic bread"                    , "slice"             ,  150,   3.5,  18.0,   7.0,  0.8, "garlic toast, cheese garlic bread"),
        f("Choco lava cake"                 , "piece"             ,  350,   5.0,  45.0,  17.0,  1.5, "choco lava, lava cake, chocolate lava cake"),
        // --- Subway (6 inch; footlong = 2)
        f("Subway Veggie Delite"            , "6 inch sub"        ,  230,   9.0,  40.0,   3.0,  5.0, "veggie delite, subway veg, veg sub"),
        f("Subway Paneer Tikka"             , "6 inch sub"        ,  360,  17.0,  45.0,  12.0,  5.0, "subway paneer tikka sub, paneer sub, paneer tikka sub"),
        f("Subway Chicken sub"              , "6 inch sub"        ,  330,  23.0,  47.0,   5.0,  5.0, "chicken teriyaki sub, subway chicken, chicken sub, chicken tikka sub, roast chicken sub"),
        // --- California Burrito (Cali B), Taco Bell, Mexican
        f("Veg burrito"                     , "piece"             ,  650,  20.0,  95.0,  20.0, 13.0, "burrito, bean burrito, cali b burrito, california burrito, cali burrito"),
        f("Chicken burrito"                 , "piece"             ,  720,  38.0,  85.0,  24.0, 10.0, "cali b chicken burrito, chicken california burrito"),
        f("Veg burrito bowl"                , "bowl"              ,  520,  17.0,  75.0,  16.0, 13.0, "burrito bowl, cali b bowl, cali b burrito bowl, mexican bowl, veg mexican bowl"),
        f("Chicken burrito bowl"            , "bowl"              ,  580,  35.0,  65.0,  18.0, 10.0, "chicken mexican bowl, cali b chicken bowl"),
        f("Tacos"                           , "piece"             ,  190,   8.0,  20.0,   9.0,  3.0, "taco, cali b tacos, soft taco, crunchy taco, chicken taco, veg taco"),
        f("Quesadilla"                      , "piece (full)"      ,  600,  24.0,  50.0,  32.0,  5.0, "cheese quesadilla, chicken quesadilla, veg quesadilla"),
        f("Nachos with cheese"              , "plate (150 g)"     ,  500,  10.0,  55.0,  27.0,  5.0, "nachos, loaded nachos, cheese nachos, nachos with salsa"),
        f("Crunchwrap"                      , "piece"             ,  530,  15.0,  70.0,  21.0,  6.0, "crunchwrap supreme, taco bell crunchwrap"),
        // --- pasta & Italian
        f("Red sauce pasta"                 , "plate (250 g)"     ,  450,  13.0,  70.0,  13.0,  5.0, "pasta, arrabbiata, arrabiata, penne arrabbiata, pasta arrabbiata, tomato pasta, marinara pasta"),
        f("White sauce pasta"               , "plate (250 g)"     ,  650,  18.0,  65.0,  35.0,  3.0, "alfredo, alfredo pasta, penne alfredo, fettuccine alfredo, white pasta"),
        f("Pink sauce pasta"                , "plate (250 g)"     ,  560,  15.0,  67.0,  25.0,  4.0, "pink pasta, rosa pasta, mixed sauce pasta"),
        f("Pesto pasta"                     , "plate (250 g)"     ,  600,  16.0,  62.0,  32.0,  4.0, "pesto, basil pesto pasta, pesto penne"),
        f("Aglio olio"                      , "plate (250 g)"     ,  480,  12.0,  65.0,  19.0,  3.0, "spaghetti aglio olio, aglio e olio, garlic pasta"),
        f("Chicken alfredo pasta"           , "plate (300 g)"     ,  750,  38.0,  63.0,  38.0,  3.0, "chicken pasta, chicken alfredo, chicken white sauce pasta"),
        f("Spaghetti bolognese"             , "plate (300 g)"     ,  600,  30.0,  70.0,  21.0,  5.0, "bolognese, spaghetti, meat sauce pasta"),
        f("Mac and cheese"                  , "bowl (200 g)"      ,  500,  18.0,  50.0,  25.0,  2.0, "mac n cheese, macaroni and cheese, mac & cheese, macaroni"),
        f("Lasagna"                         , "piece (250 g)"     ,  450,  22.0,  38.0,  23.0,  3.0, "lasagne, veg lasagna, chicken lasagna"),
        f("Risotto"                         , "plate (250 g)"     ,  450,  11.0,  60.0,  18.0,  2.0, "mushroom risotto"),
        // --- waffles (Belgian Waffle Co & co.)
        f("Nutella waffle"                  , "piece"             ,  450,   7.0,  55.0,  22.0,  2.0, "naked nutella, naked nutella waffle, belgian waffle nutella"),
        f("Chocolate waffle"                , "piece"             ,  480,   7.0,  60.0,  23.0,  2.0, "belgian waffle, belgian waffle co, triple chocolate waffle, dark chocolate waffle, milk chocolate waffle, red velvet waffle, kitkat waffle"),
        f("Waffle with ice cream"           , "piece"             ,  550,   8.0,  70.0,  26.0,  1.5, "waffle sundae, waffle ice cream"),
        f("Waffle sandwich"                 , "piece"             ,  400,   6.0,  52.0,  18.0,  1.5, "waffwich, waffle pop, waffle stick, waffle on a stick"),
        f("Bubble waffle"                   , "piece"             ,  380,   7.0,  55.0,  14.0,  1.0, "egg waffle, hong kong waffle"),
        // --- cafes (Starbucks, Third Wave, Blue Tokai, CCD)
        f("Cafe latte"                      , "tall (350 ml)"     ,  190,  10.0,  16.0,   9.0,  0.0, "latte, starbucks latte, third wave latte, blue tokai latte, flat white"),
        f("Cappuccino"                      , "tall (350 ml)"     ,  130,   7.0,  11.0,   6.0,  0.0, "capuccino, cappucino"),
        f("Cafe mocha"                      , "tall (350 ml)"     ,  290,  10.0,  35.0,  12.0,  2.0, "mocha"),
        f("Caramel macchiato"               , "tall (350 ml)"     ,  250,   9.0,  33.0,   9.0,  0.0, "caramel latte, macchiato"),
        f("Frappuccino"                     , "tall (350 ml)"     ,  370,   5.0,  54.0,  15.0,  1.0, "java chip frappuccino, java chip, frappe, caramel frappuccino, cold frappe"),
        f("Iced latte"                      , "tall (350 ml)"     ,  130,   7.0,  11.0,   6.0,  0.0, "iced coffee, iced americano with milk"),
        f("Cold brew"                       , "tall (350 ml)"     ,    5,   0.3,   0.0,   0.0,  0.0, "cold brew coffee"),
        f("Hot chocolate"                   , "cup (300 ml)"      ,  300,  11.0,  38.0,  12.0,  2.0, "hot cocoa, signature hot chocolate"),
        f("Bubble tea"                      , "glass (500 ml)"    ,  350,   3.0,  70.0,   7.0,  0.0, "boba, boba tea, milk tea boba, taro bubble tea"),
        f("Iced tea"                        , "glass (350 ml)"    ,  130,   0.0,  33.0,   0.0,  0.0, "peach iced tea, lemon iced tea"),
        f("Fresh lime soda"                 , "glass (300 ml)"    ,   90,   0.0,  22.0,   0.0,  0.0, "lime soda, nimbu soda, sweet lime soda"),
        f("Virgin mojito"                   , "glass (350 ml)"    ,  150,   0.0,  38.0,   0.0,  0.0, "mocktail, mojito mocktail"),
        f("Croissant"                       , "piece"             ,  270,   5.5,  30.0,  14.0,  1.5, "butter croissant"),
        f("Chocolate croissant"             , "piece"             ,  330,   6.0,  35.0,  18.0,  2.0, "pain au chocolat, choco croissant"),
        // --- Koramangala breakfast & bar food
        f("Eggs benedict"                   , "plate (2 eggs)"    ,  550,  22.0,  30.0,  38.0,  1.5, "egg benedict, eggs benny"),
        f("English breakfast"               , "plate"             ,  850,  40.0,  60.0,  50.0,  6.0, "full english, big breakfast, full breakfast"),
        f("French toast"                    , "2 slices"          ,  350,  11.0,  40.0,  16.0,  1.5, "eggy bread"),
        f("Shakshuka"                       , "bowl"              ,  350,  18.0,  15.0,  24.0,  4.0, "shakshouka"),
        f("Peri peri fries"                 , "serving (150 g)"   ,  450,   6.0,  55.0,  23.0,  5.0, "masala fries, loaded fries, cheese fries"),
        f("Onion rings"                     , "serving (100 g)"   ,  330,   4.0,  38.0,  18.0,  2.0, ""),
        f("Fish and chips"                  , "plate"             ,  800,  35.0,  70.0,  42.0,  5.0, "fish n chips, fish & chips"),
        f("Caesar salad"                    , "bowl"              ,  450,  30.0,  15.0,  30.0,  3.0, "chicken caesar, chicken caesar salad"),
        f("Beer"                            , "pint (500 ml)"     ,  215,   2.0,  18.0,   0.0,  0.0, "pint, draught beer, craft beer, toit beer, lager"),
        f("Wine"                            , "glass (150 ml)"    ,  125,   0.1,   4.0,   0.0,  0.0, "red wine, white wine"),
        f("Cocktail"                        , "glass"             ,  220,   0.0,  20.0,   0.0,  0.0, "mojito, margarita, long island iced tea, sangria, cosmopolitan"),
        // --- Chinese, momos, Asian (Koramangala)
        f("Chicken momos (steamed)"         , "piece"             ,   45,   3.0,   5.0,   1.5,  0.3, "chicken momo, chicken momos, chicken dumplings, wow momo chicken"),
        f("Fried momos"                     , "piece"             ,   60,   1.5,   7.0,   3.0,  0.4, "fried momo, fried veg momos, pan fried momos"),
        f("Tandoori momos"                  , "piece"             ,   55,   2.0,   6.0,   2.5,  0.4, "tandoori momo"),
        f("Hakka noodles"                   , "plate (250 g)"     ,  400,   9.0,  60.0,  14.0,  4.0, "noodles, chowmein, chow mein, veg noodles, veg hakka noodles"),
        f("Schezwan fried rice"             , "plate (250 g)"     ,  450,   9.0,  70.0,  15.0,  3.0, "schezwan rice, szechuan fried rice"),
        f("Chicken fried rice"              , "plate (250 g)"     ,  480,  20.0,  65.0,  15.0,  2.0, "egg fried rice, chicken egg fried rice"),
        f("Chilli chicken"                  , "plate (200 g)"     ,  450,  32.0,  18.0,  28.0,  2.0, "chilly chicken, chicken chilli, dragon chicken"),
        f("Chilli paneer"                   , "plate (200 g)"     ,  450,  20.0,  18.0,  33.0,  2.0, "chilly paneer, paneer chilli"),
        f("Veg manchurian"                  , "bowl (200 g)"      ,  300,   6.0,  30.0,  18.0,  4.0, "manchurian, veg manchurian gravy"),
        f("Spring rolls"                    , "piece"             ,  125,   2.0,  14.0,   7.0,  1.0, "spring roll, veg spring roll"),
        f("Dim sum"                         , "piece"             ,   45,   2.0,   6.0,   1.5,  0.3, "dimsum, har gow, siu mai"),
        f("Khow suey"                       , "bowl (400 g)"      ,  550,  15.0,  60.0,  28.0,  4.0, "khao suey, khowsuey, burma burma khow suey"),
        f("Thai curry with rice"            , "plate"             ,  650,  14.0,  75.0,  32.0,  4.0, "green curry, red curry, thai green curry, thai red curry, thai curry"),
        f("Pad thai"                        , "plate (300 g)"     ,  600,  20.0,  75.0,  24.0,  3.0, "phad thai"),
        f("Ramen"                           , "bowl"              ,  500,  20.0,  60.0,  20.0,  3.0, "chicken ramen, shin ramyun, ramyeon, korean ramen, ramyun"),
        f("Sushi"                           , "piece"             ,   45,   2.0,   8.0,   0.7,  0.3, "sushi roll, maki, california roll, nigiri"),
        f("Korean fried chicken"            , "100 g"             ,  300,  18.0,  14.0,  19.0,  0.5, "korean chicken, yangnyeom chicken, kfc korean style"),
        f("Bibimbap"                        , "bowl"              ,  560,  20.0,  85.0,  15.0,  6.0, "bibimbab"),
        f("Tteokbokki"                      , "bowl (250 g)"      ,  380,   7.0,  80.0,   3.0,  2.0, "topokki, tteok, korean rice cakes"),
        f("Kimbap"                          , "roll (8 pcs)"      ,  330,  10.0,  55.0,   7.0,  3.0, "gimbap"),
        f("Poke bowl"                       , "bowl"              ,  500,  25.0,  60.0,  16.0,  5.0, "poke"),
        // --- rolls, shawarma, Arabian
        f("Chicken shawarma"                , "roll"              ,  500,  28.0,  45.0,  22.0,  3.0, "shawarma, shawarma roll, chicken shawarma roll"),
        f("Shawarma plate"                  , "plate"             ,  650,  35.0,  55.0,  30.0,  5.0, "shawarma platter, arabian plate"),
        f("Falafel wrap"                    , "piece"             ,  450,  14.0,  55.0,  19.0,  9.0, "falafel, falafel roll"),
        f("Chicken kathi roll"              , "piece"             ,  450,  22.0,  45.0,  20.0,  2.0, "chicken roll, kathi roll, chicken tikka roll, rolls on wheels, faasos chicken wrap"),
        f("Egg roll"                        , "piece"             ,  350,  12.0,  40.0,  15.0,  2.0, "egg kathi roll, anda roll"),
        f("Alfaham chicken"                 , "quarter"           ,  350,  35.0,   3.0,  22.0,  0.5, "al faham, alfaham, arabian grilled chicken, quarter grilled chicken"),
        f("Chicken 65"                      , "100 g"             ,  280,  20.0,  10.0,  18.0,  0.5, ""),
        // --- Bangalore favourites (Meghana, Empire, Rameshwaram, MTR)
        f("Meghana chicken biryani"         , "plate (450 g)"     ,  750,  38.0,  80.0,  30.0,  3.0, "meghana biryani, meghana boneless biryani, boneless biryani, andhra biryani"),
        f("Ghee rice"                       , "plate (250 g)"     ,  450,   6.0,  65.0,  18.0,  1.0, "empire ghee rice"),
        f("Chicken kebab"                   , "100 g"             ,  280,  22.0,   8.0,  18.0,  0.5, "chicken kabab, empire kebab, empire chicken kebab, kebab"),
        f("Ghee podi idli"                  , "2 idlis"           ,  280,   6.0,  40.0,  10.0,  2.0, "podi idli, rameshwaram podi idli, podi idly"),
        f("Ghee masala dosa"                , "piece"             ,  400,   7.0,  48.0,  20.0,  3.0, "ghee roast dosa, rameshwaram dosa, ghee roast masala dosa"),
        // --- Iyengar bakery & desserts
        f("Veg puff"                        , "piece"             ,  250,   4.0,  25.0,  15.0,  1.5, "puff, bakery puff, veg puffs"),
        f("Egg puff"                        , "piece"             ,  280,   8.0,  24.0,  17.0,  1.0, "egg puffs"),
        f("Chicken puff"                    , "piece"             ,  300,  10.0,  24.0,  18.0,  1.0, "chicken puffs"),
        f("Honey cake"                      , "piece (70 g)"      ,  260,   3.0,  40.0,  10.0,  0.5, "iyengar honey cake"),
        f("Dilpasand"                       , "piece"             ,  300,   5.0,  42.0,  13.0,  2.0, "dil pasand"),
        f("Khara bun"                       , "piece"             ,  220,   5.0,  32.0,   8.0,  1.5, "masala bun"),
        f("Cream bun"                       , "piece"             ,  250,   4.0,  35.0,  10.0,  1.0, "cream roll"),
        f("Benne biscuit"                   , "piece"             ,   60,   1.0,   7.0,   3.0,  0.2, "bakery biscuit"),
        f("Bread omelette"                  , "plate"             ,  350,  15.0,  30.0,  18.0,  1.5, "bread omlette, omelette sandwich"),
        f("Death by Chocolate"              , "serving"           ,  650,   9.0,  85.0,  30.0,  3.0, "dbc, corner house dbc"),
        f("Hot chocolate fudge"             , "serving"           ,  500,   8.0,  65.0,  24.0,  2.0, "hcf, corner house hcf"),
        f("Gadbad ice cream"                , "glass"             ,  550,   8.0,  80.0,  22.0,  2.0, "gadbad, pabbas gadbad"),
        f("Sizzling brownie"                , "plate"             ,  550,   7.0,  70.0,  28.0,  2.0, "brownie with ice cream, brownie sundae"),
        // --- chocolates: Ferrero, Kinder
        f("Ferrero Rocher"                  , "piece (12.5 g)"    ,   73,   1.0,   5.6,   5.3,  0.5, "ferrero, rocher"),
        f("Raffaello"                       , "piece (10 g)"      ,   62,   0.8,   4.4,   4.7,  0.3, "ferrero raffaello"),
        f("Kinder Joy"                      , "egg (20 g)"        ,  110,   1.6,  10.4,   7.0,  0.2, "kinder joy egg"),
        f("Kinder Bueno"                    , "bar (21.5 g)"      ,  122,   2.0,  10.6,   8.0,  0.4, "bueno"),
        f("Kinder chocolate"                , "bar (12.5 g)"      ,   71,   1.1,   6.6,   4.4,  0.0, "kinder bar"),
        f("Nutella"                         , "tbsp (15 g)"       ,   80,   0.9,   8.6,   4.6,  0.5, "nutella spread, hazelnut spread"),
        // --- chocolates: Cadbury
        f("Cadbury Dairy Milk"              , "bar (25 g)"        ,  134,   1.9,  14.5,   7.5,  0.4, "dairy milk, cdm, cadbury chocolate, cadbury"),
        f("Dairy Milk Silk"                 , "bar (60 g)"        ,  330,   4.5,  34.0,  19.5,  1.0, "silk, cadbury silk, silk bubbly, silk oreo, silk roast almond"),
        f("Dairy Milk Fruit n Nut"          , "bar (36 g)"        ,  185,   3.0,  20.0,  10.0,  1.0, "fruit n nut, cadbury fruit n nut"),
        f("Dairy Milk Crackle"              , "bar (36 g)"        ,  190,   2.5,  22.0,  10.0,  0.5, "crackle"),
        f("Dairy Milk Roast Almond"         , "bar (36 g)"        ,  195,   3.2,  19.5,  11.5,  1.0, "roast almond"),
        f("Cadbury 5 Star"                  , "bar (22 g)"        ,  105,   0.8,  15.0,   4.5,  0.0, "five star, fivestar, 5star, 5 star"),
        f("Cadbury Perk"                    , "bar (13 g)"        ,   65,   0.7,   8.5,   3.2,  0.2, "perk"),
        f("Cadbury Gems"                    , "pack (17.8 g)"     ,   85,   1.0,  12.5,   3.5,  0.0, "gems"),
        f("Cadbury Fuse"                    , "bar (25 g)"        ,  125,   2.5,  14.0,   6.5,  0.5, "fuse"),
        f("Cadbury Bournville"              , "bar (31 g)"        ,  160,   2.0,  16.0,  10.0,  2.5, "bournville"),
        f("Cadbury Celebrations"            , "piece (8 g)"       ,   40,   0.5,   5.0,   2.0,  0.1, "celebrations"),
        f("Cadbury Temptations"             , "bar (72 g)"        ,  380,   5.5,  40.0,  22.0,  2.0, "temptations"),
        // --- chocolates: Nestle
        f("KitKat"                          , "2 fingers (18 g)"  ,   92,   1.3,  11.4,   4.6,  0.3, "kit kat, nestle kitkat"),
        f("Munch"                           , "bar (10 g)"        ,   50,   0.6,   6.5,   2.4,  0.1, "nestle munch"),
        f("Milkybar"                        , "bar (12.5 g)"      ,   68,   1.0,   7.4,   3.8,  0.0, "milky bar, white chocolate"),
        f("Bar One"                         , "bar (22 g)"        ,  100,   1.0,  15.0,   4.0,  0.1, "barone, nestle bar one"),
        // --- chocolates: Mars, Hershey's, Lindt, Toblerone
        f("Snickers"                        , "bar (50 g)"        ,  245,   4.5,  30.0,  12.0,  1.2, "snicker"),
        f("Mars bar"                        , "bar (51 g)"        ,  230,   2.0,  36.0,   8.5,  0.5, "mars"),
        f("Bounty"                          , "bar (28.5 g)"      ,  140,   1.1,  17.0,   7.5,  1.0, ""),
        f("Twix"                            , "finger (25 g)"     ,  123,   1.2,  16.0,   6.0,  0.4, ""),
        f("Galaxy"                          , "bar (36 g)"        ,  196,   2.5,  20.0,  11.5,  0.5, "galaxy chocolate, galaxy smooth milk"),
        f("M&M's"                           , "pack (45 g)"       ,  220,   2.0,  31.0,   9.5,  1.0, "mnms, mms, m n ms"),
        f("Hershey's Kisses"                , "piece (4.5 g)"     ,   22,   0.3,   2.7,   1.2,  0.1, "kisses, hershey kisses"),
        f("Hershey's bar"                   , "bar (40 g)"        ,  210,   3.0,  24.0,  12.0,  1.0, "hersheys, hershey, hershey chocolate"),
        f("Toblerone"                       , "bar (35 g)"        ,  185,   2.0,  21.0,  10.0,  0.8, ""),
        f("Lindt dark 70%"                  , "2 squares (20 g)"  ,  114,   1.9,   7.0,   8.2,  2.0, "lindt, lindt dark, lindt excellence, lindt 70"),
        f("Lindor truffle"                  , "piece (12.5 g)"    ,   77,   0.6,   5.0,   6.2,  0.2, "lindor"),
        // --- chocolates: Indian brands
        f("Amul milk chocolate"             , "bar (40 g)"        ,  220,   3.0,  23.0,  13.0,  1.0, "amul chocolate"),
        f("Amul dark chocolate"             , "bar (40 g)"        ,  215,   3.0,  20.0,  14.0,  3.0, "amul dark"),
        f("Amul Fruit n Nut"                , "bar (40 g)"        ,  210,   3.5,  21.0,  13.0,  1.5, "amul fruit n nut chocolate"),
        f("Campco chocolate"                , "bar (25 g)"        ,  130,   1.8,  15.0,   7.0,  0.5, "campco"),
        f("Paul n Mike dark chocolate"      , "2 squares (20 g)"  ,  110,   1.6,   9.0,   8.0,  2.0, "paul n mike, paul and mike, smoor dark chocolate, mason n co, artisan dark chocolate, pascati, manam chocolate, bon fiction"),
        // --- chips
        f("Lay's chips"                     , "pack (50 g)"       ,  270,   3.4,  26.0,  17.5,  2.0, "lays, lays classic, lays salted, lays magic masala, magic masala, lays cream n onion, lays american style, potato chips, chips, wafers, potato wafers"),
        f("Uncle Chipps"                    , "pack (50 g)"       ,  270,   3.0,  28.0,  16.5,  2.0, "uncle chips"),
        f("Balaji wafers"                   , "pack (45 g)"       ,  245,   3.0,  24.0,  15.5,  2.0, "balaji, balaji masala masti"),
        f("Bingo Mad Angles"                , "pack (50 g)"       ,  255,   3.5,  30.0,  13.5,  2.0, "mad angles, bingo"),
        f("Bingo Tedhe Medhe"               , "pack (50 g)"       ,  270,   3.0,  28.0,  16.0,  1.5, "tedhe medhe"),
        f("Kurkure"                         , "pack (50 g)"       ,  275,   3.0,  28.0,  17.0,  1.0, "kurkure masala munch"),
        f("Doritos"                         , "pack (50 g)"       ,  250,   3.5,  30.0,  13.0,  2.0, "doritos nacho cheese"),
        f("Pringles"                        , "serving (30 g)"    ,  160,   1.5,  15.0,  10.5,  1.0, ""),
        f("Cornitos nacho crisps"           , "pack (30 g)"       ,  145,   2.0,  19.0,   7.0,  1.5, "cornitos, tortilla chips"),
        f("Too Yumm"                        , "pack (30 g)"       ,  130,   2.0,  20.0,   4.5,  1.5, "tooyumm, too yumm chips"),
        f("Act II popcorn"                  , "pack (30 g)"       ,  150,   2.5,  18.0,   8.0,  3.0, "act 2, act ii, butter popcorn, microwave popcorn"),
        // --- namkeen: Haldiram's, Bikaji
        f("Aloo bhujia"                     , "30 g"              ,  170,   3.0,  14.0,  11.0,  1.5, "bhujia, haldirams bhujia, haldirams aloo bhujia, bikaji bhujia"),
        f("Bhujia sev"                      , "30 g"              ,  170,   4.0,  14.0,  11.0,  2.0, "sev, ratlami sev, bikaneri bhujia, bikaji sev"),
        f("Moong dal namkeen"               , "30 g"              ,  160,   7.0,  15.0,   8.0,  2.0, "haldirams moong dal, fried moong dal"),
        f("Khatta meetha"                   , "30 g"              ,  160,   3.0,  16.0,   9.5,  1.5, "haldirams khatta meetha"),
        f("Navratan mixture"                , "30 g"              ,  165,   4.0,  14.0,  10.5,  2.0, "navratan, navrattan, haldirams navratan"),
        f("Masala peanuts"                  , "30 g"              ,  165,   6.0,  10.0,  11.5,  2.0, "coated peanuts, haldirams peanuts, masala coated peanuts"),
        f("Murukku"                         , "piece (15 g)"      ,   75,   1.3,   8.0,   4.0,  0.5, "chakli, chakri"),
        // --- Choco Pie & chocolate snacks (Lotte, Cadbury, ITC, Britannia, Parle, Unibic)
        f("Choco Pie"                       , "piece (28 g)"      ,  120,   1.3,  17.0,   5.2,  0.3, "chocopie, lotte choco pie, choco pies"),
        f("Cadbury Choco Bakes"             , "piece (12.5 g)"    ,   62,   0.8,   8.0,   3.0,  0.3, "choco bakes, chocobakes"),
        f("Cadbury Nutties"                 , "pack (30 g)"       ,  150,   2.6,  18.0,   7.5,  0.8, "nutties"),
        f("Cadbury Shots"                   , "pack (18 g)"       ,   90,   1.0,  13.0,   3.8,  0.2, "shots"),
        f("Cadbury Choclairs"               , "piece (5.5 g)"     ,   25,   0.2,   3.8,   1.0,  0.0, "choclairs, choclairs gold"),
        f("Dark Fantasy Choco Fills"        , "piece (12.5 g)"    ,   63,   0.7,   8.0,   3.2,  0.3, "dark fantasy, choco fills, sunfeast dark fantasy"),
        f("Hide n Seek"                     , "piece (4 g)"       ,   20,   0.3,   2.7,   0.9,  0.1, "parle hide n seek, hide and seek"),
        f("Good Day biscuit"                , "piece (7.5 g)"     ,   37,   0.5,   4.8,   1.8,  0.1, "good day, britannia good day, good day choco chip, good day cashew"),
        f("Unibic cookie"                   , "piece (9 g)"       ,   45,   0.5,   6.0,   2.2,  0.2, "unibic, unibic cookies, unibic choco chip"),
        f("Parle-G"                         , "piece (4.6 g)"     ,   22,   0.3,   3.5,   0.6,  0.1, "parle g, parleg, glucose biscuit"),
        f("Britannia cake"                  , "slice (25 g)"      ,  100,   1.5,  13.0,   4.5,  0.3, "winkies, gobbles, britannia fruit cake, britannia chocolate cake, packaged cake"),
        // --- Indian craft chocolate
        f("Fabelle chocolate"               , "2 squares (20 g)"  ,  110,   1.5,   9.0,   8.0,  2.0, "fabelle, itc fabelle, fabelle dark"),
        f("Amul 90% dark chocolate"         , "2 squares (20 g)"  ,  120,   2.0,   4.0,  10.5,  3.0, "amul 90, amul bitter chocolate, amul 90 dark"),
        // --- toffees & candies (Parle, Lotte, DS, Perfetti, Ravalgaon)
        f("Melody toffee"                   , "piece (4 g)"       ,   18,   0.1,   3.2,   0.6,  0.0, "melody, parle melody"),
        f("Kismi bar"                       , "piece (6.5 g)"     ,   28,   0.1,   5.5,   0.6,  0.0, "kismi, parle kismi"),
        f("Coffee Bite"                     , "piece (4 g)"       ,   18,   0.1,   3.3,   0.5,  0.0, "lotte coffee bite"),
        f("Mango Bite"                      , "piece (4 g)"       ,   16,   0.0,   3.9,   0.0,  0.0, "parle mango bite"),
        f("Pulse candy"                     , "piece (4 g)"       ,   15,   0.0,   3.9,   0.0,  0.0, "pulse, kachcha aam pulse"),
        f("Pan Pasand"                      , "piece (4 g)"       ,   16,   0.0,   3.9,   0.1,  0.0, "ravalgaon pan pasand, paan pasand"),
        f("Alpenliebe"                      , "piece (4 g)"       ,   17,   0.0,   3.8,   0.2,  0.0, "alpenliebe lollipop"),
        f("Chewing gum"                     , "piece"             ,    5,   0.0,   1.5,   0.0,  0.0, "gum, center fresh, centre fresh, boomer, happydent"),
        // --- chocolate malt drinks (2 tsp powder; milk counted separately)
        f("Bournvita"                       , "2 tsp (20 g)"      ,   77,   1.4,  17.0,   0.4,  0.5, "cadbury bournvita"),
        f("Horlicks"                        , "2 tsp (27 g)"      ,  104,   2.9,  21.0,   0.9,  0.5, "chocolate horlicks"),
        f("Boost"                           , "2 tsp (20 g)"      ,   76,   1.5,  16.5,   0.4,  0.5, ""),
        f("Complan"                         , "2 tsp (33 g)"      ,  140,   6.0,  20.0,   4.0,  0.5, "chocolate complan"),
        // --- momos (more kinds; per piece)
        f("Jhol momos (veg)"                , "piece with jhol"   ,   55,   1.6,   8.0,   2.0,  0.6, "jhol momo, jhol momos, veg jhol momo, veg jhol momos, momo jhol, soup momo, soupy momos"),
        f("Jhol momos (chicken)"            , "piece with jhol"   ,   65,   3.5,   6.5,   2.8,  0.4, "chicken jhol momo, chicken jhol momos"),
        f("Chilli momos"                    , "piece"             ,   70,   1.5,   9.0,   3.2,  0.5, "chilli momo, momo chilli, schezwan momos, c momo"),
        f("Kurkure momos"                   , "piece"             ,   80,   1.8,   9.0,   4.0,  0.5, "kurkure momo, crispy momos, crunchy momos"),
        f("Paneer momos"                    , "piece"             ,   55,   2.5,   5.5,   2.6,  0.3, "paneer momo"),
        f("Cheese corn momos"               , "piece"             ,   55,   2.0,   6.0,   2.5,  0.4, "cheese corn momo, corn cheese momos, cheese momos"),
        f("Pork momos"                      , "piece"             ,   60,   3.0,   5.0,   3.0,  0.2, "pork momo, buff momos, buff momo"),
        f("Momo chutney"                    , "tbsp (15 g)"       ,   15,   0.4,   1.8,   0.8,  0.5, "momo sauce, red momo chutney, spicy momo chutney"),
        // --- thukpa & Tibetan / Nepali
        f("Veg thukpa"                      , "bowl (400 ml)"     ,  300,   8.0,  50.0,   7.0,  4.0, "thukpa, thupka, tibetan noodle soup, vegetable thukpa"),
        f("Chicken thukpa"                  , "bowl (400 ml)"     ,  380,  22.0,  45.0,  11.0,  3.0, "chicken thupka"),
        f("Egg thukpa"                      , "bowl (400 ml)"     ,  350,  15.0,  46.0,  11.0,  3.0, "egg thupka"),
        f("Thenthuk"                        , "bowl (400 ml)"     ,  350,  12.0,  55.0,   8.0,  3.0, "then thuk, hand pulled noodle soup"),
        f("Laphing"                         , "plate (150 g)"     ,  250,   4.0,  40.0,   8.0,  1.5, "laping, lafing"),
        f("Sha phaley"                      , "piece"             ,  220,   9.0,  22.0,  10.0,  1.0, "shaphaley, shapale, shabhaley"),
        f("Tingmo"                          , "piece (60 g)"      ,  150,   4.0,  28.0,   2.0,  1.0, "tibetan steamed bread, ting momo"),
        f("Sel roti"                        , "piece (50 g)"      ,  180,   2.5,  28.0,   6.5,  0.5, "selroti"),
        f("Wai Wai noodles"                 , "pack (75 g)"       ,  350,   7.0,  45.0,  16.0,  2.0, "wai wai, waiwai"),
        f("Butter tea"                      , "cup"               ,  150,   1.5,   3.0,  15.0,  0.0, "po cha, tibetan tea, tibetan butter tea"),
        f("Smoked pork with bamboo shoot"   , "bowl (150 g)"      ,  380,  20.0,   6.0,  31.0,  2.0, "naga pork, smoked pork, pork bamboo shoot, axone pork"),
        // --- Indo-Chinese soups
        f("Manchow soup"                    , "bowl (250 ml)"     ,  130,   3.0,  15.0,   6.0,  2.0, "manchow, veg manchow soup"),
        f("Hot n sour soup"                 , "bowl (250 ml)"     ,  110,   4.0,  13.0,   4.0,  1.5, "hot and sour soup, hot sour soup, hot n sour"),
        f("Wonton soup"                     , "bowl (250 ml)"     ,  180,  10.0,  20.0,   6.0,  1.0, "wanton soup"),
        f("Fried wontons"                   , "piece"             ,   60,   2.5,   5.0,   3.5,  0.2, "wonton, wontons, fried wonton, chicken wonton"),
        // --- mandi (Nahdi Mandi & Arabian places); a quarter plate is one person
        f("Chicken mandi (quarter)"         , "plate"             ,  900,  50.0,  95.0,  34.0,  3.0, "mandi, chicken mandi, mandhi, chicken mandhi, quarter mandi, quarter chicken mandi, nahdi mandi, arabian mandi"),
        f("Chicken mandi (half)"            , "plate (2 people)"  , 1750,  98.0, 185.0,  66.0,  6.0, "half mandi, half chicken mandi"),
        f("Chicken mandi (full)"            , "plate (4 people)"  , 3400, 190.0, 360.0, 130.0, 12.0, "full mandi, full chicken mandi, family mandi"),
        f("Mutton mandi"                    , "plate (1 piece)"   , 1000,  45.0,  95.0,  48.0,  3.0, "lamb mandi, mutton mandhi, lamb mandhi, gosht mandi"),
        f("Fish mandi"                      , "plate"             ,  800,  45.0,  95.0,  25.0,  3.0, "fish mandhi"),
        f("Alfaham mandi"                   , "plate (quarter)"   ,  950,  52.0,  95.0,  38.0,  3.0, "al faham mandi, alfaham chicken mandi, grilled chicken mandi"),
        f("Peri peri mandi"                 , "plate (quarter)"   ,  950,  50.0,  96.0,  38.0,  3.0, "peri peri chicken mandi"),
        f("Mandi rice"                      , "plate (300 g)"     ,  520,   9.0,  90.0,  13.0,  2.0, "mandhi rice, mandi rice only"),
        f("Chicken kabsa"                   , "plate"             ,  850,  45.0,  95.0,  30.0,  3.0, "kabsa, kabsa rice, majboos, chicken majboos"),
        // --- shawaya & grills
        f("Lebanese shawaya"                , "quarter"           ,  330,  33.0,   3.0,  21.0,  0.5, "shawaya, shawaya chicken, lebanese shawaya chicken, lebanese grilled chicken, quarter shawaya"),
        f("Lebanese shawaya (half)"         , "half chicken"      ,  660,  66.0,   6.0,  42.0,  1.0, "half shawaya, half lebanese shawaya"),
        f("Lebanese shawaya (full)"         , "full chicken"      , 1320, 132.0,  12.0,  84.0,  2.0, "full shawaya, full lebanese shawaya"),
        f("Masala shawaya"                  , "quarter"           ,  350,  33.0,   5.0,  22.0,  1.0, "masala shawaya chicken, spicy shawaya"),
        f("Alfaham chicken (half)"          , "half chicken"      ,  700,  70.0,   6.0,  44.0,  1.0, "half alfaham, half al faham"),
        f("Alfaham chicken (full)"          , "full chicken"      , 1400, 140.0,  12.0,  88.0,  2.0, "full alfaham, full al faham"),
        f("Lebanese chicken wings"          , "piece"             ,   75,   6.0,   1.0,   5.0,  0.0, "lebanese wings, lebanese chicken wing, garlic lemon wings, toum wings, grilled wings"),
        f("Lebanese big wing (mandi)"       , "piece (whole wing)",  190,  15.0,   1.5,  14.0,  0.0, "big lebanese wing, lebanese big wing, big lebanese chicken wing, mandi wing, big wing, whole wing, lebanese big chicken wing"),
        // --- Arabic breads & sides
        f("Kuboos"                          , "piece (60 g)"      ,  160,   5.5,  32.0,   1.0,  1.3, "khubz, khuboos, kubboos, arabic bread, arabic rotti, mandi rotti, pita bread, pita"),
        f("Kerala parotta"                  , "piece (70 g)"      ,  230,   4.5,  33.0,   9.0,  1.5, "parotta, porotta, malabar parotta, kerala porotta, coin parotta"),
        f("Toum"                            , "tbsp (15 g)"       ,  100,   0.1,   0.5,  11.0,  0.0, "garlic sauce, garlic mayo, mandi mayo, arabic mayo"),
        f("Mandi chutney"                   , "tbsp (15 g)"       ,   10,   0.3,   2.0,   0.1,  0.4, "dakkus, mandi salan, tomato chutney mandi"),
        f("Fattoush"                        , "bowl (150 g)"      ,  160,   3.0,  15.0,  10.0,  3.0, "fattoush salad, lebanese salad"),
        f("Kunafa"                          , "piece (100 g)"     ,  380,   6.0,  40.0,  22.0,  1.0, "kunafeh, knafeh, kunafa cheese"),
        f("Baklava"                         , "piece (30 g)"      ,  130,   2.0,  14.0,   7.5,  0.6, "baklawa"),
        f("Sulaimani tea"                   , "cup"               ,   40,   0.0,  10.0,   0.0,  0.0, "sulaimani, suleimani, suleimani chai, black lemon tea")
    );

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        // Older databases stored meal slots as a fixed enum column; turn them into plain text so new
        // slots (like SWEETS) fit. Harmless if already varchar or the table doesn't exist.
        for (String table : List.of("meal_entry", "day_card_item", "day_card_text")) {
            try {
                jdbc.execute("ALTER TABLE " + table + " ALTER COLUMN meal_type SET DATA TYPE VARCHAR(32)");
            } catch (Exception ignored) {
                // table missing or already fine
            }
        }
        // Drop built-in foods that are no longer in the catalog (diary entries keep their own copy of the numbers).
        java.util.Set<String> names = new java.util.HashSet<>();
        for (F x : CATALOG) names.add(x.name().toLowerCase());
        foods.findAll().stream()
                .filter(f -> f.userId == null && !names.contains(f.name.toLowerCase()))
                .forEach(foods::delete);
        for (F x : CATALOG) {
            Food f = foods.findFirstByUserIdIsNullAndNameIgnoreCase(x.name()).orElseGet(Food::new);
            f.name = x.name();
            f.unit = x.unit();
            f.kcal = x.kcal();
            f.protein = x.protein();
            f.carbs = x.carbs();
            f.fat = x.fat();
            f.fiber = x.fiber();
            f.aliases = x.aliases();
            f.ingredients = Ingredients.forFood(x.name());
            foods.save(f);
        }

        // Re-read every card's text so improvements to the food list and matching apply to old cards too.
        for (FlashCard c : cards.findAll()) {
            cardService.reparse(c);
            cards.save(c);
        }

        // One-time upgrade for accounts made before whole-day cards existed (createdOn was added with them):
        // set their start date and give them the sample day card if they have none.
        for (com.bodywise.domain.User u : users.findAll()) {
            if (u.createdOn != null) continue;
            u.createdOn = logs.findFirstByUserIdOrderByDateAsc(u.id).map(l -> l.date)
                    .orElse(java.time.LocalDate.now(clock));
            users.save(u);
            if (cards.findByUserIdOrderByTitleAsc(u.id).isEmpty()) seedCardsFor(u.id);
        }
    }

    /** A sample whole-day card for new accounts, so the daily plan works right away. */
    @Transactional
    public void seedCardsFor(Long userId) {
        Map<MealType, String> meals = new EnumMap<>(MealType.class);
        meals.put(EARLY_MORNING, "1 glass coriander seed water, 5 soaked almonds, 1 soaked walnut");
        meals.put(BREAKFAST, "1 bowl paneer masala oats, 1 bowl mixed sprouts");
        meals.put(MID_MORNING, "1 cup spearmint tea, 1 seasonal fruit");
        meals.put(LUNCH, "1 bowl lauki sabzi, 2 jowar roti, 100 g low fat curd, 1 bowl salad");
        meals.put(TEA_TIME, "30 g roasted chana, 1 glass chia seed water");
        meals.put(DINNER, "1 low fat paneer wrap, 1 tbsp dhaniya chutney");
        meals.put(POST_DINNER, "1 cup chamomile tea");
        FlashCard c = new FlashCard();
        c.userId = userId;
        c.title = "Sample day (edit me)";
        c.notes = "Type each meal as plain text; calories are worked out automatically.";
        cardService.setMeals(c, meals);
        cards.save(c);
    }
}
