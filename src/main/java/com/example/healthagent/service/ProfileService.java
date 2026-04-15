package com.example.healthagent.service;

import com.example.healthagent.dto.profile.ProfileSaveRequest;
import com.example.healthagent.dto.profile.ProfileUpdateRequest;
import com.example.healthagent.vo.profile.ProfileVO;

public interface ProfileService {

    ProfileVO getProfile(Long userId);

    ProfileVO saveProfile(ProfileSaveRequest request);

    ProfileVO updateProfile(ProfileUpdateRequest request);
}
