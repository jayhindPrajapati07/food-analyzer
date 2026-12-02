package com.nutriscope.service;

import com.nutriscope.domain.UserProfile;
import com.nutriscope.domain.UserProfileRepository;
import com.nutriscope.nutrition.TargetCalculator;
import com.nutriscope.nutrition.Targets;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class ProfileService {

    public record ProfileView(UserProfile profile, Targets targets) {
    }

    private final UserProfileRepository repo;
    private final TargetCalculator calculator;

    public ProfileService(UserProfileRepository repo, TargetCalculator calculator) {
        this.repo = repo;
        this.calculator = calculator;
    }

    public UserProfile profile() {
        return repo.findById(UserProfile.SINGLETON_ID).orElseGet(() -> repo.save(new UserProfile()));
    }

    public ProfileView view() {
        UserProfile p = profile();
        return new ProfileView(p, calculator.targetsFor(p));
    }

    public Targets targets() {
        return calculator.targetsFor(profile());
    }

    public ProfileView update(ProfileUpdate u) {
        UserProfile p = profile();
        p.update(u.age(), u.sex(), u.heightCm(), u.weightKg(), u.activityLevel(), u.goal());
        return new ProfileView(p, calculator.targetsFor(p));
    }
}
