import React, { useCallback, useMemo, useRef, useState } from 'react';
import { useFocusEffect } from 'expo-router';
import {
  ActivityIndicator,
  Pressable,
  ScrollView,
  StyleSheet,
  Text,
  View,
} from 'react-native';
import Svg, { Circle, Line, Polyline, Text as SvgText } from 'react-native-svg';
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
  target: '#A5ADA8',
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

type NutritionHistoryDay = {
  date: string;
  consumedCalories: number;
  consumedProtein: number;
  consumedCarbohydrates: number;
  consumedFat: number;
  targetCalories: number | null;
  targetProtein: number | null;
  targetCarbohydrates: number | null;
  targetFat: number | null;
  targetSource: 'AUTOMATIC' | 'MANUAL' | null;
};

type NutritionHistoryResponse = {
  startDate: string;
  endDate: string;
  days: NutritionHistoryDay[];
};

type Meal = {
  id: number;
  mealType: 'BREAKFAST' | 'LUNCH' | 'DINNER' | 'SNACK';
  items: unknown[];
  totalCalories: number;
};

type Period = '7' | '30' | 'custom';
type Metric = 'calories' | 'protein' | 'carbs' | 'fat';

const MEAL_TYPES = [
  { type: 'BREAKFAST', name: 'Mic dejun', icon: '☀️' },
  { type: 'LUNCH', name: 'Prânz', icon: '🍽️' },
  { type: 'DINNER', name: 'Cină', icon: '🌙' },
  { type: 'SNACK', name: 'Gustări', icon: '🍎' },
] as const;

const METRICS: {
  key: Metric;
  label: string;
  unit: string;
  color: string;
  consumedKey: keyof NutritionHistoryDay;
  targetKey: keyof NutritionHistoryDay;
}[] = [
  {
    key: 'calories',
    label: 'Calorii',
    unit: 'kcal',
    color: COLORS.primary,
    consumedKey: 'consumedCalories',
    targetKey: 'targetCalories',
  },
  {
    key: 'protein',
    label: 'Proteine',
    unit: 'g',
    color: COLORS.protein,
    consumedKey: 'consumedProtein',
    targetKey: 'targetProtein',
  },
  {
    key: 'carbs',
    label: 'Carbohidrați',
    unit: 'g',
    color: COLORS.carbs,
    consumedKey: 'consumedCarbohydrates',
    targetKey: 'targetCarbohydrates',
  },
  {
    key: 'fat',
    label: 'Grăsimi',
    unit: 'g',
    color: COLORS.fats,
    consumedKey: 'consumedFat',
    targetKey: 'targetFat',
  },
];

function getTodayDate() {
  const today = new Date();
  const year = today.getFullYear();
  const month = String(today.getMonth() + 1).padStart(2, '0');
  const day = String(today.getDate()).padStart(2, '0');

  return `${year}-${month}-${day}`;
}

function formatDate(date: Date) {
  const year = date.getFullYear();
  const month = String(date.getMonth() + 1).padStart(2, '0');
  const day = String(date.getDate()).padStart(2, '0');

  return `${year}-${month}-${day}`;
}

function parseDate(value: string) {
  const [year, month, day] = value.split('-').map(Number);
  return new Date(year, month - 1, day);
}

function shiftDate(value: string, days: number) {
  const date = parseDate(value);
  date.setDate(date.getDate() + days);
  return formatDate(date);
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

function formatShortDate(value: string) {
  const date = parseDate(value);

  return date.toLocaleDateString('ro-RO', {
    day: '2-digit',
    month: '2-digit',
  });
}

function formatLongDate(value: string) {
  return parseDate(value).toLocaleDateString('ro-RO', {
    weekday: 'long',
    day: 'numeric',
    month: 'long',
  });
}

function getMetricValue(day: NutritionHistoryDay, metric: Metric) {
  switch (metric) {
    case 'calories':
      return day.consumedCalories;
    case 'protein':
      return day.consumedProtein;
    case 'carbs':
      return day.consumedCarbohydrates;
    case 'fat':
      return day.consumedFat;
  }
}

function getTargetValue(day: NutritionHistoryDay, metric: Metric) {
  switch (metric) {
    case 'calories':
      return day.targetCalories;
    case 'protein':
      return day.targetProtein;
    case 'carbs':
      return day.targetCarbohydrates;
    case 'fat':
      return day.targetFat;
  }
}

function NutritionChart({
  days,
  metric,
}: {
  days: NutritionHistoryDay[];
  metric: Metric;
}) {
  const config = METRICS.find((item) => item.key === metric)!;

  const chartWidth = 320;
  const chartHeight = 180;
  const left = 38;
  const right = 10;
  const top = 14;
  const bottom = 32;
  const plotWidth = chartWidth - left - right;
  const plotHeight = chartHeight - top - bottom;

  const maxValue = Math.max(
    1,
    ...days.map((day) => getMetricValue(day, metric)),
    ...days
      .map((day) => getTargetValue(day, metric) ?? 0)
  );

  const chartMax = maxValue * 1.15;

  const getX = (index: number) =>
    left +
    (days.length <= 1
      ? plotWidth / 2
      : (index / (days.length - 1)) * plotWidth);

  const getY = (value: number) =>
    top + plotHeight - (value / chartMax) * plotHeight;

  const consumedPoints = days
    .map(
      (day, index) =>
        `${getX(index)},${getY(getMetricValue(day, metric))}`
    )
    .join(' ');

  const targetPoints = days
    .map((day, index) => {
      const target = getTargetValue(day, metric);

      return target === null
        ? null
        : `${getX(index)},${getY(target)}`;
    })
    .filter((point): point is string => point !== null)
    .join(' ');

  const labelIndexes = [
    0,
    Math.floor((days.length - 1) / 2),
    days.length - 1,
  ];

  return (
    <View style={styles.chartContainer}>
      <Svg
        width="100%"
        height={chartHeight}
        viewBox={`0 0 ${chartWidth} ${chartHeight}`}
      >
        {[0, 0.5, 1].map((fraction) => {
          const y = top + plotHeight * fraction;
          const value = chartMax * (1 - fraction);

          return (
            <React.Fragment key={fraction}>
              <Line
                x1={left}
                y1={y}
                x2={chartWidth - right}
                y2={y}
                stroke={COLORS.border}
                strokeWidth={1}
              />
              <SvgText
                x={left - 7}
                y={y + 4}
                fontSize={9}
                fill={COLORS.secondary}
                textAnchor="end"
              >
                {Math.round(value)}
              </SvgText>
            </React.Fragment>
          );
        })}

        {targetPoints.length > 0 && (
          <Polyline
            points={targetPoints}
            fill="none"
            stroke={COLORS.target}
            strokeWidth={2}
            strokeDasharray="5 4"
          />
        )}

        {days.length > 0 && (
          <Polyline
            points={consumedPoints}
            fill="none"
            stroke={config.color}
            strokeWidth={2.8}
            strokeLinecap="round"
            strokeLinejoin="round"
          />
        )}

        {days.map((day, index) => (
          <Circle
            key={day.date}
            cx={getX(index)}
            cy={getY(getMetricValue(day, metric))}
            r={days.length <= 10 ? 3.5 : 2}
            fill={config.color}
          />
        ))}

        {labelIndexes.map((index) => {
          const day = days[index];

          if (!day) {
            return null;
          }

          return (
            <SvgText
              key={`${day.date}-${index}`}
              x={getX(index)}
              y={chartHeight - 8}
              fontSize={9}
              fill={COLORS.secondary}
              textAnchor="middle"
            >
              {formatShortDate(day.date)}
            </SvgText>
          );
        })}
      </Svg>

      <View style={styles.chartLegend}>
        <View style={styles.legendItem}>
          <View
            style={[
              styles.legendDot,
              { backgroundColor: config.color },
            ]}
          />
          <Text style={styles.legendText}>Consum</Text>
        </View>

        <View style={styles.legendItem}>
          <View style={styles.legendDashed} />
          <Text style={styles.legendText}>Obiectiv</Text>
        </View>
      </View>
    </View>
  );
}

export default function HomeScreen() {
  const { session } = useAuth();

  const [summary, setSummary] = useState<NutritionSummary | null>(null);
  const [meals, setMeals] = useState<Meal[]>([]);
  const [isLoading, setIsLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const [history, setHistory] = useState<NutritionHistoryDay[]>([]);
  const [historyLoading, setHistoryLoading] = useState(true);
  const [historyError, setHistoryError] = useState<string | null>(null);

  const [period, setPeriod] = useState<Period>('7');
  const [metric, setMetric] = useState<Metric>('calories');
  const [customStart, setCustomStart] = useState(
    shiftDate(getTodayDate(), -6)
  );
  const [customEnd, setCustomEnd] = useState(getTodayDate());

  const isFocusedRef = useRef(false);
  const accessToken = session?.accessToken;

  const range = useMemo(() => {
    const endDate = period === 'custom'
      ? customEnd
      : getTodayDate();

    const startDate = period === 'custom'
      ? customStart
      : shiftDate(endDate, -(Number(period) - 1));

    return { startDate, endDate };
  }, [period, customStart, customEnd]);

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

  const fetchHistory = useCallback(async () => {
    if (!accessToken) {
      return;
    }

    if (range.startDate > range.endDate) {
      setHistoryError('Data de început trebuie să fie înaintea datei de sfârșit.');
      setHistory([]);
      setHistoryLoading(false);
      return;
    }

    const start = parseDate(range.startDate);
    const end = parseDate(range.endDate);
    const daysBetween = Math.round(
      (end.getTime() - start.getTime()) / 86400000
    );

    if (daysBetween >= 90) {
      setHistoryError('Intervalul maxim permis este de 90 de zile.');
      setHistory([]);
      setHistoryLoading(false);
      return;
    }

    setHistoryLoading(true);
    setHistoryError(null);

    try {
      const response = await apiRequest<NutritionHistoryResponse>(
        `/api/nutrition/history?startDate=${range.startDate}&endDate=${range.endDate}`,
        { token: accessToken }
      );

      if (!isFocusedRef.current) {
        return;
      }

      setHistory(response.days);
      setHistoryError(null);
    } catch (err) {
      if (!isFocusedRef.current) {
        return;
      }

      setHistoryError(
        err instanceof Error
          ? err.message
          : 'Nu am putut încărca istoricul nutrițional.'
      );
    } finally {
      if (isFocusedRef.current) {
        setHistoryLoading(false);
      }
    }
  }, [accessToken, range]);

  useFocusEffect(
    useCallback(() => {
      isFocusedRef.current = true;

      void fetchDashboard();
      void fetchHistory();

      return () => {
        isFocusedRef.current = false;
      };
    }, [fetchDashboard, fetchHistory])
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

  const totals = history.reduce(
    (result, day) => ({
      calories: result.calories + day.consumedCalories,
      protein: result.protein + day.consumedProtein,
      carbs: result.carbs + day.consumedCarbohydrates,
      fat: result.fat + day.consumedFat,
    }),
    { calories: 0, protein: 0, carbs: 0, fat: 0 }
  );

  const daysWithGoals = history.filter(
    (day) => day.targetCalories !== null
  ).length;

  return (
    <SafeAreaView style={styles.safeArea} edges={['top']}>
      <ScrollView
        contentContainerStyle={styles.scrollContent}
        showsVerticalScrollIndicator={false}
      >
        <View style={styles.container}>
          <View style={styles.header}>
            <View>
              <Text style={styles.logo}>NutriTrack</Text>
              <Text style={styles.welcomeText}>Salut, {session?.displayName || 'Utilizator'}!</Text>
              <Text style={styles.subtitle}>
                Rezumatul alimentației tale
              </Text>
            </View>

            <View style={styles.profileIcon}>
              <Text style={styles.profileIconText}>
                {session?.displayName?.charAt(0).toUpperCase() ?? 'U'}
              </Text>
            </View>
          </View>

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

          <View style={styles.section}>
            <Text style={styles.sectionTitle}>Macronutrienți</Text>

            <View style={styles.macroContainer}>
              <View style={styles.macroCard}>
                <View style={[styles.macroDot, { backgroundColor: COLORS.protein }]} />
                <Text style={styles.macroLabel}>Proteine</Text>
                <Text style={styles.macroValue}>
                  {formatMacro(summary.consumedProtein)} g
                </Text>
                <Text style={styles.macroTarget}>
                  / {formatMacro(summary.targetProtein)} g
                </Text>
              </View>

              <View style={styles.macroCard}>
                <View style={[styles.macroDot, { backgroundColor: COLORS.carbs }]} />
                <Text style={styles.macroLabel}>Carbohidrați</Text>
                <Text style={styles.macroValue}>
                  {formatMacro(summary.consumedCarbohydrates)} g
                </Text>
                <Text style={styles.macroTarget}>
                  / {formatMacro(summary.targetCarbohydrates)} g
                </Text>
              </View>

              <View style={styles.macroCard}>
                <View style={[styles.macroDot, { backgroundColor: COLORS.fats }]} />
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

          <View style={styles.section}>
            <View style={styles.sectionHeader}>
              <Text style={styles.sectionTitle}>Evoluție nutrițională</Text>
              <Text style={styles.sectionHint}>Istoric</Text>
            </View>

            <View style={styles.card}>
              <View style={styles.periodSelector}>
                {([
                  { value: '7', label: '7 zile' },
                  { value: '30', label: '30 zile' },
                  { value: 'custom', label: 'Personalizat' },
                ] as const).map((item) => (
                  <Pressable
                    key={item.value}
                    onPress={() => setPeriod(item.value)}
                    style={[
                      styles.periodButton,
                      period === item.value && styles.periodButtonActive,
                    ]}
                  >
                    <Text
                      style={[
                        styles.periodButtonText,
                        period === item.value && styles.periodButtonTextActive,
                      ]}
                    >
                      {item.label}
                    </Text>
                  </Pressable>
                ))}
              </View>

              {period === 'custom' && (
                <View style={styles.customRange}>
                  <View style={styles.customDateColumn}>
                    <Text style={styles.customDateLabel}>De la</Text>
                    <Pressable
                      style={styles.dateButton}
                      onPress={() =>
                        setCustomStart(shiftDate(customStart, -1))
                      }
                    >
                      <Text style={styles.dateArrow}>‹</Text>
                    </Pressable>
                    <Text style={styles.dateValue}>
                      {formatShortDate(customStart)}
                    </Text>
                    <Pressable
                      style={styles.dateButton}
                      onPress={() =>
                        setCustomStart(shiftDate(customStart, 1))
                      }
                    >
                      <Text style={styles.dateArrow}>›</Text>
                    </Pressable>
                  </View>

                  <View style={styles.customDateColumn}>
                    <Text style={styles.customDateLabel}>Până la</Text>
                    <Pressable
                      style={styles.dateButton}
                      onPress={() =>
                        setCustomEnd(shiftDate(customEnd, -1))
                      }
                    >
                      <Text style={styles.dateArrow}>‹</Text>
                    </Pressable>
                    <Text style={styles.dateValue}>
                      {formatShortDate(customEnd)}
                    </Text>
                    <Pressable
                      style={styles.dateButton}
                      onPress={() =>
                        setCustomEnd(shiftDate(customEnd, 1))
                      }
                    >
                      <Text style={styles.dateArrow}>›</Text>
                    </Pressable>
                  </View>
                </View>
              )}

              <View style={styles.metricSelector}>
                {METRICS.map((item) => (
                  <Pressable
                    key={item.key}
                    onPress={() => setMetric(item.key)}
                    style={[
                      styles.metricButton,
                      metric === item.key && {
                        backgroundColor: item.color,
                        borderColor: item.color,
                      },
                    ]}
                  >
                    <Text
                      style={[
                        styles.metricButtonText,
                        metric === item.key && styles.metricButtonTextActive,
                      ]}
                    >
                      {item.label}
                    </Text>
                  </Pressable>
                ))}
              </View>

              {historyLoading ? (
                <View style={styles.historyLoading}>
                  <ActivityIndicator color={COLORS.primary} />
                  <Text style={styles.loadingText}>
                    Se încarcă istoricul...
                  </Text>
                </View>
              ) : historyError ? (
                <View style={styles.historyError}>
                  <Text style={styles.errorText}>{historyError}</Text>
                  <Pressable
                    style={styles.smallRetryButton}
                    onPress={() => void fetchHistory()}
                  >
                    <Text style={styles.retryButtonText}>Reîncearcă</Text>
                  </Pressable>
                </View>
              ) : history.length === 0 ? (
                <Text style={styles.emptyText}>
                  Nu există date pentru perioada selectată.
                </Text>
              ) : (
                <>
                  <NutritionChart days={history} metric={metric} />

                  <View style={styles.statisticsGrid}>
                    <View style={styles.statisticBox}>
                      <Text style={styles.statisticLabel}>Total consumat</Text>
                      <Text style={styles.statisticValue}>
                        {formatNumber(
                          metric === 'calories'
                            ? totals.calories
                            : metric === 'protein'
                              ? totals.protein
                              : metric === 'carbs'
                                ? totals.carbs
                                : totals.fat
                        )} {METRICS.find((item) => item.key === metric)!.unit}
                      </Text>
                    </View>

                    <View style={styles.statisticBox}>
                      <Text style={styles.statisticLabel}>Media zilnică</Text>
                      <Text style={styles.statisticValue}>
                        {formatNumber(
                          (metric === 'calories'
                            ? totals.calories
                            : metric === 'protein'
                              ? totals.protein
                              : metric === 'carbs'
                                ? totals.carbs
                                : totals.fat) / history.length
                        )} {METRICS.find((item) => item.key === metric)!.unit}
                      </Text>
                    </View>
                  </View>

                  <Text style={styles.historyFootnote}>
                    Obiective disponibile pentru {daysWithGoals} din {history.length} zile.
                  </Text>
                </>
              )}
            </View>
          </View>

          <View style={styles.section}>
            <Text style={styles.sectionTitle}>Istoric zilnic</Text>

            {historyLoading ? (
              <ActivityIndicator color={COLORS.primary} />
            ) : historyError ? (
              <Text style={styles.errorText}>
                Istoricul zilnic nu este disponibil momentan.
              </Text>
            ) : history.length === 0 ? (
              <Text style={styles.emptyText}>
                Nu există zile în intervalul selectat.
              </Text>
            ) : (
              [...history].reverse().map((day) => (
                <View key={day.date} style={styles.historyDayCard}>
                  <View style={styles.historyDayHeader}>
                    <View style={styles.historyDayTitleContainer}>
                      <Text style={styles.historyDayTitle}>
                        {formatLongDate(day.date)}
                      </Text>
                      <Text style={styles.historyDaySubtitle}>
                        {day.targetSource === 'MANUAL'
                          ? 'Obiectiv manual'
                          : day.targetSource === 'AUTOMATIC'
                            ? 'Obiectiv automat'
                            : 'Fără obiectiv înregistrat'}
                      </Text>
                    </View>

                    <Text style={styles.historyDayCalories}>
                      {formatNumber(day.consumedCalories)} kcal
                    </Text>
                  </View>

                  <View style={styles.historyDayMacros}>
                    <Text style={styles.historyMacroText}>
                      <Text style={{ color: COLORS.protein }}>P </Text>
                      {formatMacro(day.consumedProtein)} g
                    </Text>
                    <Text style={styles.historyMacroText}>
                      <Text style={{ color: COLORS.carbs }}>C </Text>
                      {formatMacro(day.consumedCarbohydrates)} g
                    </Text>
                    <Text style={styles.historyMacroText}>
                      <Text style={{ color: COLORS.fats }}>G </Text>
                      {formatMacro(day.consumedFat)} g
                    </Text>
                  </View>

                  {day.targetCalories !== null && (
                    <View style={styles.historyTargetRow}>
                      <Text style={styles.historyTargetText}>
                        Obiectiv: {formatNumber(day.targetCalories)} kcal
                      </Text>
                      <Text
                        style={[
                          styles.historyTargetText,
                          {
                            color:
                              day.consumedCalories >= day.targetCalories
                                ? COLORS.primary
                                : COLORS.secondary,
                          },
                        ]}
                      >
                        {formatNumber(
                          day.targetCalories - day.consumedCalories
                        )} kcal diferență
                      </Text>
                    </View>
                  )}
                </View>
              ))
            )}
          </View>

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
  smallRetryButton: {
    backgroundColor: COLORS.primary,
    paddingHorizontal: 16,
    paddingVertical: 9,
    borderRadius: 10,
    alignSelf: 'center',
    marginTop: 10,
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
  welcomeText: {
    fontSize: 15,
    fontWeight: '700',
    color: COLORS.text,
    marginTop: 6,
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
  sectionHeader: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
  },
  sectionHint: {
    color: COLORS.secondary,
    fontSize: 13,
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
  card: {
    backgroundColor: COLORS.card,
    borderRadius: 18,
    borderWidth: 1,
    borderColor: COLORS.border,
    padding: 16,
    gap: 18,
  },
  periodSelector: {
    flexDirection: 'row',
    backgroundColor: COLORS.background,
    borderRadius: 12,
    padding: 4,
    gap: 4,
  },
  periodButton: {
    flex: 1,
    paddingVertical: 10,
    borderRadius: 9,
    alignItems: 'center',
  },
  periodButtonActive: {
    backgroundColor: COLORS.primary,
  },
  periodButtonText: {
    fontSize: 12,
    fontWeight: '600',
    color: COLORS.secondary,
  },
  periodButtonTextActive: {
    color: '#FFFFFF',
  },
  customRange: {
    gap: 12,
  },
  customDateColumn: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
  },
  customDateLabel: {
    color: COLORS.secondary,
    fontSize: 13,
    width: 55,
  },
  dateButton: {
    width: 34,
    height: 34,
    borderRadius: 9,
    backgroundColor: COLORS.background,
    alignItems: 'center',
    justifyContent: 'center',
  },
  dateArrow: {
    color: COLORS.primary,
    fontSize: 23,
    lineHeight: 27,
  },
  dateValue: {
    color: COLORS.text,
    fontWeight: '700',
    fontSize: 14,
  },
  metricSelector: {
    flexDirection: 'row',
    flexWrap: 'wrap',
    gap: 7,
  },
  metricButton: {
    paddingHorizontal: 11,
    paddingVertical: 8,
    borderRadius: 9,
    borderWidth: 1,
    borderColor: COLORS.border,
  },
  metricButtonText: {
    color: COLORS.secondary,
    fontSize: 12,
    fontWeight: '600',
  },
  metricButtonTextActive: {
    color: '#FFFFFF',
  },
  chartContainer: {
    gap: 10,
  },
  chartLegend: {
    flexDirection: 'row',
    justifyContent: 'center',
    gap: 24,
  },
  legendItem: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 7,
  },
  legendDot: {
    width: 9,
    height: 9,
    borderRadius: 5,
  },
  legendDashed: {
    width: 18,
    height: 2,
    backgroundColor: COLORS.target,
  },
  legendText: {
    fontSize: 11,
    color: COLORS.secondary,
  },
  historyLoading: {
    alignItems: 'center',
    paddingVertical: 25,
    gap: 10,
  },
  historyError: {
    alignItems: 'center',
    paddingVertical: 16,
  },
  emptyText: {
    color: COLORS.secondary,
    textAlign: 'center',
    paddingVertical: 20,
    fontSize: 13,
  },
  statisticsGrid: {
    flexDirection: 'row',
    gap: 10,
  },
  statisticBox: {
    flex: 1,
    backgroundColor: COLORS.background,
    borderRadius: 12,
    padding: 12,
    gap: 5,
  },
  statisticLabel: {
    color: COLORS.secondary,
    fontSize: 11,
  },
  statisticValue: {
    color: COLORS.text,
    fontSize: 16,
    fontWeight: '700',
  },
  historyFootnote: {
    color: COLORS.secondary,
    fontSize: 11,
    textAlign: 'center',
  },
  historyDayCard: {
    backgroundColor: COLORS.card,
    borderRadius: 15,
    borderWidth: 1,
    borderColor: COLORS.border,
    padding: 15,
    gap: 12,
  },
  historyDayHeader: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
    gap: 10,
  },
  historyDayTitleContainer: {
    flex: 1,
    gap: 4,
  },
  historyDayTitle: {
    color: COLORS.text,
    fontSize: 14,
    fontWeight: '700',
    textTransform: 'capitalize',
  },
  historyDaySubtitle: {
    color: COLORS.secondary,
    fontSize: 11,
  },
  historyDayCalories: {
    color: COLORS.text,
    fontSize: 15,
    fontWeight: '700',
  },
  historyDayMacros: {
    flexDirection: 'row',
    gap: 18,
  },
  historyMacroText: {
    color: COLORS.text,
    fontSize: 12,
    fontWeight: '600',
  },
  historyTargetRow: {
    borderTopWidth: 1,
    borderTopColor: COLORS.border,
    paddingTop: 10,
    flexDirection: 'row',
    justifyContent: 'space-between',
    flexWrap: 'wrap',
    gap: 5,
  },
  historyTargetText: {
    color: COLORS.secondary,
    fontSize: 11,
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
