package com.tbpvital.user;

import com.tbpvital.user.dto.AuthResponse;
import com.tbpvital.user.dto.DeleteAccountRequest;
import com.tbpvital.user.dto.LoginRequest;
import com.tbpvital.user.dto.ProfilePhotoData;
import com.tbpvital.user.dto.RegisterRequest;
import com.tbpvital.user.dto.UserResponse;
import org.springframework.http.HttpStatus;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.util.Set;

@Service
public class UserService {

    private static final long MAX_PROFILE_PHOTO_SIZE = 5L * 1024 * 1024;
    private static final Set<String> ALLOWED_PHOTO_TYPES = Set.of(
            "image/jpeg", "image/png", "image/webp"
    );

    private final UserRepository userRepository;
    private final UserProfilePhotoRepository photoRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final EmailVerificationService emailVerificationService;
    private final boolean requireEmailVerification;

    public UserService(
            UserRepository userRepository,
            UserProfilePhotoRepository photoRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            EmailVerificationService emailVerificationService,
            @Value("${app.email.require-verification:true}") boolean requireEmailVerification
    ) {
        this.userRepository = userRepository;
        this.photoRepository = photoRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.emailVerificationService = emailVerificationService;
        this.requireEmailVerification = requireEmailVerification;
    }

    public UserResponse getUserById(Long id) {
        return toResponse(findUser(id));
    }

    @Transactional
    public UserResponse updateDisplayName(Long id, String displayName) {
        UserAccount user = findUser(id);
        String normalizedName = normalizeDisplayName(displayName);
        if (userRepository.existsByDisplayNameIgnoreCaseAndIdNot(normalizedName, id)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Acest nume de utilizator este deja folosit."
            );
        }
        user.setDisplayName(normalizedName);
        return toResponse(userRepository.saveAndFlush(user));
    }

    @Transactional(readOnly = true)
    public boolean isDisplayNameAvailable(String displayName, Long currentUserId) {
        String normalizedName = normalizeDisplayName(displayName);
        if (currentUserId == null) {
            return !userRepository.existsByDisplayNameIgnoreCase(normalizedName);
        }
        UserAccount currentUser = findUser(currentUserId);
        if (currentUser.getDisplayName().equalsIgnoreCase(normalizedName)) {
            return true;
        }
        return !userRepository.existsByDisplayNameIgnoreCaseAndIdNot(normalizedName, currentUserId);
    }

    @Transactional
    public void saveProfilePhoto(Long id, MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Selecteaza o fotografie."
            );
        }
        if (file.getSize() > MAX_PROFILE_PHOTO_SIZE) {
            throw new ResponseStatusException(
                    HttpStatus.PAYLOAD_TOO_LARGE,
                    "Fotografia nu poate depasi 5 MB."
            );
        }

        String contentType = file.getContentType();
        if (contentType == null || !ALLOWED_PHOTO_TYPES.contains(contentType.toLowerCase())) {
            throw new ResponseStatusException(
                    HttpStatus.UNSUPPORTED_MEDIA_TYPE,
                    "Format acceptat: JPEG, PNG sau WEBP."
            );
        }

        UserAccount user = findUser(id);
        try {
            byte[] imageBytes = file.getBytes();
            if (!hasValidImageSignature(imageBytes, contentType.toLowerCase())) {
                throw new ResponseStatusException(
                        HttpStatus.UNSUPPORTED_MEDIA_TYPE,
                        "Fisierul nu contine o imagine valida pentru formatul declarat."
                );
            }

            UserProfilePhoto photo = new UserProfilePhoto(
                    user.getId(), imageBytes, contentType.toLowerCase()
            );
            photoRepository.save(photo);
        } catch (IOException exception) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Fotografia nu a putut fi citita."
            );
        }
    }

    @Transactional(readOnly = true)
    public ProfilePhotoData getProfilePhoto(Long id) {
        return photoRepository.findById(id)
                .map(photo -> new ProfilePhotoData(
                        photo.getImageData(), photo.getContentType()
                ))
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Nu exista o fotografie de profil."
                ));
    }

    @Transactional
    public void deleteProfilePhoto(Long id) {
        if (!userRepository.existsById(id)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "Utilizatorul nu a fost gasit."
            );
        }
        photoRepository.deleteById(id);
    }

    @Transactional
    public UserResponse register(RegisterRequest request) {
        String email = request.email().trim().toLowerCase();
        if (userRepository.existsByEmail(email)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Acest email este deja inregistrat"
            );
        }

        String displayName = normalizeDisplayName(request.displayName());
        if (userRepository.existsByDisplayNameIgnoreCase(displayName)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Acest nume de utilizator este deja folosit."
            );
        }

        String passwordHash = passwordEncoder.encode(request.password());
        UserAccount user = userRepository.saveAndFlush(
                new UserAccount(email, passwordHash, displayName));
        emailVerificationService.createAndSend(user);
        return toResponse(user);
    }

    @Transactional
    public void deleteAccount(Long id, DeleteAccountRequest request) {
        UserAccount user = findUser(id);
        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN, "Parola introdusa este incorecta. Contul nu a fost sters."
            );
        }

        // Constrangerile ON DELETE CASCADE elimina datele personale asociate.
        // Catalogul global de alimente ramane intact.
        userRepository.delete(user);
    }

    public AuthResponse login(LoginRequest request) {
        String email = request.email().trim().toLowerCase();
        UserAccount user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "Email sau parola incorecta"
                ));

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Email sau parola incorecta"
            );
        }

        if (requireEmailVerification && !user.isEmailVerified()) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Adresa de email nu este confirmată. Verifică inboxul sau solicită retrimiterea linkului."
            );
        }

        String token = jwtService.generateToken(user);
        return new AuthResponse(
                token, "Bearer", user.getId(), user.getEmail(), user.getDisplayName()
        );
    }

    private boolean hasValidImageSignature(byte[] bytes, String contentType) {
        if (bytes.length < 12) return false;

        return switch (contentType) {
            case "image/jpeg" -> (bytes[0] & 0xFF) == 0xFF
                    && (bytes[1] & 0xFF) == 0xD8
                    && (bytes[2] & 0xFF) == 0xFF;
            case "image/png" -> (bytes[0] & 0xFF) == 0x89
                    && bytes[1] == 0x50 && bytes[2] == 0x4E && bytes[3] == 0x47;
            case "image/webp" -> bytes[0] == 'R' && bytes[1] == 'I'
                    && bytes[2] == 'F' && bytes[3] == 'F'
                    && bytes[8] == 'W' && bytes[9] == 'E'
                    && bytes[10] == 'B' && bytes[11] == 'P';
            default -> false;
        };
    }

    private String normalizeDisplayName(String displayName) {
        if (displayName == null || displayName.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Numele de utilizator este obligatoriu."
            );
        }
        String normalized = displayName.trim();
        if (normalized.length() > 50) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Numele nu poate depasi 50 de caractere."
            );
        }
        return normalized;
    }

    private UserAccount findUser(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Utilizatorul nu a fost gasit"
                ));
    }

    private UserResponse toResponse(UserAccount user) {
        return new UserResponse(
                user.getId(),
                user.getEmail(),
                user.getDisplayName(),
                photoRepository.existsById(user.getId()),
                user.getCreatedAt()
        );
    }
}
