import React, { useCallback, useState } from 'react';
import {
  ActivityIndicator,
  Pressable,
  ScrollView,
  StyleSheet,
  Text,
  TextInput,
  View,
} from 'react-native';
import { useFocusEffect } from 'expo-router';
import { SafeAreaView } from 'react-native-safe-area-context';
import Svg, {
  Circle,
  Line,
  Polyline,
  Text as SvgText,
} from 'react-native-svg';

import { apiRequest } from '@/api/client';
import { useAuth } from '@/contexts/AuthContext';

type WeightEntry = {
  id: number;
  weightKg: number;
  measurementDate: string;
  createdAt: string;
};

function getTodayDate() {
  const today = new Date();
  const year = today.getFullYear();
  const month = String(today.getMonth() + 1).padStart(2, '0');
  const day = String(today.getDate()).padStart(2, '0');

  return `${year}-${month}-${day}`;
}

function formatDate(date: string) {
  const [year, month, day] = date.split('-');
  return `${day}.${month}.${year}`;
}

function formatWeight(weight: number) {
  return Number(weight).toFixed(2).replace('.', ',');
}

function validateMeasurement(weight: string, date: string) {
  const normalizedWeight = weight.trim().replace(',', '.');
  const numericWeight = Number(normalizedWeight);

  if (!normalizedWeight || !Number.isFinite(numericWeight)) {
    return 'Introdu o greutate validă.';
  }

  if (numericWeight < 30 || numericWeight > 300) {
    return 'Greutatea trebuie să fie între 30 și 300 kg.';
  }

  if (!/^\d{4}-\d{2}-\d{2}$/.test(date)) {
    return 'Data trebuie introdusă în formatul AAAA-LL-ZZ.';
  }

  const [year, month, day] = date.split('-').map(Number);
  const parsedDate = new Date(year, month - 1, day);

  if (
    parsedDate.getFullYear() !== year ||
    parsedDate.getMonth() !== month - 1 ||
    parsedDate.getDate() !== day
  ) {
    return 'Data introdusă nu este validă.';
  }

  if (date > getTodayDate()) {
    return 'Data nu poate fi în viitor.';
  }

  return null;
}

function WeightChart({ entries }: { entries: WeightEntry[] }) {
  const sortedEntries = [...entries].sort((a, b) => {
    const dateComparison = a.measurementDate.localeCompare(
      b.measurementDate
    );

    return dateComparison !== 0
      ? dateComparison
      : a.id - b.id;
  });

  if (sortedEntries.length === 0) {
    return null;
  }

  const values = sortedEntries.map((entry) => entry.weightKg);
  const minWeight = Math.min(...values);
  const maxWeight = Math.max(...values);

  const range = maxWeight - minWeight;
  const chartMin = minWeight - (range === 0 ? 1 : range * 0.2);
  const chartMax = maxWeight + (range === 0 ? 1 : range * 0.2);

  const chartWidth = 320;
  const chartHeight = 200;

  const left = 38;
  const right = 300;
  const top = 20;
  const bottom = 145;

  const xStep =
    sortedEntries.length > 1
      ? (right - left) / (sortedEntries.length - 1)
      : 0;

  const points = sortedEntries.map((entry, index) => {
    const x =
      sortedEntries.length === 1
        ? (left + right) / 2
        : left + index * xStep;

    const y =
      bottom -
      ((entry.weightKg - chartMin) / (chartMax - chartMin)) *
        (bottom - top);

    return { x, y, entry };
  });

  const polylinePoints = points
    .map((point) => `${point.x},${point.y}`)
    .join(' ');

  const firstEntry = sortedEntries[0];
  const lastEntry = sortedEntries[sortedEntries.length - 1];

  return (
    <View style={styles.chartContainer}>
      <Svg
        width="100%"
        height={200}
        viewBox={`0 0 ${chartWidth} ${chartHeight}`}
      >
        {[0, 1, 2, 3].map((index) => {
          const y = top + (index * (bottom - top)) / 3;
          const value =
            chartMax - (index * (chartMax - chartMin)) / 3;

          return (
            <React.Fragment key={index}>
              <Line
                x1={left}
                y1={y}
                x2={right}
                y2={y}
                stroke="#E8EDE9"
                strokeWidth={1}
                strokeDasharray="4 4"
              />
              <SvgText
                x={left - 7}
                y={y + 4}
                fontSize={10}
                fill="#77817B"
                textAnchor="end"
              >
                {formatWeight(value)}
              </SvgText>
            </React.Fragment>
          );
        })}

        {points.length > 1 && (
          <Polyline
            points={polylinePoints}
            fill="none"
            stroke="#16A36A"
            strokeWidth={3}
            strokeLinecap="round"
            strokeLinejoin="round"
          />
        )}

        {points.map((point) => (
          <Circle
            key={point.entry.id}
            cx={point.x}
            cy={point.y}
            r={5}
            fill="#FFFFFF"
            stroke="#16A36A"
            strokeWidth={3}
          />
        ))}

        <SvgText
          x={left}
          y={177}
          fontSize={10}
          fill="#77817B"
          textAnchor="start"
        >
          {formatDate(firstEntry.measurementDate)}
        </SvgText>

        <SvgText
          x={right}
          y={177}
          fontSize={10}
          fill="#77817B"
          textAnchor="end"
        >
          {formatDate(lastEntry.measurementDate)}
        </SvgText>
      </Svg>

      <Text style={styles.chartHint}>
        {sortedEntries.length === 1
          ? 'Adaugă mai multe măsurători pentru a vedea evoluția.'
          : `${sortedEntries.length} măsurători înregistrate`}
      </Text>
    </View>
  );
}

export default function ProgressScreen() {
  const { session } = useAuth();
  const accessToken = session?.accessToken;

  const [history, setHistory] = useState<WeightEntry[]>([]);

  const [weight, setWeight] = useState('');
  const [measurementDate, setMeasurementDate] = useState(getTodayDate());

  const [editingId, setEditingId] = useState<number | null>(null);
  const [editWeight, setEditWeight] = useState('');
  const [editDate, setEditDate] = useState('');

  const [isLoading, setIsLoading] = useState(true);
  const [isSaving, setIsSaving] = useState(false);
  const [deletingId, setDeletingId] = useState<number | null>(null);
  const [confirmDeleteId, setConfirmDeleteId] = useState<number | null>(null);

  const [error, setError] = useState<string | null>(null);
  const [success, setSuccess] = useState<string | null>(null);

  const loadHistory = useCallback(async () => {
    if (!accessToken) return;

    setIsLoading(true);
    setError(null);

    try {
      const response = await apiRequest<WeightEntry[]>('/api/weight', {
        token: accessToken,
      });

      setHistory(response);
    } catch (err) {
      setError(
        err instanceof Error
          ? err.message
          : 'Nu am putut încărca istoricul greutății.'
      );
    } finally {
      setIsLoading(false);
    }
  }, [accessToken]);

  useFocusEffect(
    useCallback(() => {
      void loadHistory();
    }, [loadHistory])
  );

  function startEditing(entry: WeightEntry) {
    setEditingId(entry.id);
    setEditWeight(String(entry.weightKg));
    setEditDate(entry.measurementDate);
    setConfirmDeleteId(null);
    setError(null);
    setSuccess(null);
  }

  function cancelEditing() {
    setEditingId(null);
    setEditWeight('');
    setEditDate('');
  }

  async function handleSave() {
    if (!accessToken) return;

    const validationError = validateMeasurement(
      weight,
      measurementDate
    );

    if (validationError) {
      setError(validationError);
      return;
    }

    setIsSaving(true);
    setError(null);
    setSuccess(null);

    try {
      await apiRequest<WeightEntry>('/api/weight', {
        method: 'POST',
        token: accessToken,
        body: JSON.stringify({
          weightKg: Number(weight.trim().replace(',', '.')),
          measurementDate,
        }),
      });

      setWeight('');
      setMeasurementDate(getTodayDate());
      setSuccess('Greutatea a fost înregistrată cu succes.');

      await loadHistory();
    } catch (err) {
      setError(
        err instanceof Error
          ? err.message
          : 'Nu am putut salva greutatea.'
      );
    } finally {
      setIsSaving(false);
    }
  }

  async function handleUpdate(id: number) {
    if (!accessToken) return;

    const validationError = validateMeasurement(
      editWeight,
      editDate
    );

    if (validationError) {
      setError(validationError);
      return;
    }

    setIsSaving(true);
    setError(null);
    setSuccess(null);

    try {
      await apiRequest<WeightEntry>(`/api/weight/${id}`, {
        method: 'PUT',
        token: accessToken,
        body: JSON.stringify({
          weightKg: Number(editWeight.trim().replace(',', '.')),
          measurementDate: editDate,
        }),
      });

      cancelEditing();
      setSuccess('Înregistrarea a fost actualizată cu succes.');

      await loadHistory();
    } catch (err) {
      setError(
        err instanceof Error
          ? err.message
          : 'Nu am putut actualiza înregistrarea.'
      );
    } finally {
      setIsSaving(false);
    }
  }

  async function handleDelete(id: number) {
    if (!accessToken) return;

    setDeletingId(id);
    setError(null);
    setSuccess(null);

    try {
      await apiRequest<void>(`/api/weight/${id}`, {
        method: 'DELETE',
        token: accessToken,
      });

      setConfirmDeleteId(null);

      if (editingId === id) {
        cancelEditing();
      }

      setSuccess('Înregistrarea a fost ștearsă.');

      await loadHistory();
    } catch (err) {
      setError(
        err instanceof Error
          ? err.message
          : 'Nu am putut șterge înregistrarea.'
      );
    } finally {
      setDeletingId(null);
    }
  }

  const sortedHistory = [...history].sort((a, b) => {
    const dateComparison = a.measurementDate.localeCompare(
      b.measurementDate
    );

    return dateComparison !== 0
      ? dateComparison
      : a.id - b.id;
  });

  const initialEntry =
    sortedHistory.length > 0 ? sortedHistory[0] : null;

  const latestEntry =
    sortedHistory.length > 0
      ? sortedHistory[sortedHistory.length - 1]
      : null;

  const weights = sortedHistory.map((entry) => entry.weightKg);

  const minimumWeight =
    weights.length > 0 ? Math.min(...weights) : null;

  const maximumWeight =
    weights.length > 0 ? Math.max(...weights) : null;

  const totalChange =
    initialEntry && latestEntry
      ? latestEntry.weightKg - initialEntry.weightKg
      : null;

  return (
    <SafeAreaView style={styles.container} edges={['top']}>
      <ScrollView
        contentContainerStyle={styles.content}
        showsVerticalScrollIndicator={false}
      >
        <Text style={styles.title}>Progresul tău</Text>
        <Text style={styles.subtitle}>
          Urmărește evoluția greutății și rezultatele obținute.
        </Text>

        <View style={styles.latestCard}>
          <Text style={styles.cardLabel}>ULTIMA GREUTATE</Text>

          {isLoading ? (
            <ActivityIndicator color="#FFFFFF" />
          ) : latestEntry ? (
            <>
              <View style={styles.latestValueRow}>
                <Text style={styles.latestValue}>
                  {formatWeight(latestEntry.weightKg)}
                </Text>
                <Text style={styles.latestUnit}>kg</Text>
              </View>

              <Text style={styles.latestDate}>
                Înregistrată la {formatDate(latestEntry.measurementDate)}
              </Text>
            </>
          ) : (
            <Text style={styles.emptyLatest}>
              Nu ai înregistrat încă nicio greutate.
            </Text>
          )}
        </View>

        {!isLoading && history.length > 0 && (
          <>
            <Text style={styles.sectionTitle}>Statisticile tale</Text>

            <View style={styles.statsGrid}>
              <View style={styles.statCard}>
                <Text style={styles.statLabel}>Inițială</Text>
                <Text style={styles.statValue}>
                  {formatWeight(initialEntry!.weightKg)}
                </Text>
                <Text style={styles.statUnit}>kg</Text>
              </View>

              <View style={styles.statCard}>
                <Text style={styles.statLabel}>Actuală</Text>
                <Text style={styles.statValue}>
                  {formatWeight(latestEntry!.weightKg)}
                </Text>
                <Text style={styles.statUnit}>kg</Text>
              </View>

              <View style={styles.statCard}>
                <Text style={styles.statLabel}>Diferență</Text>
                <Text
                  style={[
                    styles.statValue,
                    totalChange !== null && totalChange > 0
                      ? styles.positiveValue
                      : totalChange !== null && totalChange < 0
                        ? styles.negativeValue
                        : null,
                  ]}
                >
                  {totalChange !== null && totalChange > 0 ? '+' : ''}
                  {formatWeight(totalChange ?? 0)}
                </Text>
                <Text style={styles.statUnit}>kg</Text>
              </View>

              <View style={styles.statCard}>
                <Text style={styles.statLabel}>Minimă</Text>
                <Text style={styles.statValue}>
                  {formatWeight(minimumWeight!)}
                </Text>
                <Text style={styles.statUnit}>kg</Text>
              </View>

              <View style={styles.statCard}>
                <Text style={styles.statLabel}>Maximă</Text>
                <Text style={styles.statValue}>
                  {formatWeight(maximumWeight!)}
                </Text>
                <Text style={styles.statUnit}>kg</Text>
              </View>
            </View>

            <View style={styles.card}>
              <Text style={styles.sectionTitle}>
                Evoluția greutății
              </Text>

              <WeightChart entries={history} />
            </View>
          </>
        )}

        <View style={styles.card}>
          <Text style={styles.sectionTitle}>Adaugă greutatea</Text>

          <Text style={styles.inputLabel}>Greutate (kg)</Text>

          <TextInput
            style={styles.input}
            value={weight}
            onChangeText={setWeight}
            placeholder="Ex: 86.5"
            keyboardType="decimal-pad"
            maxLength={6}
          />

          <Text style={styles.inputLabel}>Data măsurătorii</Text>

          <TextInput
            style={styles.input}
            value={measurementDate}
            onChangeText={setMeasurementDate}
            placeholder="AAAA-LL-ZZ"
            keyboardType="numbers-and-punctuation"
            maxLength={10}
          />

          <Pressable
            style={({ pressed }) => [
              styles.saveButton,
              pressed && styles.buttonPressed,
              isSaving && styles.buttonDisabled,
            ]}
            onPress={handleSave}
            disabled={isSaving}
          >
            {isSaving ? (
              <ActivityIndicator color="#FFFFFF" />
            ) : (
              <Text style={styles.saveButtonText}>
                Salvează greutatea
              </Text>
            )}
          </Pressable>
        </View>

        {error && (
          <View style={styles.errorBox}>
            <Text style={styles.errorText}>{error}</Text>
          </View>
        )}

        {success && (
          <View style={styles.successBox}>
            <Text style={styles.successText}>{success}</Text>
          </View>
        )}

        <View style={styles.historyHeader}>
          <Text style={styles.sectionTitle}>Istoricul greutății</Text>

          <Text style={styles.countText}>
            {history.length}{' '}
            {history.length === 1
              ? 'măsurătoare'
              : 'măsurători'}
          </Text>
        </View>

        {isLoading ? (
          <ActivityIndicator
            size="large"
            color="#16A36A"
            style={styles.loader}
          />
        ) : history.length === 0 ? (
          <View style={styles.emptyCard}>
            <Text style={styles.emptyTitle}>
              Istoricul este gol
            </Text>
            <Text style={styles.emptyText}>
              Adaugă prima măsurătoare pentru a începe să-ți urmărești
              progresul.
            </Text>
          </View>
        ) : (
          [...history]
            .sort((a, b) => {
              const dateComparison = b.measurementDate.localeCompare(
                a.measurementDate
              );

              return dateComparison !== 0
                ? dateComparison
                : b.id - a.id;
            })
            .map((entry) => (
              <View key={entry.id} style={styles.historyItem}>
                {editingId === entry.id ? (
                  <View style={styles.editContainer}>
                    <Text style={styles.editTitle}>
                      Editează măsurătoarea
                    </Text>

                    <Text style={styles.inputLabel}>
                      Greutate (kg)
                    </Text>

                    <TextInput
                      style={styles.input}
                      value={editWeight}
                      onChangeText={setEditWeight}
                      keyboardType="decimal-pad"
                      maxLength={6}
                    />

                    <Text style={styles.inputLabel}>
                      Data măsurătorii
                    </Text>

                    <TextInput
                      style={styles.input}
                      value={editDate}
                      onChangeText={setEditDate}
                      placeholder="AAAA-LL-ZZ"
                      keyboardType="numbers-and-punctuation"
                      maxLength={10}
                    />

                    <View style={styles.editActions}>
                      <Pressable
                        onPress={cancelEditing}
                        style={styles.cancelButton}
                        disabled={isSaving}
                      >
                        <Text style={styles.cancelText}>
                          Anulează
                        </Text>
                      </Pressable>

                      <Pressable
                        onPress={() => void handleUpdate(entry.id)}
                        style={[
                          styles.updateButton,
                          isSaving && styles.buttonDisabled,
                        ]}
                        disabled={isSaving}
                      >
                        {isSaving ? (
                          <ActivityIndicator
                            color="#FFFFFF"
                            size="small"
                          />
                        ) : (
                          <Text style={styles.updateText}>
                            Salvează
                          </Text>
                        )}
                      </Pressable>
                    </View>
                  </View>
                ) : (
                  <>
                    <View style={styles.historyInfo}>
                      <Text style={styles.historyWeight}>
                        {formatWeight(entry.weightKg)} kg
                      </Text>

                      <Text style={styles.historyDate}>
                        {formatDate(entry.measurementDate)}
                      </Text>
                    </View>

                    {confirmDeleteId === entry.id ? (
                      <View style={styles.confirmActions}>
                        <Pressable
                          onPress={() => setConfirmDeleteId(null)}
                          style={styles.cancelButton}
                        >
                          <Text style={styles.cancelText}>
                            Anulează
                          </Text>
                        </Pressable>

                        <Pressable
                          onPress={() => void handleDelete(entry.id)}
                          disabled={deletingId !== null}
                          style={styles.confirmButton}
                        >
                          {deletingId === entry.id ? (
                            <ActivityIndicator
                              color="#FFFFFF"
                              size="small"
                            />
                          ) : (
                            <Text style={styles.confirmText}>
                              Șterge
                            </Text>
                          )}
                        </Pressable>
                      </View>
                    ) : (
                      <View style={styles.historyActions}>
                        <Pressable
                          onPress={() => startEditing(entry)}
                          style={styles.editButton}
                          disabled={deletingId !== null || isSaving}
                        >
                          <Text style={styles.editButtonText}>
                            Editează
                          </Text>
                        </Pressable>

                        <Pressable
                          onPress={() => setConfirmDeleteId(entry.id)}
                          style={styles.deleteButton}
                          disabled={deletingId !== null || isSaving}
                        >
                          <Text style={styles.deleteText}>
                            Șterge
                          </Text>
                        </Pressable>
                      </View>
                    )}
                  </>
                )}
              </View>
            ))
        )}
      </ScrollView>
    </SafeAreaView>
  );
}

const styles = StyleSheet.create({
  container: {
    flex: 1,
    backgroundColor: '#F6F8F7',
  },
  content: {
    width: '100%',
    maxWidth: 720,
    alignSelf: 'center',
    padding: 20,
    paddingBottom: 40,
    gap: 14,
  },
  title: {
    fontSize: 28,
    fontWeight: '800',
    color: '#202923',
  },
  subtitle: {
    fontSize: 14,
    color: '#77817B',
    lineHeight: 21,
  },
  latestCard: {
    backgroundColor: '#16A36A',
    borderRadius: 18,
    padding: 22,
    gap: 8,
    marginTop: 6,
  },
  cardLabel: {
    fontSize: 12,
    fontWeight: '700',
    color: '#DDF5E9',
    letterSpacing: 1,
  },
  latestValueRow: {
    flexDirection: 'row',
    alignItems: 'baseline',
    gap: 7,
  },
  latestValue: {
    fontSize: 38,
    fontWeight: '800',
    color: '#FFFFFF',
  },
  latestUnit: {
    fontSize: 17,
    fontWeight: '600',
    color: '#FFFFFF',
  },
  latestDate: {
    fontSize: 13,
    color: '#E4F8ED',
  },
  emptyLatest: {
    color: '#FFFFFF',
    fontSize: 14,
  },
  card: {
    backgroundColor: '#FFFFFF',
    borderRadius: 16,
    borderWidth: 1,
    borderColor: '#E8EDE9',
    padding: 20,
    gap: 10,
  },
  sectionTitle: {
    fontSize: 18,
    fontWeight: '700',
    color: '#202923',
  },
  statsGrid: {
    flexDirection: 'row',
    flexWrap: 'wrap',
    gap: 10,
  },
  statCard: {
    flexGrow: 1,
    flexBasis: '30%',
    minWidth: 95,
    backgroundColor: '#FFFFFF',
    borderRadius: 13,
    borderWidth: 1,
    borderColor: '#E8EDE9',
    padding: 13,
    gap: 4,
  },
  statLabel: {
    fontSize: 11,
    color: '#77817B',
    fontWeight: '600',
  },
  statValue: {
    fontSize: 19,
    color: '#202923',
    fontWeight: '800',
  },
  statUnit: {
    fontSize: 11,
    color: '#77817B',
  },
  positiveValue: {
    color: '#16A36A',
  },
  negativeValue: {
    color: '#DC2626',
  },
  chartContainer: {
    width: '100%',
    marginTop: 5,
  },
  chartHint: {
    textAlign: 'center',
    color: '#77817B',
    fontSize: 11,
    marginTop: 3,
  },
  inputLabel: {
    fontSize: 13,
    fontWeight: '600',
    color: '#536159',
    marginTop: 5,
  },
  input: {
    backgroundColor: '#F8FAF9',
    borderWidth: 1,
    borderColor: '#E1E8E3',
    borderRadius: 10,
    paddingHorizontal: 14,
    paddingVertical: 12,
    fontSize: 15,
    color: '#202923',
  },
  saveButton: {
    backgroundColor: '#16A36A',
    borderRadius: 11,
    padding: 15,
    alignItems: 'center',
    marginTop: 8,
    minHeight: 49,
    justifyContent: 'center',
  },
  saveButtonText: {
    color: '#FFFFFF',
    fontSize: 15,
    fontWeight: '700',
  },
  buttonPressed: {
    opacity: 0.8,
  },
  buttonDisabled: {
    opacity: 0.6,
  },
  errorBox: {
    backgroundColor: '#FEF2F2',
    borderRadius: 10,
    borderWidth: 1,
    borderColor: '#FECACA',
    padding: 12,
  },
  errorText: {
    color: '#B91C1C',
    fontSize: 13,
  },
  successBox: {
    backgroundColor: '#ECFDF5',
    borderRadius: 10,
    borderWidth: 1,
    borderColor: '#A7F3D0',
    padding: 12,
  },
  successText: {
    color: '#047857',
    fontSize: 13,
  },
  historyHeader: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'center',
    marginTop: 8,
  },
  countText: {
    fontSize: 12,
    color: '#77817B',
  },
  loader: {
    marginTop: 20,
  },
  emptyCard: {
    backgroundColor: '#FFFFFF',
    borderRadius: 16,
    padding: 22,
    alignItems: 'center',
    gap: 8,
  },
  emptyTitle: {
    fontSize: 16,
    fontWeight: '700',
    color: '#202923',
  },
  emptyText: {
    fontSize: 13,
    color: '#77817B',
    textAlign: 'center',
    lineHeight: 20,
  },
  historyItem: {
    backgroundColor: '#FFFFFF',
    borderRadius: 13,
    borderWidth: 1,
    borderColor: '#E8EDE9',
    padding: 16,
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
    gap: 10,
  },
  historyInfo: {
    gap: 4,
  },
  historyWeight: {
    fontSize: 17,
    fontWeight: '700',
    color: '#202923',
  },
  historyDate: {
    fontSize: 12,
    color: '#77817B',
  },
  historyActions: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 7,
  },
  editButton: {
    paddingHorizontal: 11,
    paddingVertical: 8,
    borderRadius: 8,
    backgroundColor: '#ECFDF5',
  },
  editButtonText: {
    color: '#047857',
    fontSize: 12,
    fontWeight: '600',
  },
  deleteButton: {
    paddingHorizontal: 12,
    paddingVertical: 8,
    borderRadius: 8,
    backgroundColor: '#FEF2F2',
  },
  deleteText: {
    color: '#DC2626',
    fontSize: 12,
    fontWeight: '600',
  },
  confirmActions: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 7,
  },
  cancelButton: {
    paddingHorizontal: 10,
    paddingVertical: 8,
  },
  cancelText: {
    color: '#536159',
    fontSize: 12,
    fontWeight: '600',
  },
  confirmButton: {
    backgroundColor: '#DC2626',
    paddingHorizontal: 12,
    paddingVertical: 8,
    borderRadius: 8,
    minWidth: 58,
    alignItems: 'center',
  },
  confirmText: {
    color: '#FFFFFF',
    fontSize: 12,
    fontWeight: '600',
  },
  editContainer: {
    flex: 1,
    gap: 8,
  },
  editTitle: {
    fontSize: 15,
    fontWeight: '700',
    color: '#202923',
    marginBottom: 3,
  },
  editActions: {
    flexDirection: 'row',
    justifyContent: 'flex-end',
    alignItems: 'center',
    gap: 10,
    marginTop: 5,
  },
  updateButton: {
    backgroundColor: '#16A36A',
    paddingHorizontal: 15,
    paddingVertical: 10,
    borderRadius: 8,
    minWidth: 90,
    alignItems: 'center',
  },
  updateText: {
    color: '#FFFFFF',
    fontSize: 12,
    fontWeight: '700',
  },
});
