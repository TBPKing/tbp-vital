import { useCallback, useEffect, useState } from 'react';
import {
  ActivityIndicator,
  Image,
  Platform,
  Pressable,
  ScrollView,
  StyleSheet,
  Text,
  TextInput,
  View,
} from 'react-native';
import { router } from 'expo-router';
import { SafeAreaView } from 'react-native-safe-area-context';
import * as ImagePicker from 'expo-image-picker';
import { File, Paths, UploadType } from 'expo-file-system';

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

type UserAccountResponse = {
  id: number;
  email: string;
  displayName: string;
  hasProfilePhoto: boolean;
  createdAt: string;
};

type PhotoChange =
  | { type: 'none' }
  | { type: 'replace'; asset: ImagePicker.ImagePickerAsset }
  | { type: 'delete' };

export default function EditProfileScreen() {
  const { session, updateDisplayName } = useAuth();
  const accessToken = session?.accessToken;

  const [displayName, setDisplayName] = useState(session?.displayName ?? '');
  const [originalDisplayName, setOriginalDisplayName] = useState(session?.displayName ?? '');
  const [hasProfilePhoto, setHasProfilePhoto] = useState(false);
  const [photoUri, setPhotoUri] = useState<string | null>(null);
  const [photoChange, setPhotoChange] = useState<PhotoChange>({ type: 'none' });
  const [isLoading, setIsLoading] = useState(Boolean(accessToken));
  const [isPickingPhoto, setIsPickingPhoto] = useState(false);
  const [isSaving, setIsSaving] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [success, setSuccess] = useState<string | null>(null);

  useEffect(() => {
    if (!accessToken) {
      return;
    }

    let isActive = true;

    async function loadAccount() {
      try {
        const account = await apiRequest<UserAccountResponse>('/api/users/me', {
          token: accessToken,
        });
        if (!isActive) return;
        setDisplayName(account.displayName);
        setOriginalDisplayName(account.displayName);
        setHasProfilePhoto(account.hasProfilePhoto);
      } catch (err) {
        if (isActive) {
          setError(err instanceof Error ? err.message : 'Nu am putut încărca datele contului.');
        }
      } finally {
        if (isActive) setIsLoading(false);
      }
    }

    void loadAccount();
    return () => { isActive = false; };
  }, [accessToken]);

  useEffect(() => {
    if (!hasProfilePhoto || !accessToken || photoChange.type !== 'none') {
      return;
    }

    let isActive = true;
    let objectUrl: string | null = null;

    async function loadPhoto() {
      const url = `${API_BASE_URL}/api/users/me/photo`;

      try {
        const response = await fetch(url, {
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

        const contentType = response.headers.get('content-type')?.split(';')[0] ?? 'image/jpeg';
        const extension = contentType === 'image/png'
          ? 'png'
          : contentType === 'image/webp'
            ? 'webp'
            : 'jpg';
        const localPhoto = new File(Paths.cache, `tbp-profile-edit-${Date.now()}.${extension}`);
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
  }, [hasProfilePhoto, accessToken, photoChange.type]);

  const pickPhoto = useCallback(async () => {
    setError(null);
    setSuccess(null);
    setIsPickingPhoto(true);

    try {
      const permission = await ImagePicker.requestMediaLibraryPermissionsAsync();
      if (!permission.granted) {
        setError('Permite accesul la galerie pentru a selecta o fotografie.');
        return;
      }

      const result = await ImagePicker.launchImageLibraryAsync({
        mediaTypes: ['images'],
        allowsEditing: true,
        aspect: [1, 1],
        quality: 0.85,
      });

      if (result.canceled || !result.assets[0]) return;

      setPhotoChange({ type: 'replace', asset: result.assets[0] });
      setSuccess('Fotografia a fost selectată. Apasă „Salvează modificările” pentru confirmare.');
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Nu am putut deschide galeria foto.');
    } finally {
      setIsPickingPhoto(false);
    }
  }, []);

  function buildPhotoFormData(asset: ImagePicker.ImagePickerAsset) {
    const formData = new FormData();
    const fileName = asset.fileName ?? `profile-photo.${asset.mimeType?.split('/')[1] ?? 'jpg'}`;
    const mimeType = asset.mimeType ?? 'image/jpeg';

    // Browser FormData accepts a real File/Blob; React Native requires its native
    // { uri, name, type } file descriptor. Passing asset.file on native causes
    // "Unsupported FormDataPart implementation" on some React Native versions.
    if (Platform.OS === 'web') {
      return (async () => {
        const file = asset.file ?? await (await fetch(asset.uri)).blob();
        formData.append('file', file, fileName);
        return formData;
      })();
    }

    formData.append('file', {
      uri: asset.uri,
      name: fileName,
      type: mimeType,
    } as unknown as Blob);

    return Promise.resolve(formData);
  }

  async function handleSave() {
    const normalizedName = displayName.trim();

    if (!normalizedName) {
      setError('Numele nu poate fi gol.');
      setSuccess(null);
      return;
    }
    if (normalizedName.length > 50) {
      setError('Numele nu poate depăși 50 de caractere.');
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
      if (normalizedName !== originalDisplayName) {
        const availability = await apiRequest<{ available: boolean }>(
          `/api/users/me/username-availability?username=${encodeURIComponent(normalizedName)}`,
          { token: accessToken }
        );
        if (!availability.available) {
          setError('Acest nume de utilizator este deja folosit. Alege altul.');
          return;
        }

        const account = await apiRequest<UserAccountResponse>('/api/users/me', {
          method: 'PUT',
          token: accessToken,
          body: JSON.stringify({ displayName: normalizedName }),
        });
        await updateDisplayName(account.displayName);
        setOriginalDisplayName(account.displayName);
      }

      if (photoChange.type === 'replace') {
        if (Platform.OS === 'web') {
          const formData = await buildPhotoFormData(photoChange.asset);
          await apiRequest<void>('/api/users/me/photo', {
            method: 'POST',
            token: accessToken,
            body: formData,
          });
        } else {
          // Expo SDK 58 uses the File API for native multipart uploads.
          // This avoids the legacy { uri, name, type } FormData part that
          // triggers "Unsupported FormDataPart implementation".
          const file = new File(photoChange.asset.uri);
          const response = await file.upload(`${API_BASE_URL}/api/users/me/photo`, {
            httpMethod: 'POST',
            uploadType: UploadType.MULTIPART,
            fieldName: 'file',
            mimeType: photoChange.asset.mimeType ?? 'image/jpeg',
            headers: {
              Authorization: `Bearer ${accessToken}`,
              Accept: 'application/json',
            },
          });

          if (response.status < 200 || response.status >= 300) {
            let message = `Eroare HTTP ${response.status}`;
            if (response.body) {
              try {
                const body = JSON.parse(response.body) as { message?: string; detail?: string };
                message = body.message ?? body.detail ?? message;
              } catch {
                message = response.body;
              }
            }
            throw new Error(message);
          }
        }
        setHasProfilePhoto(true);
      } else if (photoChange.type === 'delete') {
        await apiRequest<void>('/api/users/me/photo', {
          method: 'DELETE',
          token: accessToken,
        });
        setHasProfilePhoto(false);
      }

      router.back();
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Nu am putut salva modificările profilului.');
    } finally {
      setIsSaving(false);
    }
  }

  const previewUri = photoChange.type === 'replace'
    ? photoChange.asset.uri
    : photoChange.type === 'delete'
      ? null
      : photoUri;
  const showPhoto = photoChange.type === 'replace' ||
    (photoChange.type !== 'delete' && hasProfilePhoto && !!previewUri);

  if (isLoading) {
    return (
      <SafeAreaView style={styles.centered}>
        <ActivityIndicator size="large" color={COLORS.primary} />
        <Text style={styles.helperText}>Se încarcă datele contului...</Text>
      </SafeAreaView>
    );
  }

  return (
    <SafeAreaView style={styles.container} edges={['top']}>
      <ScrollView contentContainerStyle={styles.content} keyboardShouldPersistTaps="handled">
        <Pressable onPress={() => router.back()} style={styles.backButton}>
          <Text style={styles.backButtonText}>‹  Înapoi la profil</Text>
        </Pressable>

        <Text style={styles.title}>Editează profilul</Text>
        <Text style={styles.subtitle}>Actualizează numele și fotografia contului tău.</Text>

        <View style={styles.card}>
          <View style={styles.photoSection}>
            {showPhoto ? (
              <Image
                key={previewUri}
                source={{ uri: previewUri ?? undefined }}
                style={styles.avatar}
              />
            ) : (
              <View style={styles.avatarPlaceholder}>
                <Text style={styles.avatarInitial}>
                  {normalizedInitial(displayName)}
                </Text>
              </View>
            )}
            <View style={styles.photoButtons}>
              <Pressable
                style={styles.secondaryButton}
                onPress={() => void pickPhoto()}
                disabled={isPickingPhoto || isSaving}
              >
                {isPickingPhoto ? <ActivityIndicator color={COLORS.primary} /> : (
                  <Text style={styles.secondaryButtonText}>
                    {hasProfilePhoto || photoChange.type === 'replace' ? 'Schimbă fotografia' : 'Adaugă fotografie'}
                  </Text>
                )}
              </Pressable>
              {(hasProfilePhoto || photoChange.type === 'replace') && photoChange.type !== 'delete' && (
                <Pressable
                  onPress={() => {
                    setPhotoChange({ type: 'delete' });
                    setSuccess('Fotografia va fi ștearsă după confirmarea modificărilor.');
                    setError(null);
                  }}
                >
                  <Text style={styles.deleteText}>Șterge fotografia</Text>
                </Pressable>
              )}
              {photoChange.type === 'delete' && (
                <Pressable
                  onPress={() => setPhotoChange({ type: 'none' })}
                >
                  <Text style={styles.secondaryButtonText}>Anulează ștergerea</Text>
                </Pressable>
              )}
            </View>
          </View>

          <Text style={styles.label}>Nume de utilizator</Text>
          <TextInput
            style={styles.input}
            value={displayName}
            onChangeText={(value) => {
              setDisplayName(value);
              setError(null);
              setSuccess(null);
            }}
            placeholder="Numele tău"
            placeholderTextColor="#A0AAA4"
            maxLength={50}
            autoCapitalize="words"
          />
          <Text style={styles.helperText}>Numele trebuie să fie unic și poate avea maximum 50 de caractere.</Text>

          <Text style={styles.label}>Adresă de email</Text>
          <Text style={styles.email}>{session?.email ?? '-'}</Text>
        </View>

        {(error || !accessToken) && (
          <View style={styles.errorBox}>
            <Text style={styles.errorText}>
              {error ?? 'Sesiunea a expirat. Autentifică-te din nou.'}
            </Text>
          </View>
        )}
        {success && <View style={styles.successBox}><Text style={styles.successText}>{success}</Text></View>}

        <Pressable
          style={({ pressed }) => [styles.saveButton, pressed && styles.pressed, isSaving && styles.disabled]}
          onPress={() => void handleSave()}
          disabled={isSaving || isPickingPhoto || !accessToken}
        >
          {isSaving ? <ActivityIndicator color="#FFFFFF" /> : (
            <Text style={styles.saveButtonText}>Salvează modificările</Text>
          )}
        </Pressable>
        <Pressable style={styles.cancelButton} onPress={() => router.back()} disabled={isSaving}>
          <Text style={styles.cancelButtonText}>Anulează</Text>
        </Pressable>
      </ScrollView>
    </SafeAreaView>
  );
}

function normalizedInitial(value: string) {
  return value.trim().charAt(0).toUpperCase() || 'U';
}

const styles = StyleSheet.create({
  container: { flex: 1, backgroundColor: COLORS.background },
  centered: { flex: 1, backgroundColor: COLORS.background, alignItems: 'center', justifyContent: 'center', gap: 12 },
  content: { width: '100%', maxWidth: 620, alignSelf: 'center', padding: 20, paddingBottom: 36, gap: 14 },
  backButton: { alignSelf: 'flex-start', paddingVertical: 6 },
  backButtonText: { color: COLORS.primary, fontSize: 15, fontWeight: '700' },
  title: { color: COLORS.text, fontSize: 28, fontWeight: '800' },
  subtitle: { color: COLORS.secondary, fontSize: 14, lineHeight: 21 },
  card: { backgroundColor: COLORS.card, borderRadius: 16, borderWidth: 1, borderColor: COLORS.border, padding: 20, gap: 13, marginTop: 6 },
  photoSection: { flexDirection: 'row', alignItems: 'center', gap: 18, marginBottom: 8 },
  avatar: { width: 92, height: 92, borderRadius: 46, backgroundColor: '#E5F6ED' },
  avatarPlaceholder: { width: 92, height: 92, borderRadius: 46, backgroundColor: '#DCFCE7', alignItems: 'center', justifyContent: 'center' },
  avatarInitial: { color: COLORS.primary, fontSize: 36, fontWeight: '800' },
  photoButtons: { flex: 1, alignItems: 'flex-start', gap: 10 },
  secondaryButton: { backgroundColor: '#E5F6ED', borderRadius: 10, paddingHorizontal: 14, paddingVertical: 11, minWidth: 150, alignItems: 'center' },
  secondaryButtonText: { color: COLORS.primary, fontSize: 13, fontWeight: '700' },
  deleteText: { color: COLORS.danger, fontSize: 13, fontWeight: '600' },
  label: { color: COLORS.secondary, fontSize: 13, fontWeight: '700', marginTop: 5 },
  input: { backgroundColor: '#FFFFFF', borderWidth: 1, borderColor: COLORS.border, borderRadius: 10, paddingHorizontal: 14, paddingVertical: 13, fontSize: 15, color: COLORS.text },
  helperText: { color: COLORS.secondary, fontSize: 12, lineHeight: 18 },
  email: { color: COLORS.text, fontSize: 15, fontWeight: '600' },
  errorBox: { backgroundColor: '#FEE2E2', borderRadius: 10, padding: 13 },
  errorText: { color: COLORS.danger, fontSize: 13, lineHeight: 19 },
  successBox: { backgroundColor: '#DCFCE7', borderRadius: 10, padding: 13 },
  successText: { color: '#166534', fontSize: 13, lineHeight: 19 },
  saveButton: { backgroundColor: COLORS.primary, borderRadius: 12, paddingVertical: 16, alignItems: 'center', marginTop: 4 },
  saveButtonText: { color: '#FFFFFF', fontSize: 15, fontWeight: '800' },
  cancelButton: { borderWidth: 1, borderColor: COLORS.border, borderRadius: 12, paddingVertical: 14, alignItems: 'center' },
  cancelButtonText: { color: COLORS.secondary, fontSize: 14, fontWeight: '700' },
  pressed: { opacity: 0.85 },
  disabled: { opacity: 0.6 },
});
