package com.agarly.backend.services;

import com.agarly.backend.dtos.AchievementDTO;
import com.agarly.backend.models.Achievement;
import com.agarly.backend.models.User;
import com.agarly.backend.models.UserAchievement;
import com.agarly.backend.repos.AchievementRepository;
import com.agarly.backend.repos.ItemRepository;
import com.agarly.backend.repos.ReviewRepository;
import com.agarly.backend.repos.UserAchievementRepository;
import com.agarly.backend.repos.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AchievementServiceTest {

    @Mock private AchievementRepository achievementRepository;
    @Mock private UserAchievementRepository userAchievementRepository;
    @Mock private UserRepository userRepository;
    @Mock private ItemRepository itemRepository;
    @Mock private ReviewRepository reviewRepository;

    @InjectMocks
    private AchievementService achievementService;

    @Test
    void checkAndAwardAchievementsBatchesEarnedChecksAndRatingQueries() {
        User user = new User();
        user.setId(5L);
        user.setVerified(true);

        Achievement firstShare = Achievement.builder()
                .id(1L).code("FIRST_SHARE").name("First Share").description("d")
                .iconName("gift").iconColor("purple").category("sharing")
                .requiredCount(1).points(10).build();
        Achievement topRated = Achievement.builder()
                .id(2L).code("TOP_RATED").name("Top Rated").description("d")
                .iconName("award").iconColor("yellow").category("rating")
                .requiredCount(5).requiredValue(4.5).points(75).build();
        Achievement verified = Achievement.builder()
                .id(3L).code("VERIFIED").name("Verified").description("d")
                .iconName("shield-check").iconColor("green").category("engagement")
                .requiredCount(1).points(25).build();

        UserAchievement alreadyVerified = UserAchievement.builder()
                .user(user).achievement(verified).currentProgress(1).build();

        when(userRepository.findById(5L)).thenReturn(Optional.of(user));
        when(achievementRepository.findAll()).thenReturn(List.of(firstShare, topRated, verified));
        when(userAchievementRepository.findByUserId(5L)).thenReturn(List.of(alreadyVerified));
        when(itemRepository.countByOwnerId(5L)).thenReturn(2L);
        when(reviewRepository.getAverageRatingForUser(5L)).thenReturn(4.8);
        when(reviewRepository.countByReviewedUserId(5L)).thenReturn(6L);

        List<AchievementDTO> awarded = achievementService.checkAndAwardAchievements(5L);

        assertEquals(2, awarded.size());
        verify(userAchievementRepository, times(1)).findByUserId(5L);
        verify(userAchievementRepository, never()).existsByUserIdAndAchievementCode(anyLong(), anyString());
        verify(reviewRepository, times(1)).getAverageRatingForUser(5L);
        verify(reviewRepository, times(1)).countByReviewedUserId(5L);
        verify(userAchievementRepository, times(1)).saveAll(anyList());
        verify(userRepository, times(1)).findById(5L);
    }
}
