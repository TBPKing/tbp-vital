
import { useCallback, useEffect, useRef, useState } from 'react';
import {
  ActivityIndicator,
  Modal,
  Pressable,
  ScrollView,
  StyleSheet,
  Text,
  TextInput,
  View,
} from 'react-native';
import { SafeAreaView } from 'react-native-safe-area-context';
import { useFocusEffect } from 'expo-router';

import { apiRequest } from '@/api/client';
import { useAuth } from '@/contexts/AuthContext';

const COLORS = {
  background: '#F6F8F7',
  card: '#FFFFFF',
  primary: '#16A36A',
  text: '#202923',
  secondary: '#77817B',
  border: '#E8EDE9',
};

type MealType = 'BREAKFAST' | 'LUNCH' | 'DINNER' | 'SNACK';

type Food = {
  id: number;
  name: string;
  calories: number;
  protein: number;
  carbohydrates: number;
  fat: number;
};

type FoodPage = {
  content: Food[];
  totalPages: number;
  totalElements: number;
  number: number;
  size: number;
};

type MealItem = {
  id: number;
  foodId: number;
  foodName: string;
  quantityGrams: number;
  calories: number;
  protein: number;
  carbohydrates: number;
  fat: number;
};

type Meal = {
  id: number;
  mealType: MealType;
  mealDate: string;
  note: string | null;
  createdAt: string;
  items: MealItem[];
  totalCalories: number;
  totalProtein: number;
  totalCarbohydrates: number;
  totalFat: number;
};

type NutritionSummary = {
  targetCalories: number;
};

type SavedMeal = {
  id: number;
  name: string;
  mealType: MealType;
  createdAt: string;
  items: {
    foodId: number;
    foodName: string;
    quantityGrams: number;
    calories: number;
    protein: number;
    carbohydrates: number;
    fat: number;
  }[];
  totalCalories: number;
  totalProtein: number;
  totalCarbohydrates: number;
  totalFat: number;
};

const MEAL_TYPES: {
  type: MealType;
  name: string;
  icon: string;
}[] = [
  { type: 'BREAKFAST', name: 'Mic dejun', icon: '☀️' },
  { type: 'LUNCH', name: 'Prânz', icon: '🍽️' },
  { type: 'DINNER', name: 'Cină', icon: '🌙' },
  { type: 'SNACK', name: 'Gustări', icon: '🍎' },
];

function getTodayDate() {
  const today = new Date();
  const year = today.getFullYear();
  const month = String(today.getMonth() + 1).padStart(2, '0');
  const day = String(today.getDate()).padStart(2, '0');

  return `${year}-${month}-${day}`;
}

function addDays(date: string, days: number) {
  const [year, month, day] = date.split('-').map(Number);
  const result = new Date(year, month - 1, day);

  result.setDate(result.getDate() + days);

  const nextYear = result.getFullYear();
  const nextMonth = String(result.getMonth() + 1).padStart(2, '0');
  const nextDay = String(result.getDate()).padStart(2, '0');

  return `${nextYear}-${nextMonth}-${nextDay}`;
}

function formatSelectedDate(date: string) {
  const today = getTodayDate();

  if (date === today) {
    return 'Astăzi';
  }

  if (date === addDays(today, -1)) {
    return 'Ieri';
  }

  const [year, month, day] = date.split('-');

  return `${day}.${month}.${year}`;
}

function formatNumber(value: number) {
  return Math.round(value).toLocaleString('ro-RO');
}

function formatMacro(value: number) {
  return Number(value.toFixed(1)).toLocaleString('ro-RO');
}

export default function MealsScreen() {
  const { session } = useAuth();
  const accessToken = session?.accessToken;

  const [meals, setMeals] = useState<Meal[]>([]);
  const [targetCalories, setTargetCalories] = useState(0);

  const [selectedDate, setSelectedDate] = useState(getTodayDate());

  const [isLoading, setIsLoading] = useState(true);
  const [isSaving, setIsSaving] = useState(false);
  const [isSearching, setIsSearching] = useState(false);

  const [error, setError] = useState<string | null>(null);

  const [formVisible, setFormVisible] = useState(false);
  const [selectedMeal, setSelectedMeal] = useState<MealType>('BREAKFAST');

  const [foodSearch, setFoodSearch] = useState('');
  const [foods, setFoods] = useState<Food[]>([]);
  const [selectedFood, setSelectedFood] = useState<Food | null>(null);
  const [quantityGrams, setQuantityGrams] = useState('100');
  const [formError, setFormError] = useState('');

  const reloadRef = useRef(0);

  const [favorites, setFavorites] = useState<Food[]>([]);
  const [savedMeals, setSavedMeals] = useState<SavedMeal[]>([]);
  const [showFavorites, setShowFavorites] = useState(false);
  const [favoriteBusyId, setFavoriteBusyId] = useState<number | null>(null);

  const [savedMealsVisible, setSavedMealsVisible] = useState(false);
  const [saveMealVisible, setSaveMealVisible] = useState(false);
  const [mealToSave, setMealToSave] = useState<Meal | null>(null);
  const [savedMealName, setSavedMealName] = useState('');
  const [savedMealError, setSavedMealError] = useState('');
  const [isSavingSavedMeal, setIsSavingSavedMeal] = useState(false);
  const [savedMealBusyId, setSavedMealBusyId] = useState<number | null>(null);

  useFocusEffect(
    useCallback(() => {
      if (!accessToken) {
        return;
      }

      let isActive = true;

      async function loadMeals() {
        try {
          const [mealsResponse, summaryResponse] = await Promise.all([
            apiRequest<Meal[]>(
              `/api/meals?date=${selectedDate}`,
              { token: accessToken }
            ),
            apiRequest<NutritionSummary>(
              `/api/nutrition/summary?date=${selectedDate}`,
              { token: accessToken }
            ),
          ]);

          if (!isActive) {
            return;
          }

          setMeals(mealsResponse);
          setTargetCalories(summaryResponse.targetCalories);
          setError(null);
        } catch (err) {
          if (!isActive) {
            return;
          }

          setError(
            err instanceof Error
              ? err.message
              : 'Nu am putut încărca mesele.'
          );
        } finally {
          if (isActive) {
            setIsLoading(false);
          }
        }
      }

      void loadMeals();

      return () => {
        isActive = false;
      };
    }, [accessToken, selectedDate])
  );

  useEffect(() => {
    if (!accessToken) {
      return;
    }

    let isActive = true;

    async function loadPersonalLists() {
      try {
        const [favoriteResponse, savedMealResponse] = await Promise.all([
          apiRequest<Food[]>('/api/favorites', { token: accessToken }),
          apiRequest<SavedMeal[]>('/api/saved-meals', { token: accessToken }),
        ]);

        if (isActive) {
          setFavorites(favoriteResponse);
          setSavedMeals(savedMealResponse);
        }
      } catch (err) {
        if (isActive) {
          setError(
            err instanceof Error
              ? err.message
              : 'Nu am putut încărca favoritele și mesele salvate.'
          );
        }
      }
    }

    void loadPersonalLists();

    return () => {
      isActive = false;
    };
  }, [accessToken]);

  const consumedCalories = meals.reduce(
    (total, meal) => total + meal.totalCalories,
    0
  );

  const remainingCalories = targetCalories - consumedCalories;

  const progress =
    targetCalories > 0
      ? Math.min((consumedCalories / targetCalories) * 100, 100)
      : 0;

  function changeDate(days: number) {
    const nextDate = addDays(selectedDate, days);

    if (nextDate > getTodayDate()) {
      return;
    }

    setIsLoading(true);
    setError(null);
    setSelectedDate(nextDate);
  }

  async function searchFoods() {
    const search = foodSearch.trim();

    if (search.length < 2) {
      setFormError('Introdu cel puțin două caractere pentru căutare.');
      return;
    }

    setIsSearching(true);
    setShowFavorites(false);
    setFormError('');
    setSelectedFood(null);
    setFoods([]);

    try {
      const response = await apiRequest<FoodPage>(
        `/api/foods?page=0&size=20&search=${encodeURIComponent(search)}`
      );

      setFoods(response.content);
    } catch (err) {
      setFormError(
        err instanceof Error
          ? err.message
          : 'Nu am putut căuta alimentele.'
      );
    } finally {
      setIsSearching(false);
    }
  }

  function openForm(mealType: MealType) {
    setSelectedMeal(mealType);
    setFoodSearch('');
    setFoods([]);
    setShowFavorites(false);
    setSelectedFood(null);
    setQuantityGrams('100');
    setFormError('');
    setFormVisible(true);
  }

  function closeForm() {
    if (isSaving) {
      return;
    }

    setFormVisible(false);
    setFormError('');
    setSelectedFood(null);
    setFoods([]);
  }

  async function toggleFavorite(food: Food) {
    if (!accessToken || favoriteBusyId !== null) {
      return;
    }

    setFavoriteBusyId(food.id);

    const isFavorite = favorites.some((item) => item.id === food.id);

    try {
      if (isFavorite) {
        await apiRequest<null>(`/api/favorites/${food.id}`, {
          method: 'DELETE',
          token: accessToken,
        });

        setFavorites((current) =>
          current.filter((item) => item.id !== food.id)
        );
      } else {
        const addedFood = await apiRequest<Food>(
          `/api/favorites/${food.id}`,
          {
            method: 'POST',
            token: accessToken,
          }
        );

        setFavorites((current) =>
          current.some((item) => item.id === addedFood.id)
            ? current
            : [addedFood, ...current]
        );
      }

      if (showFavorites && isFavorite) {
        setFoods((current) =>
          current.filter((item) => item.id !== food.id)
        );
      }
    } catch (err) {
      setFormError(
        err instanceof Error
          ? err.message
          : 'Nu am putut actualiza favoritele.'
      );
    } finally {
      setFavoriteBusyId(null);
    }
  }

  function openSaveMeal(meal: Meal) {
    setMealToSave(meal);
    setSavedMealName('');
    setSavedMealError('');
    setSaveMealVisible(true);
  }

  async function saveMeal() {
    if (!accessToken || !mealToSave) {
      return;
    }

    const name = savedMealName.trim();

    if (!name) {
      setSavedMealError('Introdu un nume pentru masa salvată.');
      return;
    }

    if (name.length > 100) {
      setSavedMealError('Numele poate avea maximum 100 de caractere.');
      return;
    }

    setIsSavingSavedMeal(true);
    setSavedMealError('');

    try {
      const created = await apiRequest<SavedMeal>('/api/saved-meals', {
        method: 'POST',
        token: accessToken,
        body: JSON.stringify({
          name,
          mealType: mealToSave.mealType,
          items: mealToSave.items.map((item) => ({
            foodId: item.foodId,
            quantityGrams: item.quantityGrams,
          })),
        }),
      });

      setSavedMeals((current) => [created, ...current]);
      setSaveMealVisible(false);
      setMealToSave(null);
      setSavedMealName('');
    } catch (err) {
      setSavedMealError(
        err instanceof Error
          ? err.message
          : 'Nu am putut salva masa.'
      );
    } finally {
      setIsSavingSavedMeal(false);
    }
  }

  async function addSavedMealToDiary(savedMeal: SavedMeal) {
    if (!accessToken || savedMealBusyId !== null) {
      return;
    }

    setSavedMealBusyId(savedMeal.id);

    try {
      const createdMeal = await apiRequest<Meal>(
        `/api/saved-meals/${savedMeal.id}/add-to-diary`,
        {
          method: 'POST',
          token: accessToken,
          body: JSON.stringify({
            mealDate: selectedDate,
            note: null,
          }),
        }
      );

      setMeals((current) => [...current, createdMeal]);
      setSavedMealsVisible(false);
    } catch (err) {
      setError(
        err instanceof Error
          ? err.message
          : 'Nu am putut adăuga masa în jurnal.'
      );
    } finally {
      setSavedMealBusyId(null);
    }
  }

  async function deleteSavedMeal(savedMeal: SavedMeal) {
    if (!accessToken || savedMealBusyId !== null) {
      return;
    }

    setSavedMealBusyId(savedMeal.id);

    try {
      await apiRequest<null>(`/api/saved-meals/${savedMeal.id}`, {
        method: 'DELETE',
        token: accessToken,
      });

      setSavedMeals((current) =>
        current.filter((item) => item.id !== savedMeal.id)
      );
    } catch (err) {
      setSavedMealError(
        err instanceof Error
          ? err.message
          : 'Nu am putut șterge masa salvată.'
      );
    } finally {
      setSavedMealBusyId(null);
    }
  }

  async function addFood() {
    if (!accessToken || !selectedFood) {
      setFormError('Selectează mai întâi un aliment.');
      return;
    }

    const quantity = Number(quantityGrams.replace(',', '.'));

    if (
      !quantityGrams.trim() ||
      !Number.isFinite(quantity) ||
      quantity <= 0 ||
      quantity > 10000
    ) {
      setFormError('Introdu o cantitate validă, între 0 și 10.000 g.');
      return;
    }

    setIsSaving(true);
    setFormError('');

    try {
      let meal = meals.find(
        (currentMeal) => currentMeal.mealType === selectedMeal
      );

      if (!meal) {
        meal = await apiRequest<Meal>('/api/meals', {
          method: 'POST',
          token: accessToken,
          body: JSON.stringify({
            mealType: selectedMeal,
            mealDate: selectedDate,
            note: null,
          }),
        });
      }

      const updatedMeal = await apiRequest<Meal>(
        `/api/meals/${meal.id}/items`,
        {
          method: 'POST',
          token: accessToken,
          body: JSON.stringify({
            foodId: selectedFood.id,
            quantityGrams: quantity,
          }),
        }
      );

      setMeals((currentMeals) => {
        const existingIndex = currentMeals.findIndex(
          (currentMeal) => currentMeal.id === updatedMeal.id
        );

        if (existingIndex === -1) {
          return [...currentMeals, updatedMeal];
        }

        return currentMeals.map((currentMeal) =>
          currentMeal.id === updatedMeal.id
            ? updatedMeal
            : currentMeal
        );
      });

      setFormVisible(false);
      setSelectedFood(null);
      setFoods([]);
      setFoodSearch('');
      setQuantityGrams('100');
    } catch (err) {
      setFormError(
        err instanceof Error
          ? err.message
          : 'Nu am putut adăuga alimentul.'
      );
    } finally {
      setIsSaving(false);
    }
  }

  async function removeFood(mealId: number, itemId: number) {
    if (!accessToken) {
      return;
    }

    try {
      await apiRequest<null>(
        `/api/meals/${mealId}/items/${itemId}`,
        {
          method: 'DELETE',
          token: accessToken,
        }
      );

      setMeals((currentMeals) =>
        currentMeals.map((meal) => {
          if (meal.id !== mealId) {
            return meal;
          }

          const remainingItems = meal.items.filter(
            (item) => item.id !== itemId
          );

          const totalCalories = remainingItems.reduce(
            (total, item) => total + item.calories,
            0
          );

          const totalProtein = remainingItems.reduce(
            (total, item) => total + item.protein,
            0
          );

          const totalCarbohydrates = remainingItems.reduce(
            (total, item) => total + item.carbohydrates,
            0
          );

          const totalFat = remainingItems.reduce(
            (total, item) => total + item.fat,
            0
          );

          return {
            ...meal,
            items: remainingItems,
            totalCalories,
            totalProtein,
            totalCarbohydrates,
            totalFat,
          };
        })
      );

      reloadRef.current += 1;
    } catch (err) {
      setError(
        err instanceof Error
          ? err.message
          : 'Nu am putut șterge alimentul.'
      );
    }
  }

  if (isLoading) {
    return (
      <SafeAreaView style={styles.centeredContainer}>
        <ActivityIndicator size="large" color={COLORS.primary} />
        <Text style={styles.loadingText}>Se încarcă jurnalul alimentar...</Text>
      </SafeAreaView>
    );
  }

  if (error) {
    return (
      <SafeAreaView style={styles.centeredContainer}>
        <Text style={styles.errorTitle}>Nu am putut încărca mesele</Text>
        <Text style={styles.errorText}>{error}</Text>

        <Pressable
          style={styles.retryButton}
          onPress={() => {
            setError(null);
            setIsLoading(true);
            reloadRef.current += 1;
          }}
        >
          <Text style={styles.retryButtonText}>Încearcă din nou</Text>
        </Pressable>
      </SafeAreaView>
    );
  }

  return (
    <SafeAreaView style={styles.safeArea} edges={['top']}>
      <ScrollView
        contentContainerStyle={styles.scrollContent}
        showsVerticalScrollIndicator={false}
      >
        <View style={styles.container}>
          <View style={styles.header}>
            <View>
              <Text style={styles.title}>Mesele tale</Text>
              <Text style={styles.subtitle}>
                Urmărește alimentația ta zilnică
              </Text>
            </View>

            <View style={styles.dateNavigation}>
              <Pressable
                style={styles.dateNavButton}
                onPress={() => changeDate(-1)}
                accessibilityRole="button"
                accessibilityLabel="Ziua precedentă"
              >
                <Text style={styles.dateNavArrow}>‹</Text>
              </Pressable>

              <View style={styles.dateBadge}>
                <Text style={styles.dateText}>
                  {formatSelectedDate(selectedDate)}
                </Text>
              </View>

              <Pressable
                style={[
                  styles.dateNavButton,
                  selectedDate === getTodayDate() &&
                    styles.dateNavButtonDisabled,
                ]}
                onPress={() => changeDate(1)}
                disabled={selectedDate === getTodayDate()}
                accessibilityRole="button"
                accessibilityLabel="Ziua următoare"
                accessibilityState={{
                  disabled: selectedDate === getTodayDate(),
                }}
              >
                <Text
                  style={[
                    styles.dateNavArrow,
                    selectedDate === getTodayDate() &&
                      styles.dateNavArrowDisabled,
                  ]}
                >
                  ›
                </Text>
              </Pressable>
            </View>
          </View>

          <View style={styles.calorieCard}>
            <Text style={styles.cardLabel}>TOTAL CONSUMAT</Text>

            <View style={styles.calorieNumbers}>
              <Text style={styles.calorieValue}>
                {formatNumber(consumedCalories)}
              </Text>
              <Text style={styles.calorieTarget}>
                / {formatNumber(targetCalories)} kcal
              </Text>
            </View>

            <View style={styles.progressBackground}>
              <View
                style={[
                  styles.progressFill,
                  { width: `${progress}%` },
                ]}
              />
            </View>

            <View style={styles.calorieFooter}>
              <Text
                style={[
                  styles.remainingText,
                  remainingCalories < 0 && styles.overTargetText,
                ]}
              >
                {remainingCalories >= 0
                  ? `${formatNumber(remainingCalories)} kcal rămase`
                  : `${formatNumber(Math.abs(remainingCalories))} kcal peste obiectiv`}
              </Text>

              <Text style={styles.percentageText}>
                {targetCalories > 0
                  ? `${formatMacro((consumedCalories / targetCalories) * 100)}%`
                  : '—'}
              </Text>
            </View>
          </View>

          <View style={styles.section}>
            <View style={styles.sectionHeading}>
              <Text style={styles.sectionTitle}>Jurnal alimentar</Text>

              <Pressable
                style={styles.savedMealsButton}
                onPress={() => setSavedMealsVisible(true)}
              >
                <Text style={styles.savedMealsButtonText}>
                  Mese salvate ({savedMeals.length})
                </Text>
              </Pressable>
            </View>

            {MEAL_TYPES.map((mealType) => {
              const meal = meals.find(
                (currentMeal) => currentMeal.mealType === mealType.type
              );

              const items = meal?.items ?? [];
              const mealCalories = meal?.totalCalories ?? 0;

              return (
                <View key={mealType.type} style={styles.mealCard}>
                  <View style={styles.mealHeader}>
                    <View style={styles.mealIcon}>
                      <Text style={styles.mealEmoji}>
                        {mealType.icon}
                      </Text>
                    </View>

                    <View style={styles.mealInfo}>
                      <Text style={styles.mealName}>
                        {mealType.name}
                      </Text>

                      <Text style={styles.mealDescription}>
                        {items.length > 0
                          ? `${items.length} ${items.length === 1 ? 'aliment' : 'alimente'}`
                          : 'Niciun aliment adăugat'}
                      </Text>
                    </View>

                    <Text style={styles.mealCalories}>
                      {mealCalories > 0
                        ? `${formatNumber(mealCalories)} kcal`
                        : '—'}
                    </Text>
                  </View>

                  {items.map((item) => (
                    <View key={item.id} style={styles.foodRow}>
                      <View style={styles.foodInfo}>
                        <Text style={styles.foodName}>
                          {item.foodName}
                        </Text>

                        <Text style={styles.foodDetails}>
                          {formatMacro(item.quantityGrams)} g · {formatNumber(item.calories)} kcal
                        </Text>

                        <Text style={styles.foodMacros}>
                          P: {formatMacro(item.protein)} g · C: {formatMacro(item.carbohydrates)} g · G: {formatMacro(item.fat)} g
                        </Text>
                      </View>

                      <Pressable
                        style={styles.deleteButton}
                        onPress={() => {
                          void removeFood(meal!.id, item.id);
                        }}
                        accessibilityLabel={`Șterge ${item.foodName}`}
                      >
                        <Text style={styles.deleteButtonText}>Șterge</Text>
                      </Pressable>
                    </View>
                  ))}

                  <Pressable
                    style={styles.addMealButton}
                    onPress={() => openForm(mealType.type)}
                  >
                    <Text style={styles.addMealButtonText}>
                      + Adaugă aliment
                    </Text>
                  </Pressable>

                  {items.length > 0 && (
                    <Pressable
                      style={styles.saveExistingMealButton}
                      onPress={() => openSaveMeal(meal!)}
                    >
                      <Text style={styles.saveExistingMealButtonText}>
                        ♡ Salvează această masă
                      </Text>
                    </Pressable>
                  )}
                </View>
              );
            })}
          </View>

          <View style={styles.notice}>
            <Text style={styles.noticeText}>
              Mesele și alimentele sunt salvate în baza de date. Valorile nutriționale sunt calculate automat pe baza cantității introduse.
            </Text>
          </View>
        </View>
      </ScrollView>

      <Modal
        visible={formVisible}
        transparent
        animationType="fade"
        onRequestClose={closeForm}
      >
        <View style={styles.modalOverlay}>
          <View style={styles.modalCard}>
            <ScrollView
              showsVerticalScrollIndicator={false}
              keyboardShouldPersistTaps="handled"
            >
              <Text style={styles.modalTitle}>
                Adaugă un aliment
              </Text>

              <Text style={styles.inputLabel}>Categoria mesei</Text>

              <View style={styles.mealOptions}>
                {MEAL_TYPES.map((mealType) => (
                  <Pressable
                    key={mealType.type}
                    onPress={() => setSelectedMeal(mealType.type)}
                    style={[
                      styles.mealOption,
                      selectedMeal === mealType.type &&
                        styles.mealOptionSelected,
                    ]}
                  >
                    <Text
                      style={[
                        styles.mealOptionText,
                        selectedMeal === mealType.type &&
                          styles.mealOptionTextSelected,
                      ]}
                    >
                      {mealType.name}
                    </Text>
                  </Pressable>
                ))}
              </View>

              <View style={styles.foodSearchHeading}>
                <Text style={styles.inputLabel}>Caută un aliment</Text>

                <Pressable
                  style={[
                    styles.favoritesToggle,
                    showFavorites && styles.favoritesToggleActive,
                  ]}
                  onPress={() => {
                    const nextShowFavorites = !showFavorites;
                    setShowFavorites(nextShowFavorites);
                    setSelectedFood(null);
                    setFormError('');
                    setFoods(nextShowFavorites ? favorites : []);
                    if (nextShowFavorites) {
                      setFoodSearch('');
                    }
                  }}
                >
                  <Text
                    style={[
                      styles.favoritesToggleText,
                      showFavorites && styles.favoritesToggleTextActive,
                    ]}
                  >
                    ★ Favorite ({favorites.length})
                  </Text>
                </Pressable>
              </View>

              <View style={styles.searchRow}>
                <TextInput
                  style={styles.searchInput}
                  placeholder="Ex: piept de pui"
                  placeholderTextColor={COLORS.secondary}
                  value={foodSearch}
                  onChangeText={(value) => {
                    setFoodSearch(value);
                    setSelectedFood(null);
                    setFoods([]);
                    setFormError('');
                  }}
                  onSubmitEditing={() => void searchFoods()}
                  returnKeyType="search"
                />

                <Pressable
                  style={styles.searchButton}
                  onPress={() => void searchFoods()}
                  disabled={isSearching}
                >
                  {isSearching ? (
                    <ActivityIndicator color="#FFFFFF" />
                  ) : (
                    <Text style={styles.searchButtonText}>Caută</Text>
                  )}
                </Pressable>
              </View>

              {showFavorites && favorites.length === 0 && (
                <Text style={styles.noResults}>
                  Nu ai încă alimente favorite. Apasă steaua de lângă un aliment pentru a-l salva.
                </Text>
              )}

              {foods.length > 0 && (
                <View style={styles.foodResults}>
                  {foods.map((food) => (
                    <Pressable
                      key={food.id}
                      style={[
                        styles.foodResult,
                        selectedFood?.id === food.id &&
                          styles.foodResultSelected,
                      ]}
                      onPress={() => {
                        setSelectedFood(food);
                        setFormError('');
                      }}
                    >
                      <View style={styles.foodResultInfo}>
                        <Text style={styles.foodResultName}>
                          {food.name}
                        </Text>
                        <Text style={styles.foodResultDetails}>
                          {formatNumber(food.calories)} kcal · P {formatMacro(food.protein)} g · C {formatMacro(food.carbohydrates)} g · G {formatMacro(food.fat)} g / 100 g
                        </Text>
                      </View>

                      <Pressable
                        style={styles.favoriteStarButton}
                        onPress={() => void toggleFavorite(food)}
                        disabled={favoriteBusyId === food.id}
                        accessibilityRole="button"
                        accessibilityLabel={
                          favorites.some((item) => item.id === food.id)
                            ? `Elimină ${food.name} din favorite`
                            : `Adaugă ${food.name} la favorite`
                        }
                      >
                        <Text style={styles.favoriteStar}>
                          {favorites.some((item) => item.id === food.id)
                            ? '★'
                            : '☆'}
                        </Text>
                      </Pressable>

                      {selectedFood?.id === food.id && (
                        <Text style={styles.selectedCheck}>✓</Text>
                      )}
                    </Pressable>
                  ))}
                </View>
              )}

              {!showFavorites &&
                !isSearching &&
                foodSearch.trim().length >= 2 &&
                foods.length === 0 &&
                !formError && (
                  <Text style={styles.noResults}>
                    Nu am găsit alimente. Încearcă alt termen.
                  </Text>
                )}

              {selectedFood && (
                <View style={styles.selectedFoodCard}>
                  <Text style={styles.selectedFoodLabel}>
                    Aliment selectat
                  </Text>
                  <Text style={styles.selectedFoodName}>
                    {selectedFood.name}
                  </Text>
                </View>
              )}

              <Text style={styles.inputLabel}>Cantitate (grame)</Text>

              <TextInput
                style={styles.input}
                placeholder="Ex: 150"
                placeholderTextColor={COLORS.secondary}
                value={quantityGrams}
                onChangeText={setQuantityGrams}
                keyboardType="decimal-pad"
              />

              {selectedFood && (
                <Text style={styles.calculatedCalories}>
                  Calorii estimate:{' '}
                  {formatNumber(
                    (selectedFood.calories *
                      Number(quantityGrams.replace(',', '.'))) /
                      100 || 0
                  )}{' '}
                  kcal
                </Text>
              )}

              {formError ? (
                <Text style={styles.errorText}>{formError}</Text>
              ) : null}

              <Pressable
                style={[
                  styles.saveButton,
                  (!selectedFood || isSaving) && styles.disabledButton,
                ]}
                onPress={() => void addFood()}
                disabled={!selectedFood || isSaving}
              >
                {isSaving ? (
                  <ActivityIndicator color="#FFFFFF" />
                ) : (
                  <Text style={styles.saveButtonText}>
                    Salvează alimentul
                  </Text>
                )}
              </Pressable>

              <Pressable
                style={styles.cancelButton}
                onPress={closeForm}
                disabled={isSaving}
              >
                <Text style={styles.cancelButtonText}>Anulează</Text>
              </Pressable>
            </ScrollView>
          </View>
        </View>
      </Modal>

      <Modal
        visible={saveMealVisible}
        transparent
        animationType="fade"
        onRequestClose={() => {
          if (!isSavingSavedMeal) {
            setSaveMealVisible(false);
          }
        }}
      >
        <View style={styles.modalOverlay}>
          <View style={styles.modalCard}>
            <Text style={styles.modalTitle}>Salvează masa</Text>

            <Text style={styles.inputLabel}>Numele mesei</Text>

            <TextInput
              style={styles.input}
              placeholder="Ex: Mic dejun proteic"
              placeholderTextColor={COLORS.secondary}
              value={savedMealName}
              onChangeText={setSavedMealName}
              maxLength={100}
            />

            {mealToSave && (
              <Text style={styles.savedMealDescription}>
                {mealToSave.items.length} alimente · {formatNumber(mealToSave.totalCalories)} kcal
              </Text>
            )}

            {savedMealError ? (
              <Text style={styles.errorText}>{savedMealError}</Text>
            ) : null}

            <Pressable
              style={[
                styles.saveButton,
                isSavingSavedMeal && styles.disabledButton,
              ]}
              onPress={() => void saveMeal()}
              disabled={isSavingSavedMeal}
            >
              {isSavingSavedMeal ? (
                <ActivityIndicator color="#FFFFFF" />
              ) : (
                <Text style={styles.saveButtonText}>Salvează</Text>
              )}
            </Pressable>

            <Pressable
              style={styles.cancelButton}
              onPress={() => {
                if (!isSavingSavedMeal) {
                  setSaveMealVisible(false);
                }
              }}
              disabled={isSavingSavedMeal}
            >
              <Text style={styles.cancelButtonText}>Anulează</Text>
            </Pressable>
          </View>
        </View>
      </Modal>

      <Modal
        visible={savedMealsVisible}
        transparent
        animationType="fade"
        onRequestClose={() => setSavedMealsVisible(false)}
      >
        <View style={styles.modalOverlay}>
          <View style={styles.modalCard}>
            <Text style={styles.modalTitle}>Mese salvate</Text>

            <ScrollView
              style={styles.savedMealsList}
              showsVerticalScrollIndicator={false}
            >
              {savedMeals.length === 0 ? (
                <Text style={styles.noResults}>
                  Nu ai încă mese salvate. Poți salva o masă din jurnal după ce adaugi alimente.
                </Text>
              ) : (
                savedMeals.map((savedMeal) => {
                  const mealLabel =
                    MEAL_TYPES.find(
                      (item) => item.type === savedMeal.mealType
                    )?.name ?? savedMeal.mealType;

                  return (
                    <View key={savedMeal.id} style={styles.savedMealCard}>
                      <Text style={styles.savedMealName}>
                        {savedMeal.name}
                      </Text>

                      <Text style={styles.savedMealDetails}>
                        {mealLabel} · {savedMeal.items.length} alimente
                      </Text>

                      <Text style={styles.savedMealCalories}>
                        {formatNumber(savedMeal.totalCalories)} kcal
                      </Text>

                      <Text style={styles.savedMealMacros}>
                        P: {formatMacro(savedMeal.totalProtein)} g · C: {formatMacro(savedMeal.totalCarbohydrates)} g · G: {formatMacro(savedMeal.totalFat)} g
                      </Text>

                      <View style={styles.savedMealActions}>
                        <Pressable
                          style={styles.useSavedMealButton}
                          onPress={() => void addSavedMealToDiary(savedMeal)}
                          disabled={savedMealBusyId !== null}
                        >
                          {savedMealBusyId === savedMeal.id ? (
                            <ActivityIndicator color="#FFFFFF" />
                          ) : (
                            <Text style={styles.useSavedMealButtonText}>
                              Adaugă în jurnal
                            </Text>
                          )}
                        </Pressable>

                        <Pressable
                          style={styles.deleteSavedMealButton}
                          onPress={() => void deleteSavedMeal(savedMeal)}
                          disabled={savedMealBusyId !== null}
                        >
                          <Text style={styles.deleteSavedMealButtonText}>
                            Șterge
                          </Text>
                        </Pressable>
                      </View>
                    </View>
                  );
                })
              )}
            </ScrollView>

            {savedMealError ? (
              <Text style={styles.errorText}>{savedMealError}</Text>
            ) : null}

            <Pressable
              style={styles.cancelButton}
              onPress={() => {
                setSavedMealsVisible(false);
                setSavedMealError('');
              }}
            >
              <Text style={styles.cancelButtonText}>Închide</Text>
            </Pressable>
          </View>
        </View>
      </Modal>
    </SafeAreaView>
  );
}

const styles = StyleSheet.create({
  safeArea: {
    flex: 1,
    backgroundColor: COLORS.background,
  },
  centeredContainer: {
    flex: 1,
    backgroundColor: COLORS.background,
    justifyContent: 'center',
    alignItems: 'center',
    padding: 24,
    gap: 12,
  },
  loadingText: {
    fontSize: 14,
    color: COLORS.secondary,
  },
  errorTitle: {
    fontSize: 20,
    fontWeight: '700',
    color: COLORS.text,
    textAlign: 'center',
  },
  errorText: {
    color: '#D14343',
    fontSize: 13,
    textAlign: 'center',
  },
  retryButton: {
    backgroundColor: COLORS.primary,
    paddingHorizontal: 24,
    paddingVertical: 13,
    borderRadius: 12,
    marginTop: 8,
  },
  retryButtonText: {
    color: '#FFFFFF',
    fontWeight: '700',
  },
  scrollContent: {
    flexGrow: 1,
    paddingBottom: 24,
  },
  container: {
    width: '100%',
    maxWidth: 720,
    alignSelf: 'center',
    paddingHorizontal: 20,
    paddingTop: 16,
    gap: 24,
  },
  header: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
  },
  title: {
    fontSize: 28,
    fontWeight: '800',
    color: COLORS.text,
  },
  subtitle: {
    fontSize: 14,
    color: COLORS.secondary,
    marginTop: 4,
  },
  dateNavigation: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 6,
  },
  dateNavButton: {
    width: 32,
    height: 36,
    borderRadius: 10,
    backgroundColor: '#DDF3E8',
    alignItems: 'center',
    justifyContent: 'center',
  },
  dateNavButtonDisabled: {
    backgroundColor: '#EEF1EF',
  },
  dateNavArrow: {
    color: COLORS.primary,
    fontSize: 27,
    lineHeight: 30,
    fontWeight: '600',
  },
  dateNavArrowDisabled: {
    color: '#B8C0BB',
  },
  dateBadge: {
    backgroundColor: '#DDF3E8',
    paddingHorizontal: 12,
    paddingVertical: 8,
    borderRadius: 20,
  },
  dateText: {
    color: COLORS.primary,
    fontSize: 13,
    fontWeight: '600',
  },
  calorieCard: {
    backgroundColor: COLORS.card,
    padding: 22,
    borderRadius: 20,
    borderWidth: 1,
    borderColor: COLORS.border,
  },
  cardLabel: {
    fontSize: 12,
    fontWeight: '700',
    letterSpacing: 1,
    color: COLORS.secondary,
  },
  calorieNumbers: {
    flexDirection: 'row',
    alignItems: 'baseline',
    marginTop: 12,
    marginBottom: 18,
    flexWrap: 'wrap',
  },
  calorieValue: {
    fontSize: 38,
    fontWeight: '800',
    color: COLORS.text,
  },
  calorieTarget: {
    fontSize: 16,
    color: COLORS.secondary,
    marginLeft: 8,
  },
  progressBackground: {
    height: 12,
    backgroundColor: '#E8F0EB',
    borderRadius: 10,
    overflow: 'hidden',
  },
  progressFill: {
    height: '100%',
    backgroundColor: COLORS.primary,
    borderRadius: 10,
  },
  calorieFooter: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    marginTop: 12,
    gap: 8,
  },
  remainingText: {
    color: COLORS.primary,
    fontSize: 14,
    fontWeight: '600',
    flexShrink: 1,
  },
  overTargetText: {
    color: '#D14343',
  },
  percentageText: {
    color: COLORS.secondary,
    fontSize: 14,
    fontWeight: '600',
  },
  section: {
    gap: 14,
  },
  sectionHeading: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
    flexWrap: 'wrap',
    gap: 10,
  },
  savedMealsButton: {
    backgroundColor: '#DDF3E8',
    paddingHorizontal: 12,
    paddingVertical: 9,
    borderRadius: 10,
  },
  savedMealsButtonText: {
    color: COLORS.primary,
    fontSize: 12,
    fontWeight: '700',
  },
  sectionTitle: {
    fontSize: 19,
    fontWeight: '700',
    color: COLORS.text,
  },
  mealCard: {
    backgroundColor: COLORS.card,
    borderRadius: 16,
    padding: 14,
    borderWidth: 1,
    borderColor: COLORS.border,
    gap: 12,
  },
  mealHeader: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 12,
  },
  mealIcon: {
    width: 44,
    height: 44,
    borderRadius: 13,
    backgroundColor: COLORS.background,
    alignItems: 'center',
    justifyContent: 'center',
  },
  mealEmoji: {
    fontSize: 21,
  },
  mealInfo: {
    flex: 1,
    gap: 4,
  },
  mealName: {
    fontSize: 15,
    fontWeight: '700',
    color: COLORS.text,
  },
  mealDescription: {
    fontSize: 12,
    color: COLORS.secondary,
  },
  mealCalories: {
    fontSize: 13,
    fontWeight: '700',
    color: COLORS.text,
  },
  foodRow: {
    flexDirection: 'row',
    alignItems: 'center',
    borderTopWidth: 1,
    borderTopColor: COLORS.border,
    paddingTop: 12,
    gap: 10,
  },
  foodInfo: {
    flex: 1,
    gap: 4,
  },
  foodName: {
    fontSize: 14,
    fontWeight: '600',
    color: COLORS.text,
  },
  foodDetails: {
    fontSize: 12,
    color: COLORS.secondary,
  },
  foodMacros: {
    fontSize: 11,
    color: COLORS.secondary,
  },
  deleteButton: {
    paddingHorizontal: 10,
    paddingVertical: 8,
    borderRadius: 9,
    backgroundColor: '#FCECEC',
  },
  deleteButtonText: {
    fontSize: 11,
    fontWeight: '700',
    color: '#C14343',
  },
  addMealButton: {
    borderTopWidth: 1,
    borderTopColor: COLORS.border,
    paddingTop: 12,
    alignItems: 'center',
  },
  addMealButtonText: {
    color: COLORS.primary,
    fontSize: 13,
    fontWeight: '700',
  },
  saveExistingMealButton: {
    alignItems: 'center',
    paddingTop: 2,
  },
  saveExistingMealButtonText: {
    color: COLORS.secondary,
    fontSize: 12,
    fontWeight: '600',
  },
  notice: {
    backgroundColor: '#EAF5EF',
    padding: 14,
    borderRadius: 12,
  },
  noticeText: {
    fontSize: 12,
    lineHeight: 18,
    color: '#397456',
  },
  modalOverlay: {
    flex: 1,
    backgroundColor: 'rgba(0, 0, 0, 0.45)',
    justifyContent: 'center',
    alignItems: 'center',
    padding: 20,
  },
  modalCard: {
    width: '100%',
    maxWidth: 440,
    maxHeight: '90%',
    backgroundColor: COLORS.card,
    borderRadius: 20,
    padding: 22,
  },
  modalTitle: {
    fontSize: 22,
    fontWeight: '800',
    color: COLORS.text,
    marginBottom: 18,
  },
  inputLabel: {
    fontSize: 13,
    fontWeight: '700',
    color: COLORS.text,
    marginTop: 14,
    marginBottom: 8,
  },
  input: {
    backgroundColor: COLORS.background,
    borderWidth: 1,
    borderColor: COLORS.border,
    borderRadius: 10,
    paddingHorizontal: 12,
    paddingVertical: 12,
    fontSize: 15,
    color: COLORS.text,
  },
  foodSearchHeading: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
    flexWrap: 'wrap',
    gap: 8,
  },
  favoritesToggle: {
    borderWidth: 1,
    borderColor: COLORS.border,
    borderRadius: 10,
    paddingHorizontal: 10,
    paddingVertical: 7,
  },
  favoritesToggleActive: {
    backgroundColor: '#DDF3E8',
    borderColor: COLORS.primary,
  },
  favoritesToggleText: {
    color: COLORS.secondary,
    fontSize: 12,
    fontWeight: '700',
  },
  favoritesToggleTextActive: {
    color: COLORS.primary,
  },
  searchRow: {
    flexDirection: 'row',
    gap: 8,
  },
  searchInput: {
    flex: 1,
    minWidth: 0,
    backgroundColor: COLORS.background,
    borderWidth: 1,
    borderColor: COLORS.border,
    borderRadius: 10,
    paddingHorizontal: 12,
    paddingVertical: 12,
    fontSize: 14,
    color: COLORS.text,
  },
  searchButton: {
    backgroundColor: COLORS.primary,
    borderRadius: 10,
    paddingHorizontal: 16,
    justifyContent: 'center',
    alignItems: 'center',
    minWidth: 75,
  },
  searchButtonText: {
    color: '#FFFFFF',
    fontSize: 13,
    fontWeight: '700',
  },
  foodResults: {
    marginTop: 10,
    borderWidth: 1,
    borderColor: COLORS.border,
    borderRadius: 10,
    overflow: 'hidden',
  },
  foodResult: {
    flexDirection: 'row',
    alignItems: 'center',
    padding: 12,
    borderBottomWidth: 1,
    borderBottomColor: COLORS.border,
    gap: 8,
  },
  foodResultSelected: {
    backgroundColor: '#EAF5EF',
  },
  foodResultInfo: {
    flex: 1,
    gap: 5,
  },
  foodResultName: {
    fontSize: 13,
    fontWeight: '700',
    color: COLORS.text,
  },
  foodResultDetails: {
    fontSize: 11,
    lineHeight: 16,
    color: COLORS.secondary,
  },
  selectedCheck: {
    color: COLORS.primary,
    fontSize: 20,
    fontWeight: '800',
  },
  favoriteStarButton: {
    paddingHorizontal: 5,
    paddingVertical: 4,
  },
  favoriteStar: {
    color: '#D99A20',
    fontSize: 23,
    fontWeight: '700',
  },
  noResults: {
    fontSize: 12,
    color: COLORS.secondary,
    marginTop: 10,
  },
  selectedFoodCard: {
    backgroundColor: '#EAF5EF',
    borderRadius: 10,
    padding: 12,
    marginTop: 12,
    gap: 4,
  },
  selectedFoodLabel: {
    color: '#397456',
    fontSize: 11,
    fontWeight: '600',
  },
  selectedFoodName: {
    color: COLORS.primary,
    fontSize: 14,
    fontWeight: '700',
  },
  calculatedCalories: {
    fontSize: 12,
    color: COLORS.primary,
    fontWeight: '600',
    marginTop: 8,
  },
  mealOptions: {
    flexDirection: 'row',
    flexWrap: 'wrap',
    gap: 8,
  },
  mealOption: {
    borderWidth: 1,
    borderColor: COLORS.border,
    borderRadius: 10,
    paddingHorizontal: 11,
    paddingVertical: 9,
  },
  mealOptionSelected: {
    backgroundColor: '#DDF3E8',
    borderColor: COLORS.primary,
  },
  mealOptionText: {
    fontSize: 12,
    color: COLORS.secondary,
    fontWeight: '600',
  },
  mealOptionTextSelected: {
    color: COLORS.primary,
  },
  saveButton: {
    backgroundColor: COLORS.primary,
    borderRadius: 12,
    padding: 14,
    alignItems: 'center',
    marginTop: 18,
    minHeight: 48,
    justifyContent: 'center',
  },
  disabledButton: {
    opacity: 0.5,
  },
  saveButtonText: {
    color: '#FFFFFF',
    fontSize: 14,
    fontWeight: '700',
  },
  cancelButton: {
    padding: 12,
    alignItems: 'center',
  },
  cancelButtonText: {
    color: COLORS.secondary,
    fontSize: 14,
    fontWeight: '600',
  },
  savedMealsList: {
    maxHeight: 420,
  },
  savedMealCard: {
    backgroundColor: COLORS.background,
    borderWidth: 1,
    borderColor: COLORS.border,
    borderRadius: 12,
    padding: 13,
    marginBottom: 10,
    gap: 5,
  },
  savedMealName: {
    color: COLORS.text,
    fontSize: 15,
    fontWeight: '700',
  },
  savedMealDescription: {
    color: COLORS.secondary,
    fontSize: 12,
    marginTop: 8,
  },
  savedMealDetails: {
    color: COLORS.secondary,
    fontSize: 12,
  },
  savedMealCalories: {
    color: COLORS.primary,
    fontSize: 13,
    fontWeight: '700',
  },
  savedMealMacros: {
    color: COLORS.secondary,
    fontSize: 11,
  },
  savedMealActions: {
    flexDirection: 'row',
    gap: 8,
    marginTop: 8,
  },
  useSavedMealButton: {
    flex: 1,
    minHeight: 40,
    backgroundColor: COLORS.primary,
    borderRadius: 9,
    alignItems: 'center',
    justifyContent: 'center',
    paddingHorizontal: 8,
  },
  useSavedMealButtonText: {
    color: '#FFFFFF',
    fontSize: 12,
    fontWeight: '700',
  },
  deleteSavedMealButton: {
    backgroundColor: '#FCECEC',
    borderRadius: 9,
    paddingHorizontal: 12,
    justifyContent: 'center',
  },
  deleteSavedMealButtonText: {
    color: '#C14343',
    fontSize: 12,
    fontWeight: '700',
  },
});
