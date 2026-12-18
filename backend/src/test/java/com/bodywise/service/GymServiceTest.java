package com.bodywise.service;

import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GymServiceTest {

    /** Every exercise name and alias must lead back to that exercise, and no word may belong to two exercises. */
    @Test
    void everyNameAndAliasFindsItsExercise() {
        Map<String, String> owner = new HashMap<>();
        StringBuilder wrong = new StringBuilder();
        for (GymService.Exercise e : GymService.CATALOG) {
            for (String w : (e.name() + "," + e.aliases()).split(",")) {
                String k = w.trim().toLowerCase(Locale.ROOT);
                if (k.isEmpty()) continue;
                String prev = owner.putIfAbsent(k, e.name());
                if (prev != null && !prev.equals(e.name())) wrong.append("\n'").append(k).append("' is on ").append(prev).append(" and ").append(e.name());
                GymService.Exercise got = GymService.find(w);
                if (got == null || !got.name().equals(e.name())) wrong.append("\n'").append(w.trim()).append("' should be ").append(e.name());
            }
        }
        assertTrue(wrong.isEmpty(), wrong.toString());
    }

    @Test
    void absNamesAsTyped() {
        assertEquals("Crunches", GymService.find("crunches").name());
        assertEquals("Sit-ups", GymService.find("situps").name());
        assertEquals("Side plank", GymService.find("side plank").name());
        assertEquals("Plank", GymService.find("plank").name());
        assertEquals("Hanging leg raises", GymService.find("knee raises").name());
        assertEquals("Abs workout", GymService.find("abs").name());
        assertEquals("Abs", GymService.find("bicycle crunches").group());
        assertEquals("Alternate crunches", GymService.find("alternate crunch").name());
        assertEquals("Alternate leg raises", GymService.find("single leg raises").name());
        assertEquals("Alternate V-ups", GymService.find("alternate v ups").name());
        assertEquals("V-ups", GymService.find("v ups").name());
        assertEquals("Leg raises", GymService.find("leg raise").name());
        assertEquals("Barbell shoulder press", GymService.find("military press").name());
        assertEquals("Dumbbell shoulder press", GymService.find("shoulder press").name());
        assertEquals("Plate front raise", GymService.find("disc front raise").name());
    }
}
