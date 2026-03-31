package tiw.is.pizza.dto;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tiw.is.pizza.entities.Ingredient;
import tiw.is.pizza.utils.DataGenerator;

import static org.junit.jupiter.api.Assertions.*;

class IngredientDtoTest {
    private Ingredient[] ingredients;

    @BeforeEach
    void setUp() {
        ingredients = DataGenerator.generateIngredients();
    }

    @Test
    void fromEntity() {
        for (Ingredient ingredient : ingredients) {
            IngredientDto dto = IngredientDto.fromEntity(ingredient);
            assertNotNull(dto);
            assertEquals(ingredient.getName(), dto.name());
            assertEquals(ingredient.getPrice(), dto.price());
        }
    }

    @Test
    void toEntity() {
        for (Ingredient ingredient : ingredients) {
            IngredientDto dto = IngredientDto.fromEntity(ingredient);
            Ingredient entity = IngredientDto.toEntity(dto);
            assertNotNull(entity);
            assertEquals(dto.name(), entity.getName());
            assertEquals(dto.price(), entity.getPrice());
        }
    }

    @Test
    void serialize() {
        for (Ingredient ingredient : ingredients) {
            IngredientDto dto = IngredientDto.fromEntity(ingredient);
            String json = IngredientDto.serialize(dto);
            assertNotNull(json);
            assertTrue(json.contains(dto.name()));
            assertTrue(json.contains(String.valueOf(dto.price())));
        }
    }

    @Test
    void deserialize() {
        for (Ingredient ingredient : ingredients) {
            IngredientDto dto = IngredientDto.fromEntity(ingredient);
            String json = IngredientDto.serialize(dto);
            Ingredient entity = IngredientDto.toEntity(IngredientDto.deserialize(json));
            assertNotNull(entity);
            assertEquals(dto.name(), entity.getName());
            assertEquals(dto.price(), entity.getPrice());
            assertEquals(ingredient, entity);
        }
    }
}