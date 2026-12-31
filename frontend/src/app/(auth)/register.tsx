import { useState } from 'react';
import {
  ActivityIndicator,
  KeyboardAvoidingView,
  Platform,
  Pressable,
  ScrollView,
  StyleSheet,
  Text,
  TextInput,
  View,
} from 'react-native';
import { Link, useRouter } from 'expo-router';

import { apiRequest } from '@/api/client';

type RegisterResponse = {
  id: number;
  email: string;
};

export default function RegisterScreen() {
  const router = useRouter();

  const [displayName, setDisplayName] = useState('');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [confirmPassword, setConfirmPassword] = useState('');
  const [showPassword, setShowPassword] = useState(false);
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');
  const [isSubmitting, setIsSubmitting] = useState(false);
  const [usernameAvailability, setUsernameAvailability] = useState<boolean | null>(null);
  const [isCheckingUsername, setIsCheckingUsername] = useState(false);

  async function checkUsernameAvailability(value: string) {
    const username = value.trim();
    if (!username) {
      setUsernameAvailability(null);
      return false;
    }
    if (username.length > 50) {
      setUsernameAvailability(false);
      return false;
    }

    setIsCheckingUsername(true);
    try {
      const result = await apiRequest<{ available: boolean }>(
        `/api/auth/username-availability?username=${encodeURIComponent(username)}`
      );
      setUsernameAvailability(result.available);
      return result.available;
    } catch {
      setUsernameAvailability(null);
      return null;
    } finally {
      setIsCheckingUsername(false);
    }
  }

  async function handleRegister() {
    setError('');
    setSuccess('');

    const normalizedEmail = email.trim().toLowerCase();

    if (!displayName.trim() || !normalizedEmail || !password || !confirmPassword) {
      setError('Completează toate câmpurile.');
      return;
    }

    if (displayName.trim().length > 50) {
      setError('Numele nu poate depăși 50 de caractere.');
      return;
    }

    const isUsernameAvailable = await checkUsernameAvailability(displayName);
    if (isUsernameAvailable === false) {
      setError('Acest nume de utilizator este deja folosit. Alege altul.');
      return;
    }
    if (isUsernameAvailable === null) {
      setError('Nu am putut verifica numele de utilizator. Verifică conexiunea și încearcă din nou.');
      return;
    }

    if (password.length < 8) {
      setError('Parola trebuie să conțină cel puțin 8 caractere.');
      return;
    }

    if (password.length > 72) {
      setError('Parola nu poate depăși 72 de caractere.');
      return;
    }

    if (password !== confirmPassword) {
      setError('Parolele nu coincid.');
      return;
    }

    try {
      setIsSubmitting(true);

      await apiRequest<RegisterResponse>('/api/auth/register', {
        method: 'POST',
        body: JSON.stringify({
          displayName: displayName.trim(),
          email: normalizedEmail,
          password,
        }),
      });

      setSuccess('Contul a fost creat! Ți-am trimis un email cu linkul de confirmare. Verifică și folderul Spam. După confirmare te vei putea autentifica.');

      setTimeout(() => {
        router.replace('/(auth)/login');
      }, 3500);
    } catch (err) {
      setError(
        err instanceof Error
          ? err.message
          : 'Înregistrarea nu a reușit. Încearcă din nou.'
      );
    } finally {
      setIsSubmitting(false);
    }
  }

  return (
    <KeyboardAvoidingView
      style={styles.container}
      behavior={Platform.OS === 'ios' ? 'padding' : undefined}
    >
      <ScrollView
        contentContainerStyle={styles.scrollContent}
        keyboardShouldPersistTaps="handled"
      >
        <View style={styles.content}>
          <View style={styles.logoContainer}>
            <Text style={styles.logo}>N</Text>
          </View>

          <Text style={styles.title}>Creează un cont</Text>
          <Text style={styles.subtitle}>
            Începe să-ți urmărești alimentația și progresul.
          </Text>

          <View style={styles.form}>
            <Text style={styles.label}>Nume de utilizator</Text>

            <TextInput
              style={styles.input}
              placeholder="Ex: alexpopescu"
              placeholderTextColor="#9CA3AF"
              value={displayName}
              onChangeText={(value) => {
                setDisplayName(value);
                setUsernameAvailability(null);
              }}
              onBlur={() => { void checkUsernameAvailability(displayName); }}
              autoCapitalize="none"
              autoCorrect={false}
              maxLength={50}
              editable={!isSubmitting}
            />
            {isCheckingUsername ? (
              <Text style={styles.availabilityHint}>Se verifică disponibilitatea...</Text>
            ) : usernameAvailability === true ? (
              <Text style={styles.availabilitySuccess}>Numele de utilizator este disponibil.</Text>
            ) : usernameAvailability === false && displayName.trim() ? (
              <Text style={styles.availabilityError}>Numele de utilizator este deja folosit.</Text>
            ) : null}

            <Text style={styles.label}>Adresa de email</Text>

            <TextInput
              style={styles.input}
              placeholder="exemplu@email.com"
              placeholderTextColor="#9CA3AF"
              value={email}
              onChangeText={setEmail}
              keyboardType="email-address"
              autoCapitalize="none"
              autoCorrect={false}
              autoComplete="email"
              editable={!isSubmitting}
            />

            <Text style={styles.label}>Parola</Text>

            <TextInput
              style={styles.input}
              placeholder="Minimum 8 caractere"
              placeholderTextColor="#9CA3AF"
              value={password}
              onChangeText={setPassword}
              secureTextEntry={!showPassword}
              autoCapitalize="none"
              autoComplete="new-password"
              editable={!isSubmitting}
            />

            <Text style={styles.label}>Confirmă parola</Text>

            <TextInput
              style={styles.input}
              placeholder="Reintrodu parola"
              placeholderTextColor="#9CA3AF"
              value={confirmPassword}
              onChangeText={setConfirmPassword}
              secureTextEntry={!showPassword}
              autoCapitalize="none"
              editable={!isSubmitting}
            />

            <Pressable
              onPress={() => setShowPassword(!showPassword)}
              style={styles.visibilityButton}
            >
              <Text style={styles.visibilityText}>
                {showPassword ? 'Ascunde parolele' : 'Afișează parolele'}
              </Text>
            </Pressable>

            {error ? (
              <View style={styles.errorContainer}>
                <Text style={styles.errorText}>{error}</Text>
              </View>
            ) : null}

            {success ? (
              <View style={styles.successContainer}>
                <Text style={styles.successText}>{success}</Text>
              </View>
            ) : null}

            <Pressable
              style={[
                styles.registerButton,
                isSubmitting && styles.disabledButton,
              ]}
              onPress={handleRegister}
              disabled={isSubmitting}
            >
              {isSubmitting ? (
                <ActivityIndicator color="#FFFFFF" />
              ) : (
                <Text style={styles.buttonText}>Creează contul</Text>
              )}
            </Pressable>
          </View>

          <View style={styles.loginContainer}>
            <Text style={styles.loginText}>Ai deja un cont?</Text>
            <Link href="/(auth)/login" style={styles.loginLink}>
              Autentifică-te
            </Link>
          </View>
        </View>
      </ScrollView>
    </KeyboardAvoidingView>
  );
}

const styles = StyleSheet.create({
  container: {
    flex: 1,
    backgroundColor: '#F8FAFC',
  },
  scrollContent: {
    flexGrow: 1,
    justifyContent: 'center',
    padding: 24,
  },
  content: {
    width: '100%',
    maxWidth: 420,
    alignSelf: 'center',
  },
  logoContainer: {
    width: 64,
    height: 64,
    borderRadius: 20,
    backgroundColor: '#16A34A',
    justifyContent: 'center',
    alignItems: 'center',
    alignSelf: 'center',
    marginBottom: 28,
  },
  logo: {
    color: '#FFFFFF',
    fontSize: 36,
    fontWeight: '800',
  },
  title: {
    fontSize: 30,
    fontWeight: '800',
    color: '#111827',
    textAlign: 'center',
  },
  subtitle: {
    fontSize: 15,
    color: '#6B7280',
    textAlign: 'center',
    marginTop: 10,
    marginBottom: 32,
  },
  form: {
    gap: 12,
  },
  label: {
    fontSize: 14,
    fontWeight: '600',
    color: '#374151',
    marginTop: 8,
  },
  availabilityHint: { color: '#6B7280', fontSize: 12 },
  availabilitySuccess: { color: '#15803D', fontSize: 12 },
  availabilityError: { color: '#DC2626', fontSize: 12 },
  input: {
    height: 54,
    borderWidth: 1,
    borderColor: '#E5E7EB',
    borderRadius: 12,
    backgroundColor: '#FFFFFF',
    paddingHorizontal: 16,
    fontSize: 15,
    color: '#111827',
  },
  visibilityButton: {
    alignSelf: 'flex-end',
    paddingVertical: 6,
  },
  visibilityText: {
    color: '#16A34A',
    fontWeight: '600',
    fontSize: 13,
  },
  errorContainer: {
    backgroundColor: '#FEF2F2',
    borderRadius: 10,
    padding: 12,
  },
  errorText: {
    color: '#DC2626',
    fontSize: 13,
  },
  successContainer: {
    backgroundColor: '#F0FDF4',
    borderRadius: 10,
    padding: 12,
  },
  successText: {
    color: '#15803D',
    fontSize: 13,
  },
  registerButton: {
    height: 54,
    backgroundColor: '#16A34A',
    borderRadius: 12,
    justifyContent: 'center',
    alignItems: 'center',
    marginTop: 12,
  },
  disabledButton: {
    opacity: 0.6,
  },
  buttonText: {
    color: '#FFFFFF',
    fontSize: 16,
    fontWeight: '700',
  },
  loginContainer: {
    flexDirection: 'row',
    justifyContent: 'center',
    flexWrap: 'wrap',
    gap: 5,
    marginTop: 28,
  },
  loginText: {
    color: '#6B7280',
    fontSize: 14,
  },
  loginLink: {
    color: '#16A34A',
    fontSize: 14,
    fontWeight: '700',
  },
});
