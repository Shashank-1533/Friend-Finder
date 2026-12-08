package com.friendfinder.service;

import com.friendfinder.dto.UserDto;
import com.friendfinder.model.Interest;
import com.friendfinder.model.User;
import com.friendfinder.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

@Service
public class MatchingService {

    private final UserRepository userRepository;
    private final UserService userService;

    public MatchingService(UserRepository userRepository, UserService userService) {
        this.userRepository = userRepository;
        this.userService = userService;
    }

    @Transactional(readOnly = true)
    public List<UserDto> suggestFriends(Long userId) {
        User currentUser = userService.getUserById(userId);
        List<User> allUsers = userRepository.findAll();
        
        return rankAndConvertUsers(currentUser, allUsers, true);
    }

    @Transactional(readOnly = true)
    public List<UserDto> searchUsers(Long userId, String keyword) {
        User currentUser = userService.getUserById(userId);
        
        if (keyword == null || keyword.trim().isEmpty()) {
            return suggestFriends(userId);
        }
        
        String lowerKeyword = keyword.trim().toLowerCase();
        
        List<User> searchResults = userRepository.findAll().stream()
            .filter(user -> 
                user.getName().toLowerCase().contains(lowerKeyword) ||
                user.getInterests().stream().anyMatch(i -> i.getName().toLowerCase().contains(lowerKeyword))
            )
            .collect(Collectors.toList());
            
        return rankAndConvertUsers(currentUser, searchResults, false);
    }
    
    private List<UserDto> rankAndConvertUsers(User currentUser, List<User> usersToRank, boolean requirePositiveScore) {
        Set<Interest> currentInterests = currentUser.getInterests();
        Set<User> currentFriends = currentUser.getFriends();

        List<UserDto> rankedUsers = new ArrayList<>();

        for (User user : usersToRank) {
            // Skip the current user, existing friends, and anyone blocked in either direction
            if (user.getId().equals(currentUser.getId())
                    || currentFriends.contains(user)
                    || currentUser.getBlockedUsers().contains(user)
                    || user.getBlockedUsers().contains(currentUser)) {
                continue;
            }

            // Calculate intersection of interests
            Set<Interest> commonInterests = new HashSet<>(user.getInterests());
            commonInterests.retainAll(currentInterests);
            
            // Calculate mutual friends
            Set<User> mutualFriends = new HashSet<>(user.getFriends());
            mutualFriends.retainAll(currentFriends);

            int interestScore = commonInterests.size();
            int mutualFriendScore = mutualFriends.size();
            int totalScore = interestScore + mutualFriendScore;
            
            if (!requirePositiveScore || totalScore > 0) {
                UserDto dto = convertToDto(user);
                
                Set<String> sharedInterestNames = commonInterests.stream()
                        .map(Interest::getName)
                        .collect(Collectors.toSet());
                
                dto.setSharedInterests(sharedInterestNames);
                dto.setMutualConnections(mutualFriendScore);
                dto.setMatchScore(totalScore);
                
                rankedUsers.add(dto);
            }
        }

        // Sort by highest score first
        rankedUsers.sort(Comparator.comparingInt(UserDto::getMatchScore).reversed());
        return rankedUsers;
    }

    private UserDto convertToDto(User user) {
        UserDto dto = new UserDto();
        dto.setId(user.getId());
        dto.setName(user.getName());
        dto.setEmail(user.getEmail());
        dto.setProfilePicture(user.getProfilePicture());
        dto.setActivityScore(user.getActivityScore());
        Set<String> interestNames = user.getInterests().stream()
                .map(Interest::getName)
                .collect(Collectors.toSet());
        dto.setInterests(interestNames);
        return dto;
    }
}
