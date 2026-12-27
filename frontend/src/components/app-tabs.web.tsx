import { Tabs } from 'expo-router';
import { Ionicons } from '@expo/vector-icons';

export default function AppTabs() {
  return (
    <Tabs
      screenOptions={{
        headerShown: false,
        tabBarActiveTintColor: '#16A36A',
        tabBarInactiveTintColor: '#77817B',
        tabBarStyle: {
          backgroundColor: '#FFFFFF',
          borderTopColor: '#E8EDE9',
          height: 64,
          paddingTop: 6,
          paddingBottom: 6,
        },
        tabBarLabelStyle: {
          fontSize: 12,
          fontWeight: '600',
        },
      }}
    >
      <Tabs.Screen
        name="index"
        options={{
          title: 'Acasă',
          tabBarIcon: ({ focused, size }) => (
            <Ionicons
              name="home"
              size={size}
              color={focused ? '#16A36A' : '#77817B'}
            />
          ),
        }}
      />

      <Tabs.Screen
        name="meals"
        options={{
          title: 'Mese',
          tabBarIcon: ({ focused, size }) => (
            <Ionicons
              name="restaurant"
              size={size}
              color={focused ? '#16A36A' : '#77817B'}
            />
          ),
        }}
      />

      <Tabs.Screen
        name="progress"
        options={{
          title: 'Progres',
          tabBarIcon: ({ focused, size }) => (
            <Ionicons
              name="stats-chart"
              size={size}
              color={focused ? '#16A36A' : '#77817B'}
            />
          ),
        }}
      />

      <Tabs.Screen
        name="profile"
        options={{
          title: 'Profil',
          tabBarIcon: ({ focused, size }) => (
            <Ionicons
              name="person"
              size={size}
              color={focused ? '#16A36A' : '#77817B'}
            />
          ),
        }}
      />
    </Tabs>
  );
}
