package com.findit.findit.config;

import com.findit.findit.entity.CanteenSpot;
import com.findit.findit.repository.CanteenSpotRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class CanteenCatalogSeeder implements CommandLineRunner {

    private final CanteenSpotRepository canteenSpotRepository;

    public CanteenCatalogSeeder(CanteenSpotRepository canteenSpotRepository) {
        this.canteenSpotRepository = canteenSpotRepository;
    }

    @Override
    public void run(String... args) {
        if (canteenSpotRepository.count() > 0) {
            return;
        }

        canteenSpotRepository.saveAll(List.of(
            spot(
                "Central Brew Café",
                "Student Union · Ground Floor",
                "Warm acoustic corner ideal for first coffee chats, pastries, and easy campus conversations.",
                "Iced Caramel Latte & Croissant, Matcha Oat Latte & Muffin, Cold Brew & Bagel, Hot Chocolate Duo",
                "Cozy Window Booths",
                null
            ),
            spot(
                "North Quad Bistro",
                "North Academic Quad",
                "Lively campus dining hub with shared wood tables, fresh bowls, and signature comfort meals.",
                "Artisan Pesto Pasta Bowl, Loaded Campus Burger & Fries, Crispy Paneer Wrap Combo, Margherita Flatbread",
                "Sunlit Courtyard Tables",
                null
            ),
            spot(
                "Library Garden Terrace",
                "Main Library · East Patio",
                "Relaxed outdoor terrace near the central lawn for post-study snack breaks and evening tea.",
                "Masala Chai & Samosa Platter, Avocado Toast & Smoothie, Berry Yogurt Parfait, Grilled Panini Combo",
                "Quiet Garden Patio",
                null
            ),
            spot(
                "Atrium Street Kitchen",
                "Engineering Block · Level 1",
                "Quick-bite hangout known for street-style tacos, ramen bowls, and late-afternoon desserts.",
                "Street Tacos & Lemonade, Spicy Ramen Bowl, Boba Tea & Waffle Bites, Teriyaki Rice Bowl",
                "High-Top Lounge Seating",
                null
            )
        ));
    }

    private CanteenSpot spot(
            String name,
            String zone,
            String description,
            String foodOptions,
            String seatingVibe,
            String imageUrl) {
        CanteenSpot s = new CanteenSpot();
        s.setName(name);
        s.setCampusZone(zone);
        s.setDescription(description);
        s.setFoodOptions(foodOptions);
        s.setSeatingVibe(seatingVibe);
        s.setImageUrl(imageUrl);
        s.setActive(true);
        return s;
    }
}
