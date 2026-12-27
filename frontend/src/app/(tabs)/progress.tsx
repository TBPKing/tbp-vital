import { StyleSheet, Text, View } from 'react-native';
import { SafeAreaView } from 'react-native-safe-area-context';

export default function ProgressScreen() {
  return (
    <SafeAreaView style={styles.container} edges={['top']}>
      <View style={styles.content}>
        <Text style={styles.title}>Progresul tău</Text>
        <Text style={styles.subtitle}>
          Urmărește evoluția greutății și rezultatele obținute.
        </Text>

        <View style={styles.card}>
          <Text style={styles.cardTitle}>În curând</Text>
          <Text style={styles.cardText}>
            Vom adăuga grafice pentru greutate, evoluția în timp și statistici
            despre obiectivele tale.
          </Text>
        </View>
      </View>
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
    gap: 12,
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
  card: {
    backgroundColor: '#FFFFFF',
    borderRadius: 16,
    borderWidth: 1,
    borderColor: '#E8EDE9',
    padding: 20,
    marginTop: 12,
    gap: 8,
  },
  cardTitle: {
    fontSize: 17,
    fontWeight: '700',
    color: '#16A36A',
  },
  cardText: {
    fontSize: 14,
    color: '#77817B',
    lineHeight: 21,
  },
});
