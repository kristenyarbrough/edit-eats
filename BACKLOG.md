# Edit Eats Backlog

## Sprint 1 - Recipe Management

### Ingredient Categories
- [x] Create IngredientCategory entity
- [x] Create IngredientCategoryRepository
- [x] Create IngredientCategoryService
- [x] Create IngredientCategoryController

### Ingredients
- [x] Create Ingredient entity
- [x] Create IngredientRepository
- [x] Create CreateIngredientRequest DTO
- [x] Create IngredientService
- [x] Create IngredientController

### Recipes
- [x] Create Recipe entity
- [x] Create RecipeIngredient entity
- [x] Create RecipeRepository
- [x] Create RecipeService
- [x] Create RecipeController
- [x] Create RecipeStep entity
- [x] Create RecipeStepRepository

### Testing
- [x] Test in Swagger

---

## Sprint 2 - Complete Recipe Creation Workflow

### Recipes
- [x] Update RecipeIngredient entity
- [x] Create RecipeCategory entity (supporting multiple categories per recipe)
- [x] Create their repositories
- [x] Extend CreateRecipeRequest to include ingredients and categories
- [x] Update RecipeService.createRecipe() to save:
  - [x] the recipe
  - [x] the categories
  - [x] all ingredients
  - [x] all steps
  - in a single transaction

## Sprint 3 - Add meal plan functionality

### Meal Planning

- [x] Design meal plan model
- [x] Create MealPlan entity
- [x] Create MealType enum
- [x] Create MealPlanEntry entity
- [x] CRUD endpoints
  - [x] DTOs
  - [x] Repository
  - [x] Service
  - [x] Controller
- [x] Tests

## Sprint 4 - Complete Meal Plan Workflow

### Update and Delete Meal Plans

- [x] UpdateMealPlanRequest
- [x] MealPlanService.updateMealPlan()
- [x] Tests for Update
- [x] PUT controller endpoint + tests
- [x] Delete MealPlan + its MealPlanRecipes
- [x] Tests for Delete
- [x] DELETE controller endpoint + tests

## Sprint 5 - Generate shopping lists

### Shopping Lists

- [x] Generate shopping list
- [x] Combine duplicate ingredients
- [x] Convert units
- [x] Group by ingredient category

## Next Sprint - Import recipes

### Recipe Importing

- [x] Import recipe from URL
- [x] Extract ingredients
- [x] Extract method
- [ ] Download recipe image
- [x] Save source URL

---

## Future Features

### Pantry

- [ ] Track pantry items
- [ ] Suggest recipes from pantry
- [ ] Highlight missing ingredients

### Users

- [ ] Registration
- [ ] Login
- [ ] JWT authentication
- [ ] Personal ingredient categories
- [ ] Personal recipe categories

---

## Nice to Have

- [ ] Favourite recipes
- [ ] Recipe ratings
- [ ] Notes on recipes
- [ ] Nutrition information
- [ ] Dark mode
- [ ] Update README.md


# Domain Model

## Recipe
- id
- name
- prepMinutes
- cookMinutes
- passiveMinutes
- servings
- difficulty
- sourceUrl
- imageUrl
- storageInstructions
- freezerInstructions
- user

Relationships:
- RecipeIngredients
- RecipeIngredientSections
- RecipeSteps
- RecipeInstructionSections
- RecipeCategories

## RecipeIngredient
- recipe
- ingredient
- quantity
- unit
- preparation
- optional
- displayOrder

## RecipeStep
- recipe
- stepNumber
- instruction

## Ingredient
- name
- defaultUnit
- ingredientCategory

## RecipeCategory
- name

## IngredientCategory
- name

# Future Improvements

- [x] Add createdAt to Recipe
- [x] Add lastModifiedAt to Recipe
- [x] Recipe search
- [ ] Recipe pagination
- [ ] Recently viewed recipes
- [ ] Favourite recipes
- [ ] Recipe ratings
- [x] Import recipe from URL
- [ ] Upload image to Recipe
- [x] Update recipe
- [ ] Add createdBy to Recipe
- [ ] Allow adding ingredient by name (search by name)

---

## Plan

### Phase 1 — Core recipe management (where we are now)
- [x] ✅ Ingredient
- [x] ✅ IngredientCategory
- [x] 🚧 Recipe
- [x] 🚧 RecipeStep
- [x] 🚧 RecipeIngredient
- [x] ⏳ RecipeCategory

### Phase 2 — Editing
- [x] Update recipe
- [x] Add/remove ingredients
- [x] Reorder steps
- [x] Delete recipe

### Phase 3 — The exciting features
- [x] Recipe import from URL
- [x] Shopping list generation
- [x] Scale recipes (2 serves → 8 serves)
- [ ] Pantry
- [x] Meal planner

### Phase 4 — Make the existing recipe system excellent

- [ ] 🔎 Recipe search/filtering
  - [ ] Search
    - [ ] Get recipe by ID
    - [ ] Search recipes
    - [ ] List recipes
  - [ ] Filter
    - [ ] Filter by category
    - [ ] Filter by ingredient
  - [ ] Sort
- [ ] ⭐ Favourite recipes
- [x] 📥 Recipe upload/import
- [x] ✏️ Edit imported recipe
- [ ] 🥫 Pantry/inventory/fridge
- [ ] ☑️ Shopping-list check-off/editing
  - [ ] provide totalMinutes and derive cookMinutes or prepMinutes?
  - [x] passiveTime - important if things need to be made in advance
- [ ] Better unit converter, converting between metric and US

###  Phase 5 — Make meal planning smarter
- [ ] 📋 Save/reuse meal plans (Meal Plan templates)
- [ ] 🔄 Repeat a previous week
- [ ] 🧮 Smarter serving adjustments
- [ ] 🛒 Pantry-aware shopping lists

### Phase 6 — Turn it into an app
- [ ] 👥 Users and authentication
- [ ] 📱 Frontend/mobile app
  - [ ] Recipes
    - [x] Import a text recipe
    - [x] Import a recipe from URL
      - [x] Add substitution ingredient matcher
      - [x] Import notes to a recipe
      - [ ] Add alternative name for ingredient?
      - [ ] Better search (find closest match of ingredient)
      - [ ] Start with cursor in import field
      - [ ] Clear recipe url once recipe is saved
      - [ ] Improve error messaging when an ingredient already exists:
        - currently: 'Could not create ingredient (500).'
      - [ ] Save recipe error is not centred
      - [ ] Incorporate ingredient quantities into method (with switch)
    - [ ] Add a recipe from scratch
    - [ ] Import from an image of a recipe (e.g. cookbook)
    - [ ] Import from instagram
      - [ ] Caption
      - [ ] Reel
    - [x] Edit a recipe
      - [x] Reorder steps
      - [x] Reorder ingredients
      - [x] When adding a section add an ingredient/step (no empty sections)
      - [x] Error messages
      - [x] Add a new recipe category
        - [ ] Require recipe category?
      - [x] Update UI for recipe categories
      - [x] Success messages
      - [x] Add a photo URL
        - [ ] Upload/store photo?
      - [x] Add source URL
    - [x] Save a recipe
    - [x] Display recipes
      - [x] Ingredient checkboxes
      - [x] Strike out ingredients and method steps when completed
      - [ ] Cook mode - keep screen on
    - [ ] Filter recipes
    - [ ] Search for recipes
    - [ ] Delete recipe categories
    - [ ] Edit recipe categories?
    - [x] Delete a recipe
    - [x] Use icons
    - [ ] Delete ingredients
    - [ ] Edit ingredients
  - [ ] MealPlan
  - [ ] ShoppingList
  - [ ] Dining Eats
  - [ ] Recipe Notes

###  Phase 7 — Personal dining
- [ ] 🍽️ Restaurants
- [ ] 📍 Restaurant visits
- [ ] 🍴 Dishes ordered
- [ ] ⭐ Personal dish ratings
- [ ] 📝 Personal notes
- [ ] 📷 Food photos
- [ ] 👥 Number of diners
- [ ] 💰 Price / spend
- [ ] 🔁 "What did I order last time?"
- [ ] ❤️ Favourite dishes
- [ ] 🚫 Never-order-again dishes
- [ ] 💡 "What should I order next time?"

###  Phase 8 — Personal intelligence

"I'm going back to this restaurant tonight. What should I order?"

Edit Eats could look at your own history and answer from your own experiences.

## Roadmap
### Now

<h4 style="text-align: center;">🔎 Recipe search/filtering</h4>

<p style="text-align: center;">↓</p>

<h4 style="text-align: center;">🖥️ Build the first React UI</h4>

<p style="text-align: center;">↓</p>

<h4 style="text-align: center;">⭐ Favourites</h4>

<p style="text-align: center;">↓</p>

<h4 style="text-align: center;">🖥️ Favourites UI</h4>

<p style="text-align: center;">↓</p>

<h4 style="text-align: center;">📥 Recipe upload/import</h4>

<p style="text-align: center;">↓</p>

<h4 style="text-align: center;">🖥️ Recipe editor</h4>

<p style="text-align: center;">↓</p>

<h4 style="text-align: center;">🥫 Pantry</h4>

<p style="text-align: center;">↓</p>

<h4 style="text-align: center;">🛒 Smarter shopping list</h4>

<p style="text-align: center;">↓</p>

<h4 style="text-align: center;">📅 Reusable meal plans</h4>

<p style="text-align: center;">↓</p>

<h4 style="text-align: center;">🍽️ Dining Journal</h4>

<p style="text-align: center;">↓</p>

<h4 style="text-align: center;">📱 Eventually mobile</h4>