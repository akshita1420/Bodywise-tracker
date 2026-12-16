package com.bodywise.service;

import com.bodywise.domain.Food;
import com.bodywise.repo.FoodRepo;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;

/** Autocomplete fills in a food's full name, so every name must be read back as that same food. */
class FoodParserTest {

    private final FoodParser parser = new FoodParser(catalog());

    private static FoodRepo catalog() {
        List<Food> foods = new ArrayList<>();
        for (SeedData.F x : SeedData.CATALOG) {
            Food f = new Food();
            f.name = x.name();
            f.unit = x.unit();
            f.kcal = x.kcal();
            f.aliases = x.aliases();
            foods.add(f);
        }
        FoodRepo repo = Mockito.mock(FoodRepo.class);
        Mockito.when(repo.visibleTo(any())).thenReturn(foods);
        return repo;
    }

    private void check(String text, String food, double qty, List<String> wrong) {
        List<FoodParser.Parsed> r = parser.parse(1L, text);
        boolean ok = r.size() == 1 && r.get(0).matched() && r.get(0).food().name.equals(food)
                && r.get(0).quantity() == qty && !r.get(0).approximate();
        if (!ok) wrong.add("\"" + text + "\" should be " + qty + " x " + food + ", got "
                + r.stream().map(p -> p.quantity() + " x " + (p.matched() ? p.food().name : "?") + (p.approximate() ? " (approx)" : "")).toList());
    }

    @Test
    void everyFoodNameIsReadBackAsItself() {
        List<String> wrong = new ArrayList<>();
        for (SeedData.F x : SeedData.CATALOG) {
            check(x.name(), x.name(), 1, wrong);
            check("2 " + x.name(), x.name(), 2, wrong);
            check(x.name().toLowerCase(), x.name(), 1, wrong);
        }
        assertTrue(wrong.isEmpty(), wrong.size() + " wrong:\n" + String.join("\n", wrong));
    }

    @Test
    void everyAliasFindsItsFood() {
        List<String> wrong = new ArrayList<>();
        for (SeedData.F x : SeedData.CATALOG)
            for (String a : x.aliases().split(",")) if (!a.isBlank()) check(a.trim(), x.name(), 1, wrong);
        assertTrue(wrong.isEmpty(), wrong.size() + " wrong:\n" + String.join("\n", wrong));
    }

    @Test
    void severalFoodsOnOneLineStaySeparate() {
        List<String> got = parser.parse(1L, "2 Cadbury 5 Star, 6 Momos (veg, steamed) and dal, 5 star, 100 g Chicken 65").stream()
                .map(p -> p.quantity() + " " + p.food().name).toList();
        assertEquals(List.of("2.0 Cadbury 5 Star", "6.0 Momos (veg, steamed)", "1.0 Dal", "1.0 Cadbury 5 Star", "1.0 Chicken 65"), got);
        assertEquals("2 Cadbury 5 Star", parser.parse(1L, "2 Cadbury 5 Star").get(0).raw());
    }

    @Test
    void mandiOrdersReadAsTyped() {
        List<String> got = parser.parse(1L, "mandi rice, 3 big lebanese wings, half mandi, 1 chicken mandi, 6 lebanese wings, 2 kuboos, 1 mandi rotti, quarter shawaya, half shawaya, 2 tbsp toum, mutton mandi, kunafa").stream()
                .map(p -> p.quantity() + " " + p.food().name + (p.approximate() ? " (approx)" : "")).toList();
        assertEquals(List.of("1.0 Mandi rice", "3.0 Lebanese big wing (mandi)", "1.0 Chicken mandi (half)", "1.0 Chicken mandi (quarter)", "6.0 Lebanese chicken wings", "2.0 Kuboos",
                "1.0 Kuboos", "1.0 Lebanese shawaya", "1.0 Lebanese shawaya (half)", "2.0 Toum", "1.0 Mutton mandi", "1.0 Kunafa"), got);
    }

    @Test
    void boiledChanaAndLegumesReadAsTyped() {
        List<String> got = parser.parse(1L, "boiled chana, 150 g boiled chana, chana chaat, 2 bowls sundal, boiled peanuts, boiled moong, kabuli chana, roasted chana, lobia, hurali, chana sprouts, ghugni, kala chana curry").stream()
                .map(p -> p.quantity() + " " + p.food().name + (p.approximate() ? " (approx)" : "")).toList();
        assertEquals(List.of("1.0 Boiled kala chana", "1.5 Boiled kala chana", "1.0 Kala chana chaat", "2.0 Chana sundal", "1.0 Boiled peanuts", "1.0 Boiled green moong",
                "1.0 Boiled chickpeas", "1.0 Roasted chana", "1.0 Boiled lobia", "1.0 Boiled horse gram", "1.0 Sprouted kala chana", "1.0 Ghugni", "1.0 Kala chana curry"), got);
    }
}
