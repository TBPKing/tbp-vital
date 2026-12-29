
import { useCallback, useEffect, useState } from 'react';
import {
  ActivityIndicator,
  Pressable,
  StyleSheet,
  Text,
  View,
  useWindowDimensions,
} from 'react-native';
import Svg, { Circle, Line, Polyline } from 'react-native-svg';

import { apiRequest } from '@/api/client';
import { useAuth } from '@/contexts/AuthContext';

type TopFood = {
  foodName: string;
  quantityGrams: number;
  occurrences: number;
};

type DailyData = {
  date: string;
  consumedCalories: number;
  consumedProtein: number;
  consumedCarbohydrates: number;
  consumedFat: number;
  targetCalories: number | null;
  targetProtein: number | null;
  targetCarbohydrates: number | null;
  targetFat: number | null;
};

type NutritionStatistics = {
  startDate: string;
  endDate: string;
  totalDays: number;
  trackedDays: number;
  daysWithCalorieGoal: number;
  daysWithinCalorieGoal: number;
  goalCompliancePercentage: number;
  averageCalories: number;
  averageProtein: number;
  averageCarbohydrates: number;
  averageFat: number;
  topFoods: TopFood[];
  dailyData: DailyData[];
};

const formatNumber = (value: number | null | undefined) =>
  Math.round(value ?? 0).toLocaleString('ro-RO');

const formatDay = (value: string) =>
  new Date(`${value}T12:00:00`).toLocaleDateString('ro-RO', {
    day: '2-digit',
    month: '2-digit',
  });

const formatFullDay = (value: string) =>
  new Date(`${value}T12:00:00`).toLocaleDateString('ro-RO', {
    day: '2-digit',
    month: 'long',
    year: 'numeric',
  });

export default function NutritionStats() {
  const { session } = useAuth();
  const token = session?.accessToken;
  const { width: screenWidth } = useWindowDimensions();

  const [days, setDays] = useState<7 | 30>(7);
  const [data, setData] = useState<NutritionStatistics | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [selectedDayIndex, setSelectedDayIndex] = useState<number | null>(null);

  const loadStatistics = useCallback(async () => {
    if (!token) return;

    setLoading(true);
    setError(null);

    try {
      const result = await apiRequest<
        Partial<NutritionStatistics> | null
      >(
        `/api/nutrition/statistics?days=${days}`,
        { token },
      );

      if (!result || typeof result !== 'object') {
        throw new Error('Răspuns invalid de la server pentru statistici.');
      }

      const safeNumber = (value: unknown): number => {
        const parsed = Number(value);
        return Number.isFinite(parsed) ? parsed : 0;
      };

      const safeDailyData = Array.isArray(result.dailyData)
        ? result.dailyData
            .filter(
              (day): day is DailyData =>
                day !== null &&
                typeof day === 'object' &&
                typeof day.date === 'string',
            )
            .map((day) => ({
              ...day,
              consumedCalories: safeNumber(day.consumedCalories),
              consumedProtein: safeNumber(day.consumedProtein),
              consumedCarbohydrates: safeNumber(day.consumedCarbohydrates),
              consumedFat: safeNumber(day.consumedFat),
              targetCalories:
                day.targetCalories == null
                  ? null
                  : safeNumber(day.targetCalories),
              targetProtein:
                day.targetProtein == null
                  ? null
                  : safeNumber(day.targetProtein),
              targetCarbohydrates:
                day.targetCarbohydrates == null
                  ? null
                  : safeNumber(day.targetCarbohydrates),
              targetFat:
                day.targetFat == null
                  ? null
                  : safeNumber(day.targetFat),
            }))
            .sort((a, b) => a.date.localeCompare(b.date))
        : [];

      const safeTopFoods = Array.isArray(result.topFoods)
        ? result.topFoods
            .filter(
              (food): food is TopFood =>
                food !== null &&
                typeof food === 'object' &&
                typeof food.foodName === 'string',
            )
            .map((food) => ({
              ...food,
              quantityGrams: safeNumber(food.quantityGrams),
              occurrences: safeNumber(food.occurrences),
            }))
        : [];

      setData({
        startDate:
          typeof result.startDate === 'string'
            ? result.startDate
            : new Date().toISOString().slice(0, 10),
        endDate:
          typeof result.endDate === 'string'
            ? result.endDate
            : new Date().toISOString().slice(0, 10),
        totalDays: safeNumber(result.totalDays) || days,
        trackedDays: safeNumber(result.trackedDays),
        daysWithCalorieGoal: safeNumber(result.daysWithCalorieGoal),
        daysWithinCalorieGoal: safeNumber(result.daysWithinCalorieGoal),
        goalCompliancePercentage: safeNumber(
          result.goalCompliancePercentage,
        ),
        averageCalories: safeNumber(result.averageCalories),
        averageProtein: safeNumber(result.averageProtein),
        averageCarbohydrates: safeNumber(result.averageCarbohydrates),
        averageFat: safeNumber(result.averageFat),
        topFoods: safeTopFoods,
        dailyData: safeDailyData,
      });

      setSelectedDayIndex(null);
    } catch (err) {
      setError(
        err instanceof Error
          ? err.message
          : 'Nu am putut încărca statisticile.',
      );
    } finally {
      setLoading(false);
    }
  }, [token, days]);

  useEffect(() => {
    let cancelled = false;

    Promise.resolve().then(() => {
      if (!cancelled) {
        loadStatistics();
      }
    });

    return () => {
      cancelled = true;
    };
  }, [loadStatistics]);

  const dailyData = data?.dailyData ?? [];

  const maxCalories = Math.max(
    1,
    ...dailyData.map((day) => day.consumedCalories),
  );

  const chartWidth = Math.max(260, screenWidth - 100);
  const chartHeight = 190;
  const chartPaddingLeft = 38;
  const chartPaddingRight = 10;
  const chartPaddingTop = 15;
  const chartPaddingBottom = 30;

  const plotWidth = chartWidth - chartPaddingLeft - chartPaddingRight;
  const plotHeight = chartHeight - chartPaddingTop - chartPaddingBottom;

  const linePoints = dailyData.map((day, index) => {
    const x =
      chartPaddingLeft +
      (dailyData.length <= 1
        ? 0
        : (index / (dailyData.length - 1)) * plotWidth);

    const y =
      chartPaddingTop +
      plotHeight -
      (day.consumedCalories / maxCalories) * plotHeight;

    return { x, y, day };
  });

  const polylinePoints = linePoints
    .map((point) => `${point.x},${point.y}`)
    .join(' ');

  const selectedDay =
    selectedDayIndex !== null
      ? dailyData[selectedDayIndex] ?? null
      : null;

  const labelIndexes =
    days === 30
      ? [0, 5, 10, 15, 20, 25, 29]
      : [0, 1, 2, 3, 4, 5, 6];

  const barWidth = Math.min(
    24,
    Math.max(12, ((screenWidth - 100) / 7) * 0.48),
  );

  return (
    <View style={styles.container}>
      <View style={styles.header}>
        <View>
          <Text style={styles.title}>Statistici nutriționale</Text>
          <Text style={styles.subtitle}>
            Evoluția alimentației tale
          </Text>
        </View>
      </View>

      <View style={styles.rangeSelector}>
        {([7, 30] as const).map((value) => (
          <Pressable
            key={value}
            onPress={() => {
              setDays(value);
              setSelectedDayIndex(null);
            }}
            style={[
              styles.rangeButton,
              days === value && styles.rangeButtonActive,
            ]}
          >
            <Text
              style={[
                styles.rangeText,
                days === value && styles.rangeTextActive,
              ]}
            >
              {value} zile
            </Text>
          </Pressable>
        ))}
      </View>

      {loading ? (
        <ActivityIndicator
          size="large"
          color="#16A34A"
          style={styles.loader}
        />
      ) : error ? (
        <View style={styles.errorCard}>
          <Text style={styles.errorText}>{error}</Text>
          <Pressable onPress={loadStatistics}>
            <Text style={styles.retry}>Încearcă din nou</Text>
          </Pressable>
        </View>
      ) : data ? (
        <>
          <View style={styles.trackingCard}>
            <View>
              <Text style={styles.trackingValue}>
                {data.trackedDays}/{data.totalDays}
              </Text>
              <Text style={styles.trackingLabel}>
                zile monitorizate
              </Text>
            </View>

            <View style={styles.trackingDivider} />

            <View>
              <Text style={styles.trackingValue}>
                {formatNumber(data.goalCompliancePercentage)}%
              </Text>
              <Text style={styles.trackingLabel}>
                respectarea obiectivului
              </Text>
            </View>
          </View>

          <Text style={styles.sectionTitle}>Medii zilnice</Text>

          <View style={styles.metricsGrid}>
            <View style={styles.metricCard}>
              <Text style={styles.metricLabel}>Calorii</Text>
              <Text style={styles.metricValue}>
                {formatNumber(data.averageCalories)}
              </Text>
              <Text style={styles.metricUnit}>kcal / zi</Text>
            </View>

            <View style={styles.metricCard}>
              <Text style={styles.metricLabel}>Proteine</Text>
              <Text style={styles.metricValue}>
                {formatNumber(data.averageProtein)}
              </Text>
              <Text style={styles.metricUnit}>g / zi</Text>
            </View>

            <View style={styles.metricCard}>
              <Text style={styles.metricLabel}>Carbohidrați</Text>
              <Text style={styles.metricValue}>
                {formatNumber(data.averageCarbohydrates)}
              </Text>
              <Text style={styles.metricUnit}>g / zi</Text>
            </View>

            <View style={styles.metricCard}>
              <Text style={styles.metricLabel}>Grăsimi</Text>
              <Text style={styles.metricValue}>
                {formatNumber(data.averageFat)}
              </Text>
              <Text style={styles.metricUnit}>g / zi</Text>
            </View>
          </View>

          <Text style={styles.sectionTitle}>Consumul caloric zilnic</Text>

          <View style={styles.chartCard}>
            {dailyData.length === 0 ? (
              <Text style={styles.emptyText}>
                Nu există încă date pentru această perioadă.
              </Text>
            ) : days === 7 ? (
              <View style={styles.weekChart}>
                {dailyData.map((day) => {
                  const height =
                    day.consumedCalories > 0
                      ? Math.max(
                          3,
                          (day.consumedCalories / maxCalories) * 125,
                        )
                      : 0;

                  return (
                    <View key={day.date} style={styles.weekBarColumn}>
                      <Text style={styles.weekBarValue}>
                        {formatNumber(day.consumedCalories)}
                      </Text>

                      <View style={styles.weekBarArea}>
                        <View
                          style={[
                            styles.bar,
                            {
                              height,
                              width: barWidth,
                            },
                          ]}
                        />
                      </View>

                      <Text style={styles.weekBarDate}>
                        {formatDay(day.date)}
                      </Text>
                    </View>
                  );
                })}
              </View>
            ) : (
              <View style={styles.lineChartContainer}>
                {selectedDay && (
                  <View style={styles.selectedDayCard}>
                    <Text style={styles.selectedDayDate}>
                      {formatFullDay(selectedDay.date)}
                    </Text>
                    <Text style={styles.selectedDayCalories}>
                      {formatNumber(selectedDay.consumedCalories)} kcal
                    </Text>
                    <Text style={styles.selectedDayLabel}>
                      Calorii consumate
                    </Text>
                  </View>
                )}

                <Svg
                  width="100%"
                  height={chartHeight}
                  viewBox={`0 0 ${chartWidth} ${chartHeight}`}
                >
                  {[0, 0.5, 1].map((fraction) => {
                    const y =
                      chartPaddingTop + plotHeight * fraction;

                    return (
                      <Line
                        key={fraction}
                        x1={chartPaddingLeft}
                        y1={y}
                        x2={chartWidth - chartPaddingRight}
                        y2={y}
                        stroke="#E2E8F0"
                        strokeWidth={1}
                        strokeDasharray="4,4"
                      />
                    );
                  })}

                  <Polyline
                    points={polylinePoints}
                    fill="none"
                    stroke="#16A34A"
                    strokeWidth={2.5}
                    strokeLinejoin="round"
                    strokeLinecap="round"
                  />

                  {linePoints.map((point, index) => {
                    const isSelected = selectedDayIndex === index;

                    return (
                      <Circle
                        key={point.day.date}
                        cx={point.x}
                        cy={point.y}
                        r={isSelected ? 6 : 3.5}
                        fill={isSelected ? '#0F172A' : '#16A34A'}
                        stroke="#FFFFFF"
                        strokeWidth={isSelected ? 2 : 0}
                        onPress={() => setSelectedDayIndex(index)}
                      />
                    );
                  })}
                </Svg>

                <View style={styles.lineLabels}>
                  {labelIndexes.map((index) => {
                    const day = dailyData[index];

                    if (!day) return null;

                    return (
                      <Text key={day.date} style={styles.lineDate}>
                        {formatDay(day.date)}
                      </Text>
                    );
                  })}
                </View>

                <Text style={styles.tapHint}>
                  Apasă pe un punct pentru detalii
                </Text>

                <View style={styles.lineLegend}>
                  <View style={styles.legendDot} />
                  <Text style={styles.legendText}>
                    Calorii consumate
                  </Text>
                </View>
              </View>
            )}
          </View>

          <Text style={styles.sectionTitle}>
            Alimente consumate frecvent
          </Text>

          <View style={styles.foodCard}>
            {data.topFoods.length === 0 ? (
              <Text style={styles.emptyText}>
                Nu există suficiente date pentru această perioadă.
              </Text>
            ) : (
              data.topFoods.slice(0, 5).map((food, index) => (
                <View
                  key={`${food.foodName}-${index}`}
                  style={styles.foodRow}
                >
                  <View style={styles.foodRank}>
                    <Text style={styles.foodRankText}>
                      {index + 1}
                    </Text>
                  </View>

                  <View style={styles.foodInfo}>
                    <Text style={styles.foodName}>
                      {food.foodName}
                    </Text>
                    <Text style={styles.foodMeta}>
                      {food.occurrences} apariții
                    </Text>
                  </View>

                  <Text style={styles.foodQuantity}>
                    {formatNumber(food.quantityGrams)} g
                  </Text>
                </View>
              ))
            )}
          </View>

          <Text style={styles.periodText}>
            Perioada: {formatDay(data.startDate)} – {formatDay(data.endDate)}
          </Text>
        </>
      ) : null}
    </View>
  );
}

const styles = StyleSheet.create({
  container: { marginTop: 24 },
  header: { marginBottom: 15 },
  title: { fontSize: 21, fontWeight: '800', color: '#0F172A' },
  subtitle: { color: '#64748B', marginTop: 4, fontSize: 13 },

  rangeSelector: {
    flexDirection: 'row',
    backgroundColor: '#E2E8F0',
    borderRadius: 12,
    padding: 4,
    marginBottom: 16,
  },
  rangeButton: {
    flex: 1,
    alignItems: 'center',
    paddingVertical: 10,
    borderRadius: 9,
  },
  rangeButtonActive: { backgroundColor: '#FFFFFF' },
  rangeText: { color: '#64748B', fontWeight: '600' },
  rangeTextActive: { color: '#0F172A' },

  loader: { marginVertical: 35 },
  errorCard: {
    backgroundColor: '#FEE2E2',
    padding: 15,
    borderRadius: 12,
  },
  errorText: { color: '#991B1B' },
  retry: { color: '#991B1B', fontWeight: '700', marginTop: 10 },

  trackingCard: {
    backgroundColor: '#0F172A',
    borderRadius: 16,
    padding: 18,
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-around',
    marginBottom: 22,
  },
  trackingValue: {
    color: '#FFFFFF',
    fontSize: 25,
    fontWeight: '800',
  },
  trackingLabel: { color: '#CBD5E1', fontSize: 11, marginTop: 4 },
  trackingDivider: { width: 1, height: 45, backgroundColor: '#475569' },

  sectionTitle: {
    color: '#0F172A',
    fontSize: 17,
    fontWeight: '800',
    marginBottom: 12,
    marginTop: 5,
  },

  metricsGrid: {
    flexDirection: 'row',
    flexWrap: 'wrap',
    gap: 10,
    marginBottom: 20,
  },
  metricCard: {
    width: '48%',
    flexGrow: 1,
    backgroundColor: '#FFFFFF',
    padding: 15,
    borderRadius: 14,
  },
  metricLabel: { color: '#64748B', fontSize: 12 },
  metricValue: {
    color: '#0F172A',
    fontSize: 25,
    fontWeight: '800',
    marginTop: 7,
  },
  metricUnit: { color: '#94A3B8', fontSize: 11, marginTop: 2 },

  chartCard: {
    backgroundColor: '#FFFFFF',
    borderRadius: 14,
    padding: 12,
    marginBottom: 20,
  },

  weekChart: {
    flexDirection: 'row',
    alignItems: 'flex-end',
    justifyContent: 'space-between',
    width: '100%',
  },
  weekBarColumn: {
    flex: 1,
    alignItems: 'center',
    minWidth: 0,
  },
  weekBarValue: {
    fontSize: 8,
    color: '#64748B',
    marginBottom: 5,
  },
  weekBarArea: {
    height: 125,
    justifyContent: 'flex-end',
    alignItems: 'center',
  },
  bar: {
    backgroundColor: '#16A34A',
    borderTopLeftRadius: 5,
    borderTopRightRadius: 5,
  },
  weekBarDate: {
    fontSize: 9,
    color: '#64748B',
    marginTop: 7,
  },

  lineChartContainer: {
    width: '100%',
  },
  selectedDayCard: {
    backgroundColor: '#F0FDF4',
    borderRadius: 10,
    padding: 12,
    marginBottom: 12,
    alignItems: 'center',
  },
  selectedDayDate: {
    color: '#166534',
    fontSize: 12,
    fontWeight: '600',
  },
  selectedDayCalories: {
    color: '#14532D',
    fontSize: 23,
    fontWeight: '800',
    marginTop: 3,
  },
  selectedDayLabel: {
    color: '#64748B',
    fontSize: 11,
    marginTop: 2,
  },
  lineLabels: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    paddingLeft: 36,
    paddingRight: 4,
    marginTop: 1,
  },
  lineDate: {
    color: '#64748B',
    fontSize: 9,
  },
  tapHint: {
    textAlign: 'center',
    color: '#94A3B8',
    fontSize: 10,
    marginTop: 8,
  },
  lineLegend: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'center',
    marginTop: 12,
    gap: 6,
  },
  legendDot: {
    width: 8,
    height: 8,
    borderRadius: 4,
    backgroundColor: '#16A34A',
  },
  legendText: {
    color: '#64748B',
    fontSize: 11,
  },

  foodCard: {
    backgroundColor: '#FFFFFF',
    borderRadius: 14,
    paddingHorizontal: 15,
  },
  foodRow: {
    flexDirection: 'row',
    alignItems: 'center',
    paddingVertical: 13,
    borderBottomWidth: 1,
    borderBottomColor: '#F1F5F9',
  },
  foodRank: {
    width: 28,
    height: 28,
    borderRadius: 9,
    backgroundColor: '#DCFCE7',
    alignItems: 'center',
    justifyContent: 'center',
    marginRight: 11,
  },
  foodRankText: { color: '#15803D', fontWeight: '800' },
  foodInfo: { flex: 1 },
  foodName: { color: '#0F172A', fontWeight: '700', fontSize: 13 },
  foodMeta: { color: '#94A3B8', fontSize: 11, marginTop: 3 },
  foodQuantity: { color: '#334155', fontWeight: '700', fontSize: 12 },

  emptyText: { color: '#64748B', paddingVertical: 10 },
  periodText: {
    color: '#94A3B8',
    fontSize: 11,
    textAlign: 'center',
    marginTop: 15,
  },
});
