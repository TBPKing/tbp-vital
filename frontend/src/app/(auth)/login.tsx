
import { useState } from 'react';
import {
  ActivityIndicator,
  KeyboardAvoidingView,
  Image,
  Platform,
  Pressable,
  ScrollView,
  StyleSheet,
  Text,
  TextInput,
  View,
} from 'react-native';
import { Link } from 'expo-router';
import { apiRequest } from '@/api/client';

import { useAuth } from '@/contexts/AuthContext';

export default function LoginScreen() {
  const { signIn } = useAuth();

  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [showPassword, setShowPassword] = useState(false);
  const [error, setError] = useState('');
  const [isSubmitting, setIsSubmitting] = useState(false);
  const [showResend, setShowResend] = useState(false);
  const [resendMessage, setResendMessage] = useState('');
  const [isResending, setIsResending] = useState(false);

  async function handleLogin() {
    setError('');
    setShowResend(false);
    setResendMessage('');

    const normalizedEmail = email.trim().toLowerCase();

    if (!normalizedEmail || !password) {
      setError('Completează adresa de email și parola.');
      return;
    }

    try {
      setIsSubmitting(true);
      await signIn(normalizedEmail, password);
    } catch (err) {
      const message = err instanceof Error
        ? err.message
        : 'Autentificarea nu a reușit. Încearcă din nou.';
      setError(message);
      setShowResend(message.toLowerCase().includes('confirmată'));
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
          <Image
            source={require('../../../assets/images/login-hero.png')}
            style={styles.heroImage}
            resizeMode="contain"
            accessibilityLabel="Imagine de prezentare TBP Vital"
          />

          <Text style={styles.title}>Bine ai revenit!</Text>
          <Text style={styles.subtitle}>
            Autentifică-te pentru a-ți urmări progresul.
          </Text>

          <View style={styles.form}>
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

            <View style={styles.passwordContainer}>
              <TextInput
                style={styles.passwordInput}
                placeholder="Introdu parola"
                placeholderTextColor="#9CA3AF"
                value={password}
                onChangeText={setPassword}
                secureTextEntry={!showPassword}
                autoCapitalize="none"
                autoComplete="current-password"
                editable={!isSubmitting}
              />

              <Pressable
                onPress={() => setShowPassword(!showPassword)}
                style={styles.showPasswordButton}
                accessibilityRole="button"
                accessibilityLabel={
                  showPassword ? 'Ascunde parola' : 'Afișează parola'
                }
              >
                <Text style={styles.showPasswordText}>
                  {showPassword ? 'Ascunde' : 'Arată'}
                </Text>
              </Pressable>
            </View>

            {error ? (
              <View style={styles.errorContainer}>
                <Text style={styles.errorText}>{error}</Text>
              </View>
            ) : null}

            {showResend ? (
              <Pressable
                style={[styles.resendButton, isResending && styles.disabledButton]}
                disabled={isResending || !email.trim()}
                onPress={async () => {
                  setIsResending(true);
                  setResendMessage('');
                  try {
                    const result = await apiRequest<{ message: string }>('/api/auth/resend-verification', {
                      method: 'POST',
                      body: JSON.stringify({ email: email.trim().toLowerCase() }),
                    });
                    setResendMessage(result.message);
                  } catch (err) {
                    setResendMessage(err instanceof Error ? err.message : 'Nu am putut retrimite emailul.');
                  } finally {
                    setIsResending(false);
                  }
                }}
              >
                {isResending ? <ActivityIndicator color="#16A34A" /> : <Text style={styles.resendButtonText}>Retrimite emailul de confirmare</Text>}
              </Pressable>
            ) : null}
            {resendMessage ? <Text style={styles.resendMessage}>{resendMessage}</Text> : null}

            <Pressable
              style={[
                styles.loginButton,
                isSubmitting && styles.disabledButton,
              ]}
              onPress={handleLogin}
              disabled={isSubmitting}
              accessibilityRole="button"
            >
              {isSubmitting ? (
                <ActivityIndicator color="#FFFFFF" />
              ) : (
                <Text style={styles.loginButtonText}>Autentificare</Text>
              )}
            </Pressable>
          </View>

          <View style={styles.registerContainer}>
            <Text style={styles.registerText}>
              Nu ai încă un cont?
            </Text>

            <Link href="/(auth)/register" style={styles.registerLink}>
              Înregistrează-te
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
  heroImage: {
    width: 132,
    height: 132,
    alignSelf: 'center',
    marginBottom: 20,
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
    marginBottom: 36,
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
  passwordContainer: {
    height: 54,
    flexDirection: 'row',
    alignItems: 'center',
    borderWidth: 1,
    borderColor: '#E5E7EB',
    borderRadius: 12,
    backgroundColor: '#FFFFFF',
  },
  passwordInput: {
    flex: 1,
    height: '100%',
    paddingHorizontal: 16,
    fontSize: 15,
    color: '#111827',
  },
  showPasswordButton: {
    paddingHorizontal: 14,
    paddingVertical: 12,
  },
  showPasswordText: {
    color: '#16A34A',
    fontWeight: '600',
    fontSize: 13,
  },
  errorContainer: {
    backgroundColor: '#FEF2F2',
    borderRadius: 10,
    padding: 12,
    marginTop: 4,
  },
  errorText: {
    color: '#DC2626',
    fontSize: 13,
  },
  resendButton: {
    alignItems: 'center',
    paddingVertical: 12,
  },
  resendButtonText: {
    color: '#16A34A',
    fontSize: 14,
    fontWeight: '700',
    textAlign: 'center',
  },
  resendMessage: {
    color: '#374151',
    fontSize: 13,
    textAlign: 'center',
  },
  loginButton: {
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
  loginButtonText: {
    color: '#FFFFFF',
    fontSize: 16,
    fontWeight: '700',
  },
  registerContainer: {
    flexDirection: 'row',
    justifyContent: 'center',
    flexWrap: 'wrap',
    gap: 5,
    marginTop: 28,
  },
  registerText: {
    color: '#6B7280',
    fontSize: 14,
  },
  registerLink: {
    color: '#16A34A',
    fontSize: 14,
    fontWeight: '700',
  },
});
