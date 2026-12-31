TBP-Vital - nume cont, fotografie profil si imagine login

Aplicarea modificarilor
-----------------------
1. Fa un commit sau un backup al proiectului inainte de modificari.
2. Copiaza arhiva in directorul ~/TBP-Vital.
3. Din directorul proiectului ruleaza:

   tar -xzf tbp-vital-profile-features.tar.gz

Arhiva contine doar fisierele modificate/adaugate. NU suprascrie package.json
sau package-lock.json, deoarece expo-image-picker a fost instalat separat in
proiectul local.

Ce include
----------
- Nume afisat la inregistrare, salvat in baza de date si editabil din Profil.
- Numele este afisat si pe ecranul principal dupa autentificare.
- Fotografie de profil selectata din galerie, incarcata in PostgreSQL,
  afisata in Profil, inlocuibila si stergibila.
- Limitare fotografie: maximum 5 MB; JPEG, PNG sau WEBP; verificare semnatura.
- Imagine temporara pentru ecranul Login: frontend/assets/images/login-hero.png.
  Pentru imaginea finala, inlocuieste acest fisier pastrand acelasi nume.
- Migrari Flyway V5 si V6 si teste de integrare pentru cont/nume/fotografie.

Verificare
----------
Backend (PostgreSQL si baza de test trebuie sa fie pornite):

   cd ~/TBP-Vital/backend
   ./mvnw clean test

Frontend:

   cd ~/TBP-Vital/frontend
   npx tsc --noEmit
   npx expo lint

Dupa modificarea app.json, reporneste Expo:

   npx expo start --clear

Nu este necesara modificarea docker-compose.yml sau a fisierului .env.
La prima pornire a backendului, Flyway va aplica automat V5.
