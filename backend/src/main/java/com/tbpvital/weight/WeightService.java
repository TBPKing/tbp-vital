package com.tbpvital.weight;

import com.tbpvital.profile.UserProfile;
import com.tbpvital.profile.UserProfileRepository;
import com.tbpvital.user.UserAccount;
import com.tbpvital.user.UserRepository;
import com.tbpvital.weight.dto.CreateWeightRequest;
import com.tbpvital.weight.dto.WeightResponse;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@Transactional
public class WeightService {

    private final WeightRepository weightRepository;
    private final UserRepository userRepository;
    private final UserProfileRepository profileRepository;

    public WeightService(
            WeightRepository weightRepository,
            UserRepository userRepository,
            UserProfileRepository profileRepository
    ) {
        this.weightRepository = weightRepository;
        this.userRepository = userRepository;
        this.profileRepository = profileRepository;
    }

    public WeightResponse createWeight(
            Long userId,
            CreateWeightRequest request
    ) {
        UserAccount user = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Utilizatorul nu a fost gasit"
                ));

        WeightEntry entry = new WeightEntry(
                user,
                request.weightKg(),
                request.measurementDate()
        );

        WeightEntry saved = weightRepository.save(entry);

        synchronizeProfileWeight(userId);

        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<WeightResponse> getWeightHistory(Long userId) {
        return weightRepository
                .findAllByUser_IdOrderByMeasurementDateDescIdDesc(userId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public WeightResponse getWeightById(Long userId, Long entryId) {
        WeightEntry entry = getOwnedEntry(userId, entryId);
        return toResponse(entry);
    }

    public WeightResponse updateWeight(
            Long userId,
            Long entryId,
            CreateWeightRequest request
    ) {
        WeightEntry entry = getOwnedEntry(userId, entryId);

        entry.update(
                request.weightKg(),
                request.measurementDate()
        );

        WeightEntry saved = weightRepository.save(entry);

        synchronizeProfileWeight(userId);

        return toResponse(saved);
    }

    public void deleteWeight(Long userId, Long entryId) {
        WeightEntry entry = getOwnedEntry(userId, entryId);

        weightRepository.delete(entry);

        synchronizeProfileWeight(userId);
    }

    private void synchronizeProfileWeight(Long userId) {

        UserProfile profile = profileRepository.findByUser_Id(userId)
                .orElse(null);

        if (profile == null) {
            return;
        }

        weightRepository
                .findFirstByUser_IdOrderByMeasurementDateDescIdDesc(userId)
                .ifPresent(latestEntry -> {
                    profile.updateWeight(latestEntry.getWeightKg());
                    profileRepository.save(profile);
                });
    }

    private WeightEntry getOwnedEntry(Long userId, Long entryId) {
        return weightRepository.findByIdAndUser_Id(entryId, userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Inregistrarea greutatii nu a fost gasita"
                ));
    }

    private WeightResponse toResponse(WeightEntry entry) {
        return new WeightResponse(
                entry.getId(),
                entry.getWeightKg(),
                entry.getMeasurementDate(),
                entry.getCreatedAt()
        );
    }
}
