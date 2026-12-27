
import { useCallback, useRef, useState } from 'react';
import { useFocusEffect } from 'expo-router';
import {
  ActivityIndicator,
  Pressable,
  ScrollView,
  StyleSheet,
  Text,
  View,
} from 'react-native';
import { SafeAreaView } from 'react-native-safe-area-context';

import { apiRequest } from '@/api/client';
import { useAuth } from '@/contexts/AuthContext';

const COLORS = {
  background: '#F6F8F7',
  card: '#FFFFFF',
  primary: '#16A36A',
  text: '#202923',
  secondary: '#77817B',
  border: '#E8EDE9',
  protein: '#4388D6',
  carbs: '#D69B32',
  fats: '#9B70D5',
};

type NutritionSummary = {
  date: string;
  consumedCalories: number;
  targetCalories: number;
  remainingCalories: number;
  caloriesProgressPercent: number;
  consumedProtein: number;
  targetProtein: number;
  remainingProtein: number;
  proteinProgressPercent: number;
  consumedCarbohydrates: number;
  targetCarbohydrates: number;
  remainingCarbohydrates: number;
  carbohydratesProgressPercent: number;
  consumedFat: number;
  targetFat: number;
  remainingFat: number;
  fatProgressPercent: number;
};

type Meal = {
  id: number;
  mealType: 'BREAKFAST' | 'LUNCH' | 'DINNER' | 'SNACK';
  items: unknown[];
  totalCalories: number;
};

const MEAL_TYPES = [
  { type: 'BREAKFAST', name: 'Mic dejun', icon: '☀️' },
  { type: 'LUNCH', name: 'Prânz', icon: '🍽️' },
  { type: 'DINNER', name: 'Cină', icon: '🌙' },
  { type: 'SNACK', name: 'Gustări', icon: '🍎' },
] as const;

function getTodayDate() {
  const today = new Date();
  const year = today.getFullYear();
  const month = String(today.getMonth() + 1).padStart(2, '0');
  const day = String(today.getDate()).padStart(2, '0');

  return `${year}-${month}-${day}`;
}

function formatNumber(value: number) {
  return Math.round(value).toLocaleString('ro-RO');
}

function formatMacro(value: number) {
  return Number(value.toFixed(1)).toLocaleString('ro-RO');
}

function getProgress(value: number) {
  return Math.min(Math.max(value, 0), 100);
}

export default function HomeScreen() {
  const { session } = useAuth();

  const [summary, setSummary] = useState<NutritionSummary | null>(null);
  const [meals, setMeals] = useState<Meal[]>([]);
  const [isLoading, setIsLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const isFocusedRef = useRef(false);

  const accessToken = session?.accessToken;

  const fetchDashboard = useCallback(async (showLoading = false) => {
    if (!accessToken) {
      return;
    }

    if (showLoading) {
      setIsLoading(true);
    }

    try {
      const date = getTodayDate();

      const [summaryResponse, mealsResponse] = await Promise.all([
        apiRequest<NutritionSummary>(
          `/api/nutrition/summary?date=${date}`,
          { token: accessToken }
        ),
        apiRequest<Meal[]>(
          `/api/meals?date=${date}`,
          { token: accessToken }
        ),
      ]);

      if (!isFocusedRef.current) {
        return;
      }

      setSummary(summaryResponse);
      setMeals(mealsResponse);
      setError(null);
    } catch (err) {
      if (!isFocusedRef.current) {
        return;
      }

      setError(
        err instanceof Error
          ? err.message
          : 'Nu am putut încărca datele dashboard-ului.'
      );
    } finally {
      if (isFocusedRef.current) {
        setIsLoading(false);
      }
    }
  }, [accessToken]);

  useFocusEffect(
    useCallback(() => {
      isFocusedRef.current = true;

      void fetchDashboard();

      return () => {
        isFocusedRef.current = false;
      };
    }, [fetchDashboard])
  );

  if (isLoading) {
    return (
      <SafeAreaView style={styles.centeredContainer}>
        <ActivityIndicator size="large" color={COLORS.primary} />
        <Text style={styles.loadingText}>Se încarcă datele...</Text>
      </SafeAreaView>
    );
  }

  if (error || !summary) {
    return (
      <SafeAreaView style={styles.centeredContainer}>
        <Text style={styles.errorTitle}>Nu am putut încărca datele</Text>
        <Text style={styles.errorText}>
          {error ?? 'Sumarul nutrițional nu este disponibil.'}
        </Text>

        <Pressable
          style={styles.retryButton}
          onPress={() => {
            setError(null);
            void fetchDashboard(true);
          }}
        >
          <Text style={styles.retryButtonText}>Încearcă din nou</Text>
        </Pressable>
      </SafeAreaView>
    );
  }

  const remainingCalories = summary.remainingCalories;
  const calorieProgress = getProgress(summary.caloriesProgressPercent);

  return (
    <SafeAreaView style={styles.safeArea} edges={['top']}>
      <ScrollView
        contentContainerStyle={styles.scrollContent}
        showsVerticalScrollIndicator={false}
      >
        <View style={styles.container}>
          {/* Header */}
          <View style={styles.header}>
            <View>
              <Text style={styles.logo}>NutriTrack</Text>
              <Text style={styles.subtitle}>
                Rezumatul alimentației tale
              </Text>
            </View>

            <View style={styles.profileIcon}>
              <Text style={styles.profileIconText}>
                {session?.email?.charAt(0).toUpperCase() ?? 'U'}
              </Text>
            </View>
          </View>

          {/* Calories */}
          <View style={styles.calorieCard}>
            <Text style={styles.cardLabel}>CALORII CONSUMATE</Text>

            <View style={styles.calorieNumbers}>
              <Text style={styles.calorieValue}>
                {formatNumber(summary.consumedCalories)}
              </Text>
              <Text style={styles.calorieTarget}>
                / {formatNumber(summary.targetCalories)} kcal
              </Text>
            </View>

            <View style={styles.progressBackground}>
              <View
                style={[
                  styles.progressFill,
                  { width: `${calorieProgress}%` },
                ]}
              />
            </View>

            <View style={styles.calorieFooter}>
              <Text style={styles.remainingText}>
                {remainingCalories >= 0
                  ? `${formatNumber(remainingCalories)} kcal rămase`
                  : `${formatNumber(Math.abs(remainingCalories))} kcal peste obiectiv`}
              </Text>
              <Text style={styles.percentageText}>
                {formatMacro(summary.caloriesProgressPercent)}%
              </Text>
            </View>
          </View>

          {/* Macronutrients */}
          <View style={styles.section}>
            <Text style={styles.sectionTitle}>Macronutrienți</Text>

            <View style={styles.macroContainer}>
              <View style={styles.macroCard}>
                <View
                  style={[
                    styles.macroDot,
                    { backgroundColor: COLORS.protein },
                  ]}
                />
                <Text style={styles.macroLabel}>Proteine</Text>
                <Text style={styles.macroValue}>
                  {formatMacro(summary.consumedProtein)} g
                </Text>
                <Text style={styles.macroTarget}>
                  / {formatMacro(summary.targetProtein)} g
                </Text>
              </View>

              <View style={styles.macroCard}>
                <View
                  style={[
                    styles.macroDot,
                    { backgroundColor: COLORS.carbs },
                  ]}
                />
                <Text style={styles.macroLabel}>Carbohidrați</Text>
                <Text style={styles.macroValue}>
                  {formatMacro(summary.consumedCarbohydrates)} g
                </Text>
                <Text style={styles.macroTarget}>
                  / {formatMacro(summary.targetCarbohydrates)} g
                </Text>
              </View>

              <View style={styles.macroCard}>
                <View
                  style={[
                    styles.macroDot,
                    { backgroundColor: COLORS.fats },
                  ]}
                />
                <Text style={styles.macroLabel}>Grăsimi</Text>
                <Text style={styles.macroValue}>
                  {formatMacro(summary.consumedFat)} g
                </Text>
                <Text style={styles.macroTarget}>
                  / {formatMacro(summary.targetFat)} g
                </Text>
              </View>
            </View>
          </View>

          {/* Meals */}
          <View style={styles.section}>
            <View style={styles.mealsHeader}>
              <Text style={styles.sectionTitle}>Mesele de astăzi</Text>
              <Text style={styles.dateText}>Astăzi</Text>
            </View>

            {MEAL_TYPES.map((mealType) => {
              const matchingMeals = meals.filter(
                (meal) => meal.mealType === mealType.type
              );

              const itemCount = matchingMeals.reduce(
                (total, meal) => total + meal.items.length,
                0
              );

              const totalCalories = matchingMeals.reduce(
                (total, meal) => total + meal.totalCalories,
                0
              );

              return (
                <View key={mealType.type} style={styles.mealCard}>
                  <View style={styles.mealIcon}>
                    <Text style={styles.mealEmoji}>{mealType.icon}</Text>
                  </View>

                  <View style={styles.mealInfo}>
                    <Text style={styles.mealName}>{mealType.name}</Text>
                    <Text style={styles.mealDescription}>
                      {itemCount === 0
                        ? 'Niciun aliment înregistrat'
                        : `${itemCount} ${itemCount === 1 ? 'aliment înregistrat' : 'alimente înregistrate'}`}
                    </Text>
                  </View>

                  <Text style={styles.mealCalories}>
                    {itemCount > 0
                      ? `${formatNumber(totalCalories)} kcal`
                      : '—'}
                  </Text>
                </View>
              );
            })}
          </View>
        </View>
      </ScrollView>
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
    fontSize: 14,
    color: COLORS.secondary,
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
  logo: {
    fontSize: 28,
    fontWeight: '800',
    color: COLORS.primary,
  },
  subtitle: {
    fontSize: 14,
    color: COLORS.secondary,
    marginTop: 4,
  },
  profileIcon: {
    width: 44,
    height: 44,
    borderRadius: 22,
    backgroundColor: '#DDF3E8',
    alignItems: 'center',
    justifyContent: 'center',
  },
  profileIconText: {
    fontSize: 18,
    fontWeight: '700',
    color: COLORS.primary,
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
  },
  remainingText: {
    color: COLORS.primary,
    fontSize: 14,
    fontWeight: '600',
  },
  percentageText: {
    color: COLORS.secondary,
    fontSize: 14,
    fontWeight: '600',
  },
  section: {
    gap: 14,
  },
  sectionTitle: {
    fontSize: 19,
    fontWeight: '700',
    color: COLORS.text,
  },
  macroContainer: {
    flexDirection: 'row',
    gap: 10,
  },
  macroCard: {
    flex: 1,
    minWidth: 0,
    backgroundColor: COLORS.card,
    borderRadius: 16,
    padding: 12,
    borderWidth: 1,
    borderColor: COLORS.border,
    gap: 6,
  },
  macroDot: {
    width: 9,
    height: 9,
    borderRadius: 5,
  },
  macroLabel: {
    fontSize: 11,
    color: COLORS.secondary,
  },
  macroValue: {
    fontSize: 20,
    fontWeight: '700',
    color: COLORS.text,
  },
  macroTarget: {
    fontSize: 12,
    color: COLORS.secondary,
  },
  mealsHeader: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'center',
  },
  dateText: {
    color: COLORS.primary,
    fontWeight: '600',
    fontSize: 13,
  },
  mealCard: {
    flexDirection: 'row',
    alignItems: 'center',
    backgroundColor: COLORS.card,
    borderRadius: 16,
    padding: 14,
    borderWidth: 1,
    borderColor: COLORS.border,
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
});
