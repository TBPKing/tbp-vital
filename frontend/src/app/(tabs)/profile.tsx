
import { useCallback, useEffect, useState } from 'react';
import { useFocusEffect, router } from 'expo-router';
import { File, Paths } from 'expo-file-system';
import {
  ActivityIndicator,
  Image,
  Modal,
  Pressable,
  Platform,
  StyleSheet,
  Text,
  TextInput,
  View,
  ScrollView,
} from 'react-native';
import { SafeAreaView } from 'react-native-safe-area-context';

import { API_BASE_URL, apiRequest } from '@/api/client';
import { useAuth } from '@/contexts/AuthContext';

const COLORS = {
  background: '#F6F8F7',
  card: '#FFFFFF',
  primary: '#16A36A',
  text: '#202923',
  secondary: '#77817B',
  border: '#E8EDE9',
  danger: '#DC2626',
};

type Sex = 'MALE' | 'FEMALE';

type ActivityLevel =
  | 'SEDENTARY'
  | 'LIGHT'
  | 'MODERATE'
  | 'ACTIVE'
  | 'VERY_ACTIVE';

type FitnessGoal = 'LOSE_WEIGHT' | 'MAINTAIN_WEIGHT' | 'GAIN_MUSCLE';

type ProfileResponse = {
  id: number;
  birthDate: string;
  sex: Sex;
  heightCm: number;
  weightKg: number;
  activityLevel: ActivityLevel;
  fitnessGoal: FitnessGoal;
};

type UserAccountResponse = {
  id: number;
  email: string;
  displayName: string;
  hasProfilePhoto: boolean;
  createdAt: string;
};

type ProfileForm = {
  birthDate: string;
  sex: Sex | '';
  heightCm: string;
  weightKg: string;
  activityLevel: ActivityLevel | '';
  fitnessGoal: FitnessGoal | '';
};

const INITIAL_FORM: ProfileForm = {
  birthDate: '',
  sex: '',
  heightCm: '',
  weightKg: '',
  activityLevel: '',
  fitnessGoal: '',
};

const ACTIVITY_OPTIONS: {
  value: ActivityLevel;
  label: string;
  description: string;
}[] = [
  {
    value: 'SEDENTARY',
    label: 'Sedentar',
    description: 'Puțină mișcare, fără sport regulat',
  },
  {
    value: 'LIGHT',
    label: 'Ușor activ',
    description: 'Sport sau mișcare de 1–3 ori pe săptămână',
  },
  {
    value: 'MODERATE',
    label: 'Moderat activ',
    description: 'Sport de 3–5 ori pe săptămână',
  },
  {
    value: 'ACTIVE',
    label: 'Activ',
    description: 'Sport intens de 6–7 ori pe săptămână',
  },
  {
    value: 'VERY_ACTIVE',
    label: 'Foarte activ',
    description: 'Antrenamente intense și activitate fizică ridicată',
  },
];

const GOAL_OPTIONS: {
  value: FitnessGoal;
  label: string;
  description: string;
}[] = [
  {
    value: 'LOSE_WEIGHT',
    label: 'Slăbire',
    description: 'Reducerea greutății corporale',
  },
  {
    value: 'MAINTAIN_WEIGHT',
    label: 'Menținere',
    description: 'Menținerea greutății actuale',
  },
  {
    value: 'GAIN_MUSCLE',
    label: 'Creștere musculară',
    description: 'Creșterea masei musculare',
  },
];

export default function ProfileScreen() {
  const { session, signOut, updateDisplayName: updateSessionDisplayName } = useAuth();

  const [form, setForm] = useState<ProfileForm>(INITIAL_FORM);
  const [displayName, setDisplayName] = useState(session?.displayName ?? '');
  const [hasProfilePhoto, setHasProfilePhoto] = useState(false);
  const [photoVersion, setPhotoVersion] = useState(0);
  const [photoUri, setPhotoUri] = useState<string | null>(null);
  const [isLoading, setIsLoading] = useState(true);
  const [isSaving, setIsSaving] = useState(false);
  const [isSigningOut, setIsSigningOut] = useState(false);
  const [isDeleteModalVisible, setIsDeleteModalVisible] = useState(false);
  const [deletePassword, setDeletePassword] = useState('');
  const [isDeletingAccount, setIsDeletingAccount] = useState(false);
  const [deleteError, setDeleteError] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [success, setSuccess] = useState<string | null>(null);

  const accessToken = session?.accessToken;

  useFocusEffect(
    useCallback(() => {
      if (!accessToken) return undefined;

      let isActive = true;

      async function loadAccount() {
        try {
          const account = await apiRequest<UserAccountResponse>('/api/users/me', {
            token: accessToken,
          });
          if (!isActive) return;
          setDisplayName(account.displayName);
          setHasProfilePhoto(account.hasProfilePhoto);
          setPhotoVersion(Date.now());
          if (session?.displayName !== account.displayName) {
            await updateSessionDisplayName(account.displayName);
          }
        } catch (err) {
          if (isActive) {
            setError(err instanceof Error ? err.message : 'Nu am putut încărca datele contului.');
          }
        }
      }

      void loadAccount();
      return () => { isActive = false; };
    }, [accessToken, session, updateSessionDisplayName])
  );

  useEffect(() => {
    if (!hasProfilePhoto || !accessToken) {
      return;
    }

    let isActive = true;
    let objectUrl: string | null = null;

    async function loadPhoto() {
      const photoUrl = `${API_BASE_URL}/api/users/me/photo?v=${photoVersion}`;

      try {
        const response = await fetch(photoUrl, {
          headers: { Authorization: `Bearer ${accessToken}` },
        });
        if (!response.ok) {
          throw new Error(`Nu am putut încărca fotografia (HTTP ${response.status}).`);
        }

        if (Platform.OS === 'web') {
          const blob = await response.blob();
          const generatedUrl = URL.createObjectURL(blob);
          if (isActive) {
            objectUrl = generatedUrl;
            setPhotoUri(generatedUrl);
          } else {
            URL.revokeObjectURL(generatedUrl);
          }
          return;
        }

        // Native Image nu gestionează întotdeauna corect requesturile protejate
        // cu Authorization. Descărcăm poza autentificat și o afișăm local.
        const contentType = response.headers.get('content-type')?.split(';')[0] ?? 'image/jpeg';
        const extension = contentType === 'image/png'
          ? 'png'
          : contentType === 'image/webp'
            ? 'webp'
            : 'jpg';
        const localPhoto = new File(Paths.cache, `tbp-profile-${Date.now()}.${extension}`);
        localPhoto.create();
        await localPhoto.write(new Uint8Array(await response.arrayBuffer()));
        if (isActive) setPhotoUri(localPhoto.uri);
      } catch (err) {
        if (isActive) {
          setPhotoUri(null);
          setError(err instanceof Error ? err.message : 'Nu am putut încărca fotografia de profil.');
        }
      }
    }

    void loadPhoto();
    return () => {
      isActive = false;
      if (objectUrl) URL.revokeObjectURL(objectUrl);
    };
  }, [hasProfilePhoto, accessToken, photoVersion]);

  useEffect(() => {
    if (!accessToken) {
      return;
    }

    let isActive = true;

    async function loadProfile() {
      try {
        const response = await apiRequest<ProfileResponse>(
          '/api/users/me/profile',
          { token: accessToken }
        );

        if (!isActive) return;

        setForm({
          birthDate: response.birthDate,
          sex: response.sex,
          heightCm: String(response.heightCm),
          weightKg: String(response.weightKg),
          activityLevel: response.activityLevel,
          fitnessGoal: response.fitnessGoal,
        });
      } catch (err) {
        if (!isActive) return;

        const message =
          err instanceof Error
            ? err.message
            : 'Eroare la încărcarea profilului.';

        if (!message.includes('404')) {
          setError(message);
        }
      } finally {
        if (isActive) {
          setIsLoading(false);
        }
      }
    }

    void loadProfile();

    return () => {
      isActive = false;
    };
  }, [accessToken]);

  function updateField<K extends keyof ProfileForm>(
    field: K,
    value: ProfileForm[K]
  ) {
    setForm((current) => ({
      ...current,
      [field]: value,
    }));

    setError(null);
    setSuccess(null);
  }

  function validateForm(): string | null {
    if (!form.birthDate.trim()) {
      return 'Completează data nașterii.';
    }

    const dateMatch = /^(\d{4})-(\d{2})-(\d{2})$/.exec(form.birthDate);

    if (!dateMatch) {
      return 'Data trebuie introdusă în formatul AAAA-LL-ZZ.';
    }

    const year = Number(dateMatch[1]);
    const month = Number(dateMatch[2]);
    const day = Number(dateMatch[3]);

    const parsedDate = new Date(year, month - 1, day);

    if (
      parsedDate.getFullYear() !== year ||
      parsedDate.getMonth() !== month - 1 ||
      parsedDate.getDate() !== day
    ) {
      return 'Data nașterii nu este validă.';
    }

    if (parsedDate >= new Date()) {
      return 'Data nașterii trebuie să fie în trecut.';
    }

    if (!form.sex) {
      return 'Selectează sexul.';
    }

    const height = Number(form.heightCm.replace(',', '.'));
    const weight = Number(form.weightKg.replace(',', '.'));

    if (
      !form.heightCm ||
      !Number.isFinite(height) ||
      height < 100 ||
      height > 250
    ) {
      return 'Înălțimea trebuie să fie între 100 și 250 cm.';
    }

    if (
      !form.weightKg ||
      !Number.isFinite(weight) ||
      weight < 30 ||
      weight > 300
    ) {
      return 'Greutatea trebuie să fie între 30 și 300 kg.';
    }

    if (!form.activityLevel) {
      return 'Selectează nivelul de activitate.';
    }

    if (!form.fitnessGoal) {
      return 'Selectează obiectivul tău.';
    }

    return null;
  }

  async function handleSaveProfile() {
    const validationError = validateForm();

    if (validationError) {
      setError(validationError);
      setSuccess(null);
      return;
    }

    if (!accessToken) {
      setError('Sesiunea a expirat. Autentifică-te din nou.');
      return;
    }

    setIsSaving(true);
    setError(null);
    setSuccess(null);

    try {
      await apiRequest<ProfileResponse>('/api/users/me/profile', {
        method: 'PUT',
        token: accessToken,
        body: JSON.stringify({
          birthDate: form.birthDate,
          sex: form.sex,
          heightCm: Number(form.heightCm.replace(',', '.')),
          weightKg: Number(form.weightKg.replace(',', '.')),
          activityLevel: form.activityLevel,
          fitnessGoal: form.fitnessGoal,
        }),
      });

      try {
        await apiRequest('/api/nutrition/goals/calculate', {
          method: 'POST',
          token: accessToken,
        });

        setSuccess(
          'Profilul a fost salvat! Obiectivele nutriționale au fost calculate.'
        );
      } catch {
        setSuccess(
          'Profilul a fost salvat, dar calculul obiectivelor nu a reușit. Încearcă din nou să salvezi profilul.'
        );
      }
    } catch (err) {
      setError(
        err instanceof Error ? err.message : 'Nu am putut salva profilul.'
      );
    } finally {
      setIsSaving(false);
    }
  }

  async function handleSignOut() {
    setIsSigningOut(true);

    try {
      await signOut();
    } finally {
      setIsSigningOut(false);
    }
  }

  function closeDeleteModal() {
    if (isDeletingAccount) return;
    setIsDeleteModalVisible(false);
    setDeletePassword('');
    setDeleteError(null);
  }

  async function handleDeleteAccount() {
    if (!accessToken) {
      setDeleteError('Sesiunea a expirat. Autentifică-te din nou.');
      return;
    }
    if (!deletePassword.trim()) {
      setDeleteError('Introdu parola pentru a confirma ștergerea contului.');
      return;
    }

    setIsDeletingAccount(true);
    setDeleteError(null);
    try {
      await apiRequest<void>('/api/users/me', {
        method: 'DELETE',
        token: accessToken,
        body: JSON.stringify({ password: deletePassword }),
      });

      setIsDeleteModalVisible(false);
      setDeletePassword('');
      await signOut();
    } catch (err) {
      setDeleteError(
        err instanceof Error ? err.message : 'Contul nu a putut fi șters. Încearcă din nou.'
      );
    } finally {
      setIsDeletingAccount(false);
    }
  }

  if (isLoading) {
    return (
      <SafeAreaView style={styles.centeredContainer}>
        <ActivityIndicator size="large" color={COLORS.primary} />
        <Text style={styles.loadingText}>Se încarcă profilul...</Text>
      </SafeAreaView>
    );
  }

  return (
    <SafeAreaView style={styles.container} edges={['top']}>
      <ScrollView
        contentContainerStyle={styles.scrollContent}
        keyboardShouldPersistTaps="handled"
        showsVerticalScrollIndicator={false}
      >
        <View style={styles.content}>
          <Text style={styles.title}>Profilul tău</Text>
          <Text style={styles.subtitle}>
            Completează informațiile personale pentru calcularea obiectivelor
            nutriționale.
          </Text>

          <View style={styles.card}>
            <View style={styles.accountHeader}>
              {hasProfilePhoto && photoUri ? (
                <Image
                  key={photoVersion}
                  source={{ uri: photoUri }}
                  style={styles.avatarImage}
                />
              ) : (
                <View style={styles.avatar}>
                  <Text style={styles.avatarText}>
                    {(displayName ?? '').trim().charAt(0).toUpperCase() || 'U'}
                  </Text>
                </View>
              )}
              <View style={styles.accountDetails}>
                <Text style={styles.accountName}>{displayName || 'Utilizator'}</Text>
                <Text style={styles.accountEmail}>{session?.email ?? '-'}</Text>
              </View>
            </View>

            <Pressable
              style={({ pressed }) => [
                styles.editProfileButton,
                pressed && styles.buttonPressed,
              ]}
              onPress={() => router.push('/edit-profile')}
            >
              <Text style={styles.editProfileButtonText}>Editează profilul</Text>
            </Pressable>

          </View>

          <View style={styles.card}>
            <Text style={styles.cardTitle}>Informații personale</Text>

            <View style={styles.fieldGroup}>
              <Text style={styles.label}>Data nașterii</Text>
              <TextInput
                style={styles.input}
                value={form.birthDate}
                onChangeText={(value) => updateField('birthDate', value)}
                placeholder="AAAA-LL-ZZ"
                placeholderTextColor="#A0AAA4"
                keyboardType="numbers-and-punctuation"
                maxLength={10}
              />
            </View>

            <View style={styles.fieldGroup}>
              <Text style={styles.label}>Sex</Text>
              <View style={styles.optionRow}>
                {(['MALE', 'FEMALE'] as const).map((value) => (
                  <Pressable
                    key={value}
                    style={[
                      styles.optionButton,
                      form.sex === value && styles.optionSelected,
                    ]}
                    onPress={() => updateField('sex', value)}
                  >
                    <Text
                      style={[
                        styles.optionText,
                        form.sex === value && styles.optionTextSelected,
                      ]}
                    >
                      {value === 'MALE' ? 'Masculin' : 'Feminin'}
                    </Text>
                  </Pressable>
                ))}
              </View>
            </View>

            <View style={styles.fieldGroup}>
              <Text style={styles.label}>Înălțime (cm)</Text>
              <TextInput
                style={styles.input}
                value={form.heightCm}
                onChangeText={(value) => updateField('heightCm', value)}
                placeholder="Ex: 187"
                placeholderTextColor="#A0AAA4"
                keyboardType="decimal-pad"
              />
            </View>

            <View style={styles.fieldGroup}>
              <Text style={styles.label}>Greutate (kg)</Text>
              <TextInput
                style={styles.input}
                value={form.weightKg}
                onChangeText={(value) => updateField('weightKg', value)}
                placeholder="Ex: 88"
                placeholderTextColor="#A0AAA4"
                keyboardType="decimal-pad"
              />
              <Text style={styles.helperText}>
                Greutatea va fi sincronizată cu istoricul cântăririlor.
              </Text>
            </View>
          </View>

          <View style={styles.card}>
            <Text style={styles.cardTitle}>Nivel de activitate</Text>
            {ACTIVITY_OPTIONS.map((option) => (
              <Pressable
                key={option.value}
                style={[
                  styles.choiceCard,
                  form.activityLevel === option.value && styles.choiceSelected,
                ]}
                onPress={() => updateField('activityLevel', option.value)}
              >
                <View style={styles.choiceContent}>
                  <Text
                    style={[
                      styles.choiceTitle,
                      form.activityLevel === option.value &&
                        styles.choiceTitleSelected,
                    ]}
                  >
                    {option.label}
                  </Text>
                  <Text style={styles.choiceDescription}>
                    {option.description}
                  </Text>
                </View>
                <View
                  style={[
                    styles.radio,
                    form.activityLevel === option.value && styles.radioSelected,
                  ]}
                >
                  {form.activityLevel === option.value && (
                    <View style={styles.radioInner} />
                  )}
                </View>
              </Pressable>
            ))}
          </View>

          <View style={styles.card}>
            <Text style={styles.cardTitle}>Obiectivul tău</Text>
            {GOAL_OPTIONS.map((option) => (
              <Pressable
                key={option.value}
                style={[
                  styles.choiceCard,
                  form.fitnessGoal === option.value && styles.choiceSelected,
                ]}
                onPress={() => updateField('fitnessGoal', option.value)}
              >
                <View style={styles.choiceContent}>
                  <Text
                    style={[
                      styles.choiceTitle,
                      form.fitnessGoal === option.value &&
                        styles.choiceTitleSelected,
                    ]}
                  >
                    {option.label}
                  </Text>
                  <Text style={styles.choiceDescription}>
                    {option.description}
                  </Text>
                </View>
                <View
                  style={[
                    styles.radio,
                    form.fitnessGoal === option.value && styles.radioSelected,
                  ]}
                >
                  {form.fitnessGoal === option.value && (
                    <View style={styles.radioInner} />
                  )}
                </View>
              </Pressable>
            ))}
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

          <Pressable
            style={({ pressed }) => [
              styles.saveButton,
              pressed && styles.buttonPressed,
              isSaving && styles.buttonDisabled,
            ]}
            onPress={() => void handleSaveProfile()}
            disabled={isSaving}
          >
            {isSaving ? (
              <ActivityIndicator color="#FFFFFF" />
            ) : (
              <Text style={styles.saveButtonText}>
                Salvează profilul și calculează obiectivele
              </Text>
            )}
          </Pressable>

          <Pressable
            style={({ pressed }) => [
              styles.logoutButton,
              pressed && styles.buttonPressed,
              isSigningOut && styles.buttonDisabled,
            ]}
            onPress={() => void handleSignOut()}
            disabled={isSigningOut}
          >
            {isSigningOut ? (
              <ActivityIndicator color="#FFFFFF" />
            ) : (
              <Text style={styles.logoutButtonText}>Deconectare</Text>
            )}
          </Pressable>

          <View style={styles.deleteAccountCard}>
            <Text style={styles.deleteAccountTitle}>Șterge contul</Text>
            <Text style={styles.deleteAccountDescription}>
              Ștergerea contului este permanentă. Profilul, mesele, greutatea,
              obiectivele, planificările și fotografia de profil vor fi eliminate.
            </Text>
            <Pressable
              style={({ pressed }) => [
                styles.deleteAccountButton,
                pressed && styles.buttonPressed,
              ]}
              onPress={() => {
                setDeleteError(null);
                setDeletePassword('');
                setIsDeleteModalVisible(true);
              }}
            >
              <Text style={styles.deleteAccountButtonText}>Șterge definitiv contul</Text>
            </Pressable>
          </View>
        </View>
      </ScrollView>

      <Modal
        visible={isDeleteModalVisible}
        transparent
        animationType="fade"
        onRequestClose={closeDeleteModal}
      >
        <View style={styles.modalOverlay}>
          <View style={styles.deleteModalCard}>
            <Text style={styles.deleteModalTitle}>Confirmă ștergerea contului</Text>
            <Text style={styles.deleteModalDescription}>
              Această acțiune este permanentă și nu poate fi anulată. Introdu parola
              contului pentru a continua.
            </Text>
            <Text style={styles.label}>Parola actuală</Text>
            <TextInput
              style={styles.input}
              value={deletePassword}
              onChangeText={(value) => {
                setDeletePassword(value);
                setDeleteError(null);
              }}
              placeholder="Introdu parola"
              placeholderTextColor="#A0AAA4"
              secureTextEntry
              autoCapitalize="none"
              autoCorrect={false}
              editable={!isDeletingAccount}
              returnKeyType="done"
              onSubmitEditing={() => void handleDeleteAccount()}
            />
            {deleteError && (
              <View style={styles.errorBox}>
                <Text style={styles.errorText}>{deleteError}</Text>
              </View>
            )}
            <View style={styles.deleteModalActions}>
              <Pressable
                style={[styles.cancelDeleteButton, isDeletingAccount && styles.buttonDisabled]}
                onPress={closeDeleteModal}
                disabled={isDeletingAccount}
              >
                <Text style={styles.cancelDeleteButtonText}>Anulează</Text>
              </Pressable>
              <Pressable
                style={[styles.confirmDeleteButton, isDeletingAccount && styles.buttonDisabled]}
                onPress={() => void handleDeleteAccount()}
                disabled={isDeletingAccount}
              >
                {isDeletingAccount ? (
                  <ActivityIndicator color="#FFFFFF" />
                ) : (
                  <Text style={styles.confirmDeleteButtonText}>Șterge contul</Text>
                )}
              </Pressable>
            </View>
          </View>
        </View>
      </Modal>
    </SafeAreaView>
  );
}

const styles = StyleSheet.create({
  container: {
    flex: 1,
    backgroundColor: COLORS.background,
  },
  centeredContainer: {
    flex: 1,
    backgroundColor: COLORS.background,
    justifyContent: 'center',
    alignItems: 'center',
    gap: 12,
  },
  loadingText: {
    fontSize: 14,
    color: COLORS.secondary,
  },
  scrollContent: {
    flexGrow: 1,
    paddingBottom: 32,
  },
  content: {
    width: '100%',
    maxWidth: 720,
    alignSelf: 'center',
    padding: 20,
    gap: 12,
  },
  title: {
    fontSize: 28,
    fontWeight: '800',
    color: COLORS.text,
  },
  subtitle: {
    fontSize: 14,
    color: COLORS.secondary,
    lineHeight: 21,
  },
  card: {
    backgroundColor: COLORS.card,
    borderRadius: 16,
    borderWidth: 1,
    borderColor: COLORS.border,
    padding: 20,
    marginTop: 12,
    gap: 16,
  },
  avatar: {
    width: 56,
    height: 56,
    borderRadius: 28,
    backgroundColor: '#DCFCE7',
    alignItems: 'center',
    justifyContent: 'center',
  },
  avatarText: {
    fontSize: 24,
    fontWeight: '800',
    color: COLORS.primary,
  },
  accountHeader: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 16,
  },
  avatarImage: {
    width: 76,
    height: 76,
    borderRadius: 38,
    backgroundColor: '#E5F6ED',
  },
  accountDetails: {
    flex: 1,
    gap: 6,
  },
  accountName: {
    fontSize: 18,
    fontWeight: '800',
    color: COLORS.text,
  },
  accountEmail: {
    fontSize: 13,
    color: COLORS.secondary,
  },
  editProfileButton: {
    backgroundColor: COLORS.primary,
    borderRadius: 11,
    paddingVertical: 14,
    alignItems: 'center',
  },
  editProfileButtonText: {
    color: '#FFFFFF',
    fontSize: 14,
    fontWeight: '700',
  },
  cardTitle: {
    fontSize: 17,
    fontWeight: '700',
    color: COLORS.text,
  },
  infoGroup: {
    gap: 5,
  },
  label: {
    fontSize: 13,
    fontWeight: '600',
    color: COLORS.secondary,
  },
  value: {
    fontSize: 15,
    fontWeight: '600',
    color: COLORS.text,
  },
  fieldGroup: {
    gap: 8,
  },
  input: {
    backgroundColor: '#FFFFFF',
    borderWidth: 1,
    borderColor: COLORS.border,
    borderRadius: 10,
    paddingHorizontal: 14,
    paddingVertical: 13,
    fontSize: 15,
    color: COLORS.text,
  },
  helperText: {
    fontSize: 12,
    color: COLORS.secondary,
    lineHeight: 18,
  },
  optionRow: {
    flexDirection: 'row',
    gap: 10,
  },
  optionButton: {
    flex: 1,
    paddingVertical: 13,
    alignItems: 'center',
    borderWidth: 1,
    borderColor: COLORS.border,
    borderRadius: 10,
  },
  optionSelected: {
    backgroundColor: '#E5F6ED',
    borderColor: COLORS.primary,
  },
  optionText: {
    fontSize: 14,
    fontWeight: '600',
    color: COLORS.secondary,
  },
  optionTextSelected: {
    color: COLORS.primary,
  },
  choiceCard: {
    flexDirection: 'row',
    alignItems: 'center',
    borderWidth: 1,
    borderColor: COLORS.border,
    borderRadius: 12,
    padding: 13,
    gap: 12,
  },
  choiceSelected: {
    borderColor: COLORS.primary,
    backgroundColor: '#F0FAF4',
  },
  choiceContent: {
    flex: 1,
    gap: 4,
  },
  choiceTitle: {
    fontSize: 14,
    fontWeight: '700',
    color: COLORS.text,
  },
  choiceTitleSelected: {
    color: COLORS.primary,
  },
  choiceDescription: {
    fontSize: 12,
    color: COLORS.secondary,
    lineHeight: 17,
  },
  radio: {
    width: 20,
    height: 20,
    borderRadius: 10,
    borderWidth: 2,
    borderColor: '#C8D1CB',
    alignItems: 'center',
    justifyContent: 'center',
  },
  radioSelected: {
    borderColor: COLORS.primary,
  },
  radioInner: {
    width: 10,
    height: 10,
    borderRadius: 5,
    backgroundColor: COLORS.primary,
  },
  errorBox: {
    backgroundColor: '#FEF2F2',
    borderRadius: 10,
    borderWidth: 1,
    borderColor: '#FECACA',
    padding: 13,
  },
  errorText: {
    color: COLORS.danger,
    fontSize: 13,
    lineHeight: 19,
  },
  successBox: {
    backgroundColor: '#F0FDF4',
    borderRadius: 10,
    borderWidth: 1,
    borderColor: '#BBF7D0',
    padding: 13,
  },
  successText: {
    color: '#15803D',
    fontSize: 13,
    lineHeight: 19,
  },
  saveButton: {
    backgroundColor: COLORS.primary,
    paddingVertical: 16,
    paddingHorizontal: 14,
    borderRadius: 12,
    alignItems: 'center',
    justifyContent: 'center',
    marginTop: 12,
  },
  saveButtonText: {
    color: '#FFFFFF',
    fontSize: 14,
    fontWeight: '700',
    textAlign: 'center',
  },
  logoutButton: {
    backgroundColor: COLORS.danger,
    paddingVertical: 15,
    borderRadius: 12,
    alignItems: 'center',
    justifyContent: 'center',
    marginTop: 4,
  },
  logoutButtonText: {
    color: '#FFFFFF',
    fontSize: 15,
    fontWeight: '700',
  },
  deleteAccountCard: {
    backgroundColor: '#FFF7F7',
    borderRadius: 16,
    borderWidth: 1,
    borderColor: '#FECACA',
    padding: 20,
    marginTop: 16,
    gap: 12,
  },
  deleteAccountTitle: {
    fontSize: 17,
    fontWeight: '700',
    color: COLORS.danger,
  },
  deleteAccountDescription: {
    fontSize: 13,
    color: COLORS.secondary,
    lineHeight: 19,
  },
  deleteAccountButton: {
    borderWidth: 1,
    borderColor: COLORS.danger,
    borderRadius: 11,
    paddingVertical: 13,
    alignItems: 'center',
  },
  deleteAccountButtonText: {
    color: COLORS.danger,
    fontSize: 14,
    fontWeight: '700',
  },
  modalOverlay: {
    flex: 1,
    backgroundColor: 'rgba(0, 0, 0, 0.48)',
    justifyContent: 'center',
    alignItems: 'center',
    padding: 22,
  },
  deleteModalCard: {
    width: '100%',
    maxWidth: 440,
    backgroundColor: COLORS.card,
    borderRadius: 18,
    padding: 22,
    gap: 13,
  },
  deleteModalTitle: {
    fontSize: 19,
    fontWeight: '800',
    color: COLORS.text,
  },
  deleteModalDescription: {
    fontSize: 14,
    color: COLORS.secondary,
    lineHeight: 21,
  },
  deleteModalActions: {
    flexDirection: 'row',
    gap: 10,
    marginTop: 4,
  },
  cancelDeleteButton: {
    flex: 1,
    borderWidth: 1,
    borderColor: COLORS.border,
    borderRadius: 11,
    paddingVertical: 13,
    alignItems: 'center',
  },
  cancelDeleteButtonText: {
    color: COLORS.text,
    fontSize: 14,
    fontWeight: '700',
  },
  confirmDeleteButton: {
    flex: 1,
    backgroundColor: COLORS.danger,
    borderRadius: 11,
    paddingVertical: 13,
    alignItems: 'center',
    justifyContent: 'center',
  },
  confirmDeleteButtonText: {
    color: '#FFFFFF',
    fontSize: 14,
    fontWeight: '700',
  },
  buttonPressed: {
    opacity: 0.8,
  },
  buttonDisabled: {
    opacity: 0.6,
  },
});
