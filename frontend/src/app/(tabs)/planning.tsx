import { useCallback, useEffect, useState } from 'react';
import {
  ActivityIndicator,
  Alert,
  Pressable,
  ScrollView,
  StyleSheet,
  Text,
  View,
} from 'react-native';
import { SafeAreaView } from 'react-native-safe-area-context';

import { apiRequest } from '@/api/client';
import { useAuth } from '@/contexts/AuthContext';

type SavedMeal = {
  id: number;
  name: string;
  mealType: string;
  totalCalories: number;
  totalProtein: number;
  totalCarbohydrates: number;
  totalFat: number;
};

type MealPlan = {
  id: number;
  plannedDate: string;
  createdAt: string;
  consumedAt: string | null;
  diaryMealId: number | null;
  savedMeal: SavedMeal | null;
};

const today = () => {
  const date = new Date();
  const year = date.getFullYear();
  const month = String(date.getMonth() + 1).padStart(2, '0');
  const day = String(date.getDate()).padStart(2, '0');
  return `${year}-${month}-${day}`;
};

const shiftDate = (value: string, days: number) => {
  const date = new Date(`${value}T12:00:00`);
  date.setDate(date.getDate() + days);

  const year = date.getFullYear();
  const month = String(date.getMonth() + 1).padStart(2, '0');
  const day = String(date.getDate()).padStart(2, '0');

  return `${year}-${month}-${day}`;
};

const formatDate = (value: string) =>
  new Date(`${value}T12:00:00`).toLocaleDateString('ro-RO', {
    weekday: 'long',
    day: 'numeric',
    month: 'long',
    year: 'numeric',
  });

const mealTypeLabel = (value: string) => {
  const labels: Record<string, string> = {
    BREAKFAST: 'Mic dejun',
    LUNCH: 'Prânz',
    DINNER: 'Cină',
    SNACK: 'Gustare',
  };
  return labels[value] ?? value;
};

export default function PlanningScreen() {
  const { session } = useAuth();
  const token = session?.accessToken;

  const [selectedDate, setSelectedDate] = useState(today());
  const [plans, setPlans] = useState<MealPlan[]>([]);
  const [savedMeals, setSavedMeals] = useState<SavedMeal[]>([]);
  const [loading, setLoading] = useState(true);
  const [savingId, setSavingId] = useState<number | null>(null);
  const [error, setError] = useState<string | null>(null);

  const loadData = useCallback(async () => {
    if (!token) {
      setLoading(false);
      return;
    }

    setLoading(true);
    setError(null);

    try {
      const [plansResponse, mealsResponse] = await Promise.all([
        apiRequest<MealPlan[]>(
          `/api/meal-plans?startDate=${selectedDate}&endDate=${selectedDate}`,
          { token },
        ),
        apiRequest<SavedMeal[]>('/api/saved-meals', { token }),
      ]);

      setPlans(
        Array.isArray(plansResponse)
          ? plansResponse.filter(
              (plan): plan is MealPlan =>
                plan !== null &&
                typeof plan === 'object' &&
                typeof plan.id === 'number',
            )
          : [],
      );

      setSavedMeals(
        Array.isArray(mealsResponse)
          ? mealsResponse.filter(
              (meal): meal is SavedMeal =>
                meal !== null &&
                typeof meal === 'object' &&
                typeof meal.id === 'number' &&
                typeof meal.name === 'string',
            )
          : [],
      );
    } catch (err) {
      setError(
        err instanceof Error
          ? err.message
          : 'Nu am putut încărca planificările.',
      );
    } finally {
      setLoading(false);
    }
  }, [token, selectedDate]);

  useEffect(() => {
    let cancelled = false;

    Promise.resolve().then(() => {
      if (!cancelled) {
        loadData();
      }
    });

    return () => {
      cancelled = true;
    };
  }, [loadData]);

  async function addPlan(meal: SavedMeal) {
    if (!token) return;

    setSavingId(meal.id);
    setError(null);

    try {
      await apiRequest<MealPlan>('/api/meal-plans', {
        method: 'POST',
        token,
        body: JSON.stringify({
          savedMealId: meal.id,
          plannedDate: selectedDate,
        }),
      });

      await loadData();
    } catch (err) {
      setError(
        err instanceof Error
          ? err.message
          : 'Nu am putut programa masa.',
      );
    } finally {
      setSavingId(null);
    }
  }

  async function consumePlan(plan: MealPlan) {
    if (!token) return;

    setSavingId(plan.id);
    setError(null);

    try {
      await apiRequest(
        `/api/meal-plans/${plan.id}/consume`,
        { method: 'POST', token },
      );

      await loadData();
      Alert.alert('Succes', 'Masa a fost adăugată în jurnal.');
    } catch (err) {
      setError(
        err instanceof Error
          ? err.message
          : 'Nu am putut marca masa ca fiind consumată.',
      );
    } finally {
      setSavingId(null);
    }
  }

  async function deletePlan(plan: MealPlan) {
    if (!token) return;

    setSavingId(plan.id);
    setError(null);

    try {
      await apiRequest(
        `/api/meal-plans/${plan.id}`,
        { method: 'DELETE', token },
      );

      await loadData();
    } catch (err) {
      setError(
        err instanceof Error
          ? err.message
          : 'Nu am putut șterge planificarea.',
      );
    } finally {
      setSavingId(null);
    }
  }

  const isToday = selectedDate === today();
  const isPast = selectedDate < today();

  return (
    <SafeAreaView style={styles.safeArea} edges={['top']}>
      <ScrollView
        contentContainerStyle={styles.container}
        showsVerticalScrollIndicator={false}
      >
        <Text style={styles.title}>Planificare</Text>
        <Text style={styles.subtitle}>
          Organizează mesele pentru zilele următoare.
        </Text>

        <View style={styles.dateCard}>
          <Pressable
            style={styles.dateButton}
            onPress={() => setSelectedDate(shiftDate(selectedDate, -1))}
          >
            <Text style={styles.dateArrow}>‹</Text>
          </Pressable>

          <View style={styles.dateCenter}>
            <Text style={styles.dateText}>
              {isToday ? 'Astăzi' : formatDate(selectedDate)}
            </Text>
            <Text style={styles.dateSmall}>{selectedDate}</Text>
          </View>

          <Pressable
            style={styles.dateButton}
            onPress={() => setSelectedDate(shiftDate(selectedDate, 1))}
          >
            <Text style={styles.dateArrow}>›</Text>
          </Pressable>
        </View>

        {isPast && (
          <Text style={styles.warning}>
            Nu poți crea planificări pentru zile trecute.
          </Text>
        )}

        {error && <Text style={styles.error}>{error}</Text>}

        <View style={styles.sectionHeader}>
          <Text style={styles.sectionTitle}>Mese programate</Text>
          <Text style={styles.count}>{plans.length} mese</Text>
        </View>

        {loading ? (
          <ActivityIndicator size="large" color="#16A34A" />
        ) : plans.length === 0 ? (
          <View style={styles.emptyCard}>
            <Text style={styles.emptyTitle}>Nicio masă programată</Text>
            <Text style={styles.emptyText}>
              Alege una dintre mesele salvate și adaug-o în planul zilei.
            </Text>
          </View>
        ) : (
          plans.map((plan) => (
            <View key={plan.id} style={styles.planCard}>
              <View style={styles.planHeader}>
                <View style={styles.flex}>
                  <Text style={styles.mealType}>
                    {mealTypeLabel(plan.savedMeal?.mealType ?? '')}
                  </Text>
                  <Text style={styles.mealName}>
                    {plan.savedMeal?.name ?? 'Masă indisponibilă'}
                  </Text>
                </View>

                <View
                  style={[
                    styles.status,
                    plan.consumedAt
                      ? styles.statusDone
                      : styles.statusPlanned,
                  ]}
                >
                  <Text
                    style={[
                      styles.statusText,
                      plan.consumedAt
                        ? styles.statusDoneText
                        : styles.statusPlannedText,
                    ]}
                  >
                    {plan.consumedAt ? 'Consumată' : 'Planificată'}
                  </Text>
                </View>
              </View>

              <Text style={styles.calories}>
                {Math.round(Number(plan.savedMeal?.totalCalories ?? 0))} kcal
              </Text>

              <View style={styles.macros}>
                <Text style={styles.macro}>
                  P {Math.round(Number(plan.savedMeal?.totalProtein ?? 0))} g
                </Text>
                <Text style={styles.macro}>
                  C {Math.round(Number(plan.savedMeal?.totalCarbohydrates ?? 0))} g
                </Text>
                <Text style={styles.macro}>
                  G {Math.round(Number(plan.savedMeal?.totalFat ?? 0))} g
                </Text>
              </View>

              <View style={styles.actions}>
                {!plan.consumedAt && !isPast && (
                  <Pressable
                    style={styles.consumeButton}
                    disabled={savingId === plan.id || selectedDate > today()}
                    onPress={() => consumePlan(plan)}
                  >
                    <Text style={styles.consumeText}>
                      {savingId === plan.id
                        ? 'Se procesează...'
                        : 'Marchează consumată'}
                    </Text>
                  </Pressable>
                )}

                {!plan.consumedAt && (
                  <Pressable
                    style={styles.deleteButton}
                    disabled={savingId === plan.id}
                    onPress={() => deletePlan(plan)}
                  >
                    <Text style={styles.deleteText}>Șterge</Text>
                  </Pressable>
                )}
              </View>
            </View>
          ))
        )}

        <View style={styles.sectionHeader}>
          <Text style={styles.sectionTitle}>Adaugă o masă salvată</Text>
        </View>

        {savedMeals.length === 0 ? (
          <View style={styles.emptyCard}>
            <Text style={styles.emptyText}>
              Nu ai încă mese salvate. Salvează o masă din ecranul Mese
              pentru a o putea programa aici.
            </Text>
          </View>
        ) : (
          savedMeals.map((meal) => (
            <View key={meal.id} style={styles.savedCard}>
              <View style={styles.flex}>
                <Text style={styles.mealName}>{meal.name}</Text>
                <Text style={styles.savedMeta}>
                  {mealTypeLabel(meal.mealType)} ·{' '}
                  {Math.round(meal.totalCalories)} kcal
                </Text>
                <Text style={styles.savedMacros}>
                  P {Math.round(meal.totalProtein)} g · C{' '}
                  {Math.round(meal.totalCarbohydrates)} g · G{' '}
                  {Math.round(meal.totalFat)} g
                </Text>
              </View>

              <Pressable
                style={[
                  styles.addButton,
                  (isPast || savingId === meal.id) && styles.disabled,
                ]}
                disabled={isPast || savingId === meal.id}
                onPress={() => addPlan(meal)}
              >
                <Text style={styles.addButtonText}>
                  {savingId === meal.id ? '...' : '+'}
                </Text>
              </Pressable>
            </View>
          ))
        )}
      </ScrollView>
    </SafeAreaView>
  );
}

const styles = StyleSheet.create({
  safeArea: { flex: 1, backgroundColor: '#F8FAFC' },
  container: { padding: 20, paddingBottom: 40 },
  title: { fontSize: 28, fontWeight: '800', color: '#0F172A' },
  subtitle: { color: '#64748B', fontSize: 14, marginTop: 5, marginBottom: 20 },
  dateCard: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
    backgroundColor: '#FFFFFF',
    borderRadius: 16,
    padding: 12,
    marginBottom: 22,
  },
  dateButton: {
    width: 42,
    height: 42,
    borderRadius: 12,
    backgroundColor: '#F1F5F9',
    alignItems: 'center',
    justifyContent: 'center',
  },
  dateArrow: { fontSize: 30, color: '#0F172A', lineHeight: 34 },
  dateCenter: { alignItems: 'center', flex: 1 },
  dateText: { fontSize: 15, fontWeight: '700', color: '#0F172A' },
  dateSmall: { color: '#64748B', fontSize: 12, marginTop: 3 },
  warning: { color: '#B45309', marginBottom: 12 },
  error: {
    color: '#B91C1C',
    backgroundColor: '#FEE2E2',
    padding: 12,
    borderRadius: 10,
    marginBottom: 14,
  },
  sectionHeader: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'center',
    marginTop: 10,
    marginBottom: 12,
  },
  sectionTitle: { fontSize: 18, fontWeight: '800', color: '#0F172A' },
  count: { color: '#64748B', fontSize: 13 },
  emptyCard: {
    backgroundColor: '#FFFFFF',
    padding: 18,
    borderRadius: 14,
    marginBottom: 18,
  },
  emptyTitle: { fontWeight: '700', color: '#0F172A', fontSize: 15 },
  emptyText: { color: '#64748B', lineHeight: 21, marginTop: 5 },
  planCard: {
    backgroundColor: '#FFFFFF',
    borderRadius: 16,
    padding: 16,
    marginBottom: 12,
  },
  planHeader: { flexDirection: 'row', alignItems: 'center' },
  flex: { flex: 1 },
  mealType: {
    fontSize: 12,
    color: '#64748B',
    fontWeight: '600',
    marginBottom: 3,
  },
  mealName: { fontSize: 16, color: '#0F172A', fontWeight: '700' },
  status: { paddingHorizontal: 10, paddingVertical: 6, borderRadius: 20 },
  statusDone: { backgroundColor: '#DCFCE7' },
  statusPlanned: { backgroundColor: '#DBEAFE' },
  statusText: { fontSize: 11, fontWeight: '700' },
  statusDoneText: { color: '#166534' },
  statusPlannedText: { color: '#1D4ED8' },
  calories: { fontSize: 21, fontWeight: '800', color: '#0F172A', marginTop: 14 },
  macros: { flexDirection: 'row', gap: 18, marginTop: 7 },
  macro: { color: '#64748B', fontSize: 13 },
  actions: { flexDirection: 'row', gap: 10, marginTop: 15 },
  consumeButton: {
    backgroundColor: '#16A34A',
    paddingHorizontal: 14,
    paddingVertical: 10,
    borderRadius: 10,
  },
  consumeText: { color: '#FFFFFF', fontWeight: '700', fontSize: 12 },
  deleteButton: {
    backgroundColor: '#FEE2E2',
    paddingHorizontal: 14,
    paddingVertical: 10,
    borderRadius: 10,
  },
  deleteText: { color: '#B91C1C', fontWeight: '700', fontSize: 12 },
  savedCard: {
    backgroundColor: '#FFFFFF',
    borderRadius: 14,
    padding: 15,
    marginBottom: 10,
    flexDirection: 'row',
    alignItems: 'center',
    gap: 12,
  },
  savedMeta: { color: '#64748B', fontSize: 12, marginTop: 5 },
  savedMacros: { color: '#94A3B8', fontSize: 12, marginTop: 4 },
  addButton: {
    width: 42,
    height: 42,
    backgroundColor: '#DCFCE7',
    borderRadius: 12,
    alignItems: 'center',
    justifyContent: 'center',
  },
  addButtonText: { color: '#15803D', fontSize: 27, fontWeight: '500' },
  disabled: { opacity: 0.4 },
});
